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
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.util.concurrent.Executors
import com.archimede.driveroad.GpsFix
import com.archimede.driveroad.MatchStage

/** Foreground-only location session, independent of any map renderer. */
@Composable internal fun HomeGpsPanel(gpsEnabled:Boolean,setGps:(Boolean)->Unit,onSolarFix:(Location)->Unit,assisted:Boolean,google:Boolean,showSpeed:Boolean,dark:Boolean,onFixCleared:()->Unit,gaugeHeight:androidx.compose.ui.unit.Dp=154.dp,roadStore:RoadLimitStore?=null,roadEnabled:Boolean=false,roadRevision:Int=0,roadDiagnostics:Boolean=false,shadowEnabled:Boolean=false,onShadowComparison:(ShadowComparison)->Unit={},onTripFix:(Location?)->Unit={},onLimitStatus:(LimitStatus)->Unit={},sharedEnabled:Boolean=false,onSharedSample:(Int?,Int?,Boolean,Boolean)->Unit={_,_,_,_->},panelBudget:Dp?=null) {
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 val currentSolarFix by rememberUpdatedState(onSolarFix)
 val clearFix by rememberUpdatedState(onFixCleared)
 val currentTripFix by rememberUpdatedState(onTripFix)
 var location by remember { mutableStateOf<Location?>(null) }
 var status by remember { mutableIntStateOf(R.string.gps_off) }
 var cachedFix by remember { mutableStateOf(false) }
 var googleFix by remember { mutableStateOf(false) }
 var shadowForeground by remember { mutableStateOf(false) }
 var shadowEpoch by remember { mutableIntStateOf(0) }
 var shadowFloor by remember { mutableLongStateOf(0L) }
 val shadowCallback by rememberUpdatedState(onShadowComparison)
 DisposableEffect(gpsEnabled,assisted,google,lifecycle) {
  val manager=context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
  var listening=false
  var foreground=false
  var googleSession:GooglePositionSession?=null
  fun age(value:Location):Long=(SystemClock.elapsedRealtimeNanos()-value.elapsedRealtimeNanos)/1_000_000L
  fun accept(value:Location,cached:Boolean=false,fromGoogle:Boolean=false) {
   if(!foreground || !gpsEnabled || ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){currentTripFix(null);return}
   if(!value.hasAccuracy() || !value.accuracy.isFinite() || value.accuracy<=0f)return
   if(!LocationPolicy.usable(age(value),value.accuracy,cached))return
   val previous=location
   if(previous!=null && value.elapsedRealtimeNanos<=previous.elapsedRealtimeNanos)return
   if(previous!=null && google && !MotionPolicy.acceptSource(googleFix,fromGoogle,age(previous),previous.accuracy,value.accuracy))return
   if(previous!=null && age(previous)<10_000L && value.accuracy>previous.accuracy*2 && age(value)>age(previous)-2000L)return
   val sourceChanged=previous!=null && (previous.provider!=value.provider || googleFix!=fromGoogle)
   location=Location(value);cachedFix=cached;googleFix=fromGoogle;status=R.string.gps_active
   currentSolarFix(value)
   if(sourceChanged)currentTripFix(null)
   currentTripFix(value.takeUnless{cached||it.isFromMockProvider})
  }
  val listener=object:LocationListener {
   override fun onLocationChanged(value:Location) { accept(value) }
   @Suppress("DEPRECATION")
   override fun onStatusChanged(provider:String?,status:Int,extras:android.os.Bundle?) {}
   override fun onProviderEnabled(provider:String) {if(location==null)status=R.string.gps_wait}
   override fun onProviderDisabled(provider:String) {
    currentTripFix(null);shadowEpoch++;shadowFloor=SystemClock.elapsedRealtimeNanos()
    if(!googleFix&&location?.provider==provider){location=null;cachedFix=false;clearFix()}
    if(location==null)status=R.string.gps_unavailable
   }
  }
  fun stop() {shadowForeground=false;shadowEpoch++;shadowFloor=SystemClock.elapsedRealtimeNanos();foreground=false;googleSession?.stop();googleSession=null;if(listening)runCatching{manager.removeUpdates(listener)};listening=false;location=null;cachedFix=false;googleFix=false;clearFix()}
  fun start() {
   if(!gpsEnabled || foreground)return
   if(ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {status=R.string.gps_precise_required;return}
   foreground=true
   shadowForeground=true;shadowEpoch++;shadowFloor=SystemClock.elapsedRealtimeNanos()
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
   if(!listening && googleSession==null){shadowForeground=false;foreground=false;if(location==null)status=R.string.gps_unavailable}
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
   if(location===fix){location=null;cachedFix=false;googleFix=false;status=R.string.gps_wait;clearFix()}
  }
 }

 val confirmation=remember(roadStore,roadEnabled,gpsEnabled,showSpeed,roadRevision){LimitConfirmation()}
 var limitReading by remember(confirmation){mutableStateOf<Pair<LimitFix,Int>?>(null)}
 var limitStatus by remember(confirmation){mutableStateOf(LimitStatus.WAIT_GPS)}
 fun asLimitFix(l:Location?,cached:Boolean):LimitFix?{
  if(l==null||cached||l.isFromMockProvider||!l.hasSpeed()||!l.hasBearing()||!l.hasBearingAccuracy())return null
  return LimitFix(l.latitude,l.longitude,l.accuracy,l.bearing,l.bearingAccuracyDegrees,l.speed,l.elapsedRealtimeNanos/1_000_000L)
 }
 // Shadow evaluation is opt-in, foreground-only and never feeds roadLimit.
 // Separate single worker keeps DriveRoad ownership stable; conflate latest fix.
 LaunchedEffect(roadStore,shadowEnabled,gpsEnabled,shadowForeground,shadowEpoch,roadRevision){
  if(!shadowEnabled||!gpsEnabled||!shadowForeground||roadStore==null)return@LaunchedEffect
  val epoch=shadowEpoch
  val floor=shadowFloor
  val dispatcher=Executors.newSingleThreadExecutor().asCoroutineDispatcher()
  try{
   val probe=withContext(dispatcher){RoadShadowProbe()}
   snapshotFlow{location to cachedFix}.conflate().collect{(l,cached)->
    val now=SystemClock.elapsedRealtime()
    if(l==null||cached||l.isFromMockProvider||!l.hasAccuracy()||l.elapsedRealtimeNanos<=floor||
     !l.accuracy.isFinite()||l.accuracy<=0f||(now-l.elapsedRealtimeNanos/1_000_000L) !in 0L..3500L){
     withContext(dispatcher){probe.reset()}
    }else{
     val fix=GpsFix(l.latitude,l.longitude,l.accuracy.toDouble(),l.elapsedRealtimeNanos/1_000_000L)
     val legacy=asLimitFix(l,cached)
     val comparison=try{
      val (stage,value)=withContext(dispatcher){roadStore.withShadowReader{probe.observe(it,fix)}}
      if(stage==MatchStage.DATA_ERROR||stage==MatchStage.OVERFLOW)ShadowComparison.ERROR
      else{
       val oldResult=legacy?.takeIf{RoadLimitPolicy.usable(it,SystemClock.elapsedRealtime())}?.let{roadStore.lookup(it)}
       if(oldResult?.status==LimitStatus.ERROR)ShadowComparison.ERROR
       else compareShadow(value,oldResult?.value)
      }
     }catch(e:CancellationException){throw e}
      catch(_:Exception){withContext(dispatcher){probe.reset()};ShadowComparison.ERROR}
     if(shadowForeground&&shadowEpoch==epoch&&SystemClock.elapsedRealtime()-fix.elapsedMs in 0L..3500L)
      shadowCallback(comparison)
    }
   }
  }finally{dispatcher.close()}
 }
 // Sequential collector: newer fixes conflate rather than cancel a disk query.
 LaunchedEffect(confirmation,sharedEnabled){
  limitReading=null;confirmation.reset()
  if(sharedEnabled||!gpsEnabled||!showSpeed||!roadEnabled||roadStore==null)return@LaunchedEffect
  snapshotFlow{location to cachedFix}.conflate().collect{(l,cached)->
   val fix=asLimitFix(l,cached)
   val now=SystemClock.elapsedRealtime()
   if(fix==null||!RoadLimitPolicy.usable(fix,now)){
    limitReading=null;confirmation.reset()
    limitStatus=when{
     l==null||cached||l.isFromMockProvider||!l.hasAccuracy()||l.accuracy>12f->LimitStatus.WAIT_GPS
     !l.hasSpeed()||l.speed<3f->LimitStatus.STATIONARY
     !l.hasBearing()||!l.hasBearingAccuracy()||l.bearingAccuracyDegrees>25f->LimitStatus.DIRECTION
     else->LimitStatus.WAIT_GPS
    }
   }else{
    val result=roadStore.lookup(fix)
    val completed=SystemClock.elapsedRealtime()
    val newest=asLimitFix(location,cachedFix)
    val valid=RoadLimitPolicy.usable(fix,completed)&&newest!=null&&RoadLimitPolicy.usable(newest,completed)
    val agreed=confirmation.accept(result.value?.takeIf{valid},fix.elapsedMs)
    if(!valid){limitReading=null;limitStatus=LimitStatus.SLOW}
    else if(result.value==null){limitReading=null;limitStatus=result.status}
    else if(agreed!=null&&newest!=null&&RoadLimitPolicy.canHold(fix,newest,completed)){limitReading=fix to agreed;limitStatus=LimitStatus.CONFIRMED}
    else{
     if(limitReading?.second!=result.value)limitReading=null
     limitStatus=if(newest!=null&&!RoadLimitPolicy.canHold(fix,newest,completed))LimitStatus.SLOW else LimitStatus.CONFIRMING
    }
   }
  }
 }
 LaunchedEffect(limitReading){
  val reading=limitReading?:return@LaunchedEffect
  kotlinx.coroutines.delay((RoadLimitPolicy.MAX_AGE_MS-(SystemClock.elapsedRealtime()-reading.first.elapsedMs)).coerceAtLeast(0L))
  if(limitReading==reading){limitReading=null;confirmation.reset();limitStatus=LimitStatus.WAIT_GPS}
 }
 val sharedCallback by rememberUpdatedState(onSharedSample)
 var sharedLimit by remember(sharedEnabled,roadEnabled,gpsEnabled,shadowEpoch){mutableStateOf<HomeSharedLimit?>(null)}
 var sharedStatus by remember(sharedEnabled,roadEnabled,gpsEnabled,shadowEpoch){mutableStateOf<LimitStatus?>(null)}
 var sharedEligible by remember(sharedEnabled,roadEnabled,gpsEnabled,shadowEpoch){mutableStateOf(false)}
 LaunchedEffect(sharedEnabled,gpsEnabled,roadEnabled,showSpeed,shadowForeground,shadowEpoch){
  sharedLimit=null;sharedStatus=null;sharedEligible=false
  if(!sharedEnabled||!gpsEnabled||!roadEnabled||!showSpeed||!shadowForeground)return@LaunchedEffect
  val recent=linkedMapOf<Long,LimitFix>()
  var sample:HomeSharedLimit?=null
  val probe=com.archimede.roadshared.SharedRoadProbe(context){a,b,c,d->
   sharedStatus=if(d)LimitStatus.ERROR else if(a==null)LimitStatus.UNKNOWN else LimitStatus.CONFIRMING
   sharedCallback(a,b,c,d)
  }
  probe.onOwnLimit={kmh,elapsed,origin->
   val f=elapsed?.let{recent[it]}
   sample=if(f!=null&&kmh!=null)HomeSharedLimitPolicy.create(f,kmh,origin)else null
   if(sample==null)sharedLimit=null
  }
  try{
   while(true){
    val now=SystemClock.elapsedRealtime()
    val f=asLimitFix(location,cachedFix)?.takeIf{RoadLimitPolicy.usable(it,now)&&now-it.elapsedMs<=1500L}
    sharedEligible=f!=null
    if(f==null){recent.clear();sample=null;sharedLimit=null;sharedStatus=null;probe.offer(null,null)}
    else{
     recent[f.elapsedMs]=f
     while(recent.size>8)recent.remove(recent.keys.first())
     probe.offer(com.archimede.roadshared.SharedRoadFix(f.lat,f.lon,f.accuracy.toDouble(),f.elapsedMs,f.bearing.toDouble(),f.speed.toDouble()),null)
     sharedLimit=HomeSharedLimitPolicy.current(sample,f,now)
    }
    kotlinx.coroutines.delay(150)
   }
  }finally{probe.onOwnLimit=null;probe.close();sharedLimit=null;sharedStatus=null;sharedEligible=false;recent.clear()}
 }
 val currentLimitFix=asLimitFix(location,cachedFix)
 val shared=if(sharedEnabled&&roadEnabled&&gpsEnabled&&showSpeed&&shadowForeground)HomeSharedLimitPolicy.current(sharedLimit,currentLimitFix,SystemClock.elapsedRealtime())else null
 val centralEligible=roadEnabled&&gpsEnabled&&showSpeed&&shadowForeground&&sharedEligible
 val diagnosticStatus=if(sharedEnabled)HomeSharedLimitPolicy.status(centralEligible,shared!=null,sharedStatus)else limitStatus
 LaunchedEffect(roadDiagnostics,diagnosticStatus){if(roadDiagnostics)onLimitStatus(diagnosticStatus)}
 val roadLimit=if(sharedEnabled)shared?.kmh else limitReading?.takeIf{reading->roadEnabled&&gpsEnabled&&showSpeed&&currentLimitFix!=null&&RoadLimitPolicy.canHold(reading.first,currentLimitFix,SystemClock.elapsedRealtime())}?.second
 val speed=rememberGpsSpeed(location,gpsEnabled&&showSpeed,cachedFix)
 val fix=location
 val gpsText=if(fix!=null)stringResource(if(cachedFix)R.string.gps_cached_accuracy else R.string.gps_accuracy,fix.accuracy.roundToInt())else stringResource(status)
 // Stable status slot, independent of actual fix; no change to location/road/Trip policies.
 val statusText=if(fix==null||cachedFix)gpsText else ""
 val scale=LocalDensity.current.fontScale
 SubcomposeLayout(Modifier.fillMaxWidth().padding(vertical=2.dp)){constraints->
  val loose=constraints.copy(minWidth=0,minHeight=0,maxHeight=Constraints.Infinity)
  val lines=CockpitLayoutPolicy.gpsStatusLines(constraints.maxWidth.toDp().value,scale)
  val statusPlaceable=subcompose("gps_status"){
   Text(statusText,modifier=Modifier.testTag("gps_status"),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,minLines=lines,maxLines=lines,overflow=TextOverflow.Ellipsis)
  }.single().measure(loose)
  val before=3.dp.roundToPx()
  val after=1.dp.roundToPx()
  val outer=2*2.dp.roundToPx()
  val reserved=(statusPlaceable.height+before+after+outer).toDp().value
  val preferred=panelBudget?.let{CockpitLayoutPolicy.fitGaugeHeight(gaugeHeight.value,it.value,reserved,scale)}?:gaugeHeight.value
  val gauge=if(showSpeed)subcompose("gps_dial"){
   GtSpeedDial(speed,roadLimit,preferred.dp,dark,shared?.approximate==true)
  }.single().measure(loose)else null
  val dialHeight=gauge?.height?:0
  layout(constraints.maxWidth,dialHeight+before+statusPlaceable.height+after){
   if(gauge!=null)gauge.placeRelative((constraints.maxWidth-gauge.width)/2,0)
   statusPlaceable.placeRelative((constraints.maxWidth-statusPlaceable.width)/2,dialHeight+before)
  }
 }
}
