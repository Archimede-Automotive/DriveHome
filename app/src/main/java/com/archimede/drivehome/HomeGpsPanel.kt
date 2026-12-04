package com.archimede.drivehome

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.roundToInt

/** Foreground-only location session, independent of any map renderer. */
@Composable internal fun HomeGpsPanel(gpsEnabled:Boolean,setGps:(Boolean)->Unit,onSolarFix:(Location)->Unit,assisted:Boolean,google:Boolean,showSpeed:Boolean,showRpm:Boolean,dark:Boolean) {
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 val currentSolarFix by rememberUpdatedState(onSolarFix)
 var location by remember { mutableStateOf<Location?>(null) }
 var status by remember { mutableIntStateOf(R.string.gps_off) }
 var cachedFix by remember { mutableStateOf(false) }
 var googleFix by remember { mutableStateOf(false) }
 val permissions=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
  val granted=result[Manifest.permission.ACCESS_FINE_LOCATION]==true
  setGps(granted)
  status=if(granted)R.string.gps_wait else R.string.gps_precise_required
 }
 val startGps:()->Unit={
  if(ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED) {setGps(true)}
  else permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
 }
 DisposableEffect(gpsEnabled,assisted,google,lifecycle) {
  val manager=context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
  var listening=false
  var foreground=false
  var googleSession:GooglePositionSession?=null
  fun age(value:Location):Long=(SystemClock.elapsedRealtimeNanos()-value.elapsedRealtimeNanos)/1_000_000L
  fun accept(value:Location,cached:Boolean=false,fromGoogle:Boolean=false) {
   if(!foreground || !gpsEnabled || !value.hasAccuracy() || !value.accuracy.isFinite() || value.accuracy<=0f)return
   if(!LocationPolicy.usable(age(value),value.accuracy,cached))return
   val previous=location
   if(previous!=null && value.elapsedRealtimeNanos<=previous.elapsedRealtimeNanos)return
   if(previous!=null && google && !MotionPolicy.acceptSource(googleFix,fromGoogle,age(previous),previous.accuracy,value.accuracy))return
   if(previous!=null && age(previous)<10_000L && value.accuracy>previous.accuracy*2 && age(value)>age(previous)-2000L)return
   location=Location(value);cachedFix=cached;googleFix=fromGoogle;status=R.string.gps_active
   currentSolarFix(value)
  }
  val listener=object:LocationListener {
   override fun onLocationChanged(value:Location) { accept(value) }
   @Suppress("DEPRECATION")
   override fun onStatusChanged(provider:String?,status:Int,extras:android.os.Bundle?) {}
   override fun onProviderEnabled(provider:String) {if(location==null)status=R.string.gps_wait}
   override fun onProviderDisabled(provider:String) {if(location==null)status=R.string.gps_unavailable}
  }
  fun stop() {foreground=false;googleSession?.stop();googleSession=null;if(listening)runCatching{manager.removeUpdates(listener)};listening=false;location=null;cachedFix=false;googleFix=false}
  fun start() {
   if(!gpsEnabled || foreground)return
   if(ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {status=R.string.gps_precise_required;return}
   foreground=true
   status=R.string.gps_wait
   val providers=buildList {
    if((assisted || google) && Build.VERSION.SDK_INT>=31 && manager.allProviders.contains(LocationManager.FUSED_PROVIDER))add(LocationManager.FUSED_PROVIDER)
    add(LocationManager.GPS_PROVIDER)
   }
   for(provider in providers) {
    try {
     if(!manager.isProviderEnabled(provider))continue
     manager.getLastKnownLocation(provider)?.let{accept(it,true)}
     manager.requestLocationUpdates(provider,1000L,0f,listener,Looper.getMainLooper())
     listening=true
    } catch(_:SecurityException){status=R.string.gps_precise_required} catch(_:IllegalArgumentException){ }
   }
   if(google) {
    val session=GooglePositionSession(context) { value,cached -> accept(value,cached,true) }
    if(session.start())googleSession=session
   }
   if(!listening && googleSession==null){foreground=false;if(location==null)status=R.string.gps_unavailable}
  }
  val observer=LifecycleEventObserver { _,event -> when(event) {Lifecycle.Event.ON_RESUME->start();Lifecycle.Event.ON_PAUSE,Lifecycle.Event.ON_STOP->stop();else->Unit} }
  lifecycle.addObserver(observer)
  if(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))start()
  if(!gpsEnabled){location=null;status=R.string.gps_off}
  onDispose { lifecycle.removeObserver(observer);stop() }
 }
 LaunchedEffect(location,gpsEnabled) {
  val fix=location
  if(gpsEnabled && fix!=null) {
   kotlinx.coroutines.delay((30_000L-(SystemClock.elapsedRealtimeNanos()-fix.elapsedRealtimeNanos)/1_000_000L).coerceIn(0L,30_000L))
   if(location===fix){location=null;cachedFix=false;googleFix=false;status=R.string.gps_wait}
  }
 }

 val speed=rememberGpsSpeed(location,gpsEnabled&&showSpeed)
 val fix=location
 val gpsText=if(fix!=null)stringResource(if(cachedFix)R.string.gps_cached_accuracy else R.string.gps_accuracy,fix.accuracy.roundToInt())else stringResource(status)
 val toggleLabel=stringResource(if(gpsEnabled)R.string.gps_disable else R.string.gps_enable)
 Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
  Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
   if(showSpeed)Column(Modifier.widthIn(min=70.dp),horizontalAlignment=Alignment.CenterHorizontally){
    Text(speed?.toString()?:"—",fontSize=32.sp,fontWeight=FontWeight.Bold,maxLines=1,color=MaterialTheme.colorScheme.primary)
    Text("km/h · GPS",style=MaterialTheme.typography.labelSmall,maxLines=1)
   }
   if(showRpm)Column(Modifier.weight(0.9f)){
    Text("— rpm",style=MaterialTheme.typography.titleMedium,maxLines=1)
    Text(stringResource(R.string.rpm_unavailable),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis)
   }
   Column(Modifier.weight(1f)){
    Text(stringResource(R.string.launcher_gps_title),style=MaterialTheme.typography.labelMedium,maxLines=1)
    Text(gpsText,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=3,overflow=TextOverflow.Ellipsis)
   }
   FilledTonalIconButton(onClick={if(gpsEnabled)setGps(false)else startGps()},modifier=Modifier.size(48.dp),
    colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=if(gpsEnabled)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)){
    Icon(painterResource(R.drawable.ic_locate),contentDescription=toggleLabel,tint=if(gpsEnabled)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
   }
  }
 }
}
