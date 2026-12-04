package com.archimede.drivehome

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Process
import android.os.Build
import android.util.SizeF
import android.view.View
import android.widget.TextView
import androidx.compose.runtime.*

/** One local widget slot. No remote content is copied, inspected or logged by DriveHome. */
internal class HomeWidgetHost(private val activity:Activity) {
 private val prefs=activity.getSharedPreferences("home-widget-v1",Context.MODE_PRIVATE)
 private val manager=AppWidgetManager.getInstance(activity)
 private val host=object:AppWidgetHost(activity,531){
  override fun onProvidersChanged(){super.onProvidersChanged();refresh()}
 }
 var activeId by mutableIntStateOf(prefs.getInt("active",-1))
  private set
 var pendingId by mutableIntStateOf(prefs.getInt("pending",-1))
  private set
 var heightDp by mutableIntStateOf(WidgetPolicy.height(prefs.getInt("height",240)))
  private set
 var activeInfo by mutableStateOf<AppWidgetProviderInfo?>(null)
  private set
 var providers by mutableStateOf<List<AppWidgetProviderInfo>>(emptyList())
  private set
 var error by mutableIntStateOf(0)
  private set
 private var listening=false
 private val currentUser=Process.myUserHandle()

 fun start(){
  if(!listening)runCatching{host.startListening();listening=true}.onFailure{error=R.string.widget_unavailable}
  refresh()
 }
 fun stop(){if(listening)runCatching{host.stopListening()};listening=false}
 fun refresh(){
  providers=runCatching{manager.getInstalledProvidersForProfile(currentUser)
   .filter{it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN!=0}
   .distinctBy{it.provider}
   .sortedWith(compareBy<AppWidgetProviderInfo>{!isNavigator(it.provider.packageName)}.thenBy{label(it).lowercase(java.util.Locale.ROOT)})
  }.getOrElse{emptyList()}
  activeInfo=if(activeId>0)runCatching{manager.getAppWidgetInfo(activeId)}.getOrNull()?.takeIf{
   it.profile==currentUser&&it.provider.flattenToString()==prefs.getString("provider",null)
  }else null
 }
 fun label(info:AppWidgetProviderInfo):String=runCatching{info.loadLabel(activity.packageManager).toString()}.getOrDefault(info.provider.packageName)
 fun resize(value:Int){val h=WidgetPolicy.height(value);if(prefs.edit().putInt("height",h).commit())heightDp=h}
 private fun options():Bundle=Bundle().apply{putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)}
 @Suppress("DEPRECATION")
 fun add(info:AppWidgetProviderInfo){
  if(pendingId>0)return
  error=0
  if(providers.none{it.provider==info.provider&&it.profile==currentUser}){error=R.string.widget_unavailable;return}
  var allocated=-1
  try{
   allocated=host.allocateAppWidgetId()
   check(allocated>0)
   check(prefs.edit().putInt("pending",allocated).putString("pending_provider",info.provider.flattenToString()).putString("phase","bind").commit())
   pendingId=allocated
   if(manager.bindAppWidgetIdIfAllowed(allocated,info.provider,options()))afterBind()
   else activity.startActivityForResult(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,allocated)
    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,info.provider)
    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS,options()),BIND)
  }catch(_:Exception){
   if(pendingId>0)cancelPending()else if(allocated>0)runCatching{host.deleteAppWidgetId(allocated)}
   error=R.string.widget_unavailable
  }
 }
 private fun pendingInfo():AppWidgetProviderInfo?=runCatching{manager.getAppWidgetInfo(pendingId)}.getOrNull()?.takeIf{
  it.profile==currentUser&&it.provider.flattenToString()==prefs.getString("pending_provider",null)
 }
 private fun afterBind(){
  val info=pendingInfo()
  if(info==null){cancelPending();error=R.string.widget_unavailable;return}
  if(info.configure!=null){
   try{
    check(prefs.edit().putString("phase","configure").commit())
    host.startAppWidgetConfigureActivityForResult(activity,pendingId,0,CONFIGURE,null)
   }catch(_:Exception){cancelPending();error=R.string.widget_unavailable}
  }else finish()
 }
 fun onResult(request:Int,result:Int,data:Intent?){
  if(request!=BIND&&request!=CONFIGURE)return
  if(pendingId<=0)return
  val expected=if(request==BIND)"bind" else "configure"
  if(prefs.getString("phase",null)!=expected)return
  val returned=data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingId)?:pendingId
  if(result!=Activity.RESULT_OK||returned!=pendingId){cancelPending();return}
  if(request==BIND)afterBind()else finish()
 }
 private fun finish(){
  val info=pendingInfo()
  if(info==null){cancelPending();error=R.string.widget_unavailable;return}
  val id=pendingId
  val old=activeId
  if(!prefs.edit().putInt("active",id).putString("provider",info.provider.flattenToString())
    .remove("pending").remove("pending_provider").remove("phase").commit()){
   cancelPending();error=R.string.widget_unavailable;return
  }
  pendingId=-1;activeId=id;activeInfo=info
  if(old>0&&old!=id)runCatching{host.deleteAppWidgetId(old)}
 }
 fun cancelPending(){
  val id=pendingId
  if(id<=0)return
  if(!prefs.edit().remove("pending").remove("pending_provider").remove("phase").commit()){error=R.string.widget_unavailable;return}
  pendingId=-1
  if(id!=activeId)runCatching{host.deleteAppWidgetId(id)}
 }
 fun remove(){
  val old=activeId
  if(old<=0)return
  if(!prefs.edit().remove("active").remove("provider").commit()){error=R.string.widget_unavailable;return}
  activeId=-1;activeInfo=null;error=0
  runCatching{host.deleteAppWidgetId(old)}
 }
 fun view(context:Context,id:Int,info:AppWidgetProviderInfo):View {
  return try{
   check(id==activeId&&activeInfo?.provider==info.provider)
   host.createView(context,id,info).apply{
    var lastWidth=0;var lastHeight=0
    addOnLayoutChangeListener{_,left,top,right,bottom,_,_,_,_->
     val density=resources.displayMetrics.density
     val w=((right-left)/density).toInt()
     val h=((bottom-top)/density).toInt()
     if(w>0&&h>0&&(w!=lastWidth||h!=lastHeight)){
      lastWidth=w;lastHeight=h
      runCatching{
       if(Build.VERSION.SDK_INT>=31)updateAppWidgetSize(Bundle(),listOf(SizeF(w.toFloat(),h.toFloat())))
       else @Suppress("DEPRECATION") updateAppWidgetSize(Bundle(),w,h,w,h)
      }
     }
    }
   }
  }catch(_:Exception){TextView(context).apply{setText(R.string.widget_unavailable);gravity=android.view.Gravity.CENTER}}
 }
 companion object{private const val BIND=5311;private const val CONFIGURE=5312}
}
