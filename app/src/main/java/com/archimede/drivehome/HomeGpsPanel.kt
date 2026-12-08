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
@Composable internal fun HomeGpsPanel(gpsEnabled:Boolean,setGps:(Boolean)->Unit,onSolarFix:(Location)->Unit,assisted:Boolean,google:Boolean,showSpeed:Boolean,dark:Boolean,onFixCleared:()->Unit,gaugeHeight:androidx.compose.ui.unit.Dp=154.dp,roadStore:RoadLimitStore?=null,roadEnabled:Boolean=false,roadRevision:Int=0,roadDiagnostics:Boolean=false,shadowEnabled:Boolean=false,onShadowComparison:(ShadowComparison)->Unit={},onTripFix:(Location?)->Unit={}) {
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
   override fun onProviderDisabled(provider:String) {currentTripFix(null);shadowEpoch++;shadowFloor=SystemClock.elapsedRealtimeNanos();if(location==null)status=R.string.gps_unavailable}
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
 LaunchedEffect(confirmation){
  if(!gpsEnabled||!showSpeed||!roadEnabled||roadStore==null)return@LaunchedEffect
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
 val currentLimitFix=asLimitFix(location,cachedFix)
 val roadLimit=limitReading?.takeIf{reading->roadEnabled&&gpsEnabled&&showSpeed&&currentLimitFix!=null&&RoadLimitPolicy.canHold(reading.first,currentLimitFix,SystemClock.elapsedRealtime())}?.second
 val speed=rememberGpsSpeed(location,gpsEnabled&&showSpeed)
 val fix=location
 val gpsText=if(fix!=null)stringResource(if(cachedFix)R.string.gps_cached_accuracy else R.string.gps_accuracy,fix.accuracy.roundToInt())else stringResource(status)
 BoxWithConstraints(Modifier.fillMaxWidth()){
  val compact=gaugeHeight<132.dp
  val speedFont=if(compact)56.sp else if(maxWidth>=340.dp)96.sp else 76.sp
  val limitFont=if(compact)48.sp else if(maxWidth>=340.dp)80.sp else 58.sp
  val accent=MaterialTheme.colorScheme.primary
  val outline=MaterialTheme.colorScheme.outline
  val track=MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.25f)
  val progress=(speed?.coerceIn(0,240)?:0)/240f
  val animated=androidx.compose.animation.core.animateFloatAsState(progress,label="gtSpeed").value
  Column(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally){
   if(showSpeed){
    Box(Modifier.fillMaxWidth().heightIn(min=gaugeHeight),contentAlignment=Alignment.Center){
     Canvas(Modifier.matchParentSize()){
      val w=size.width;val h=size.height
      fun edge(left:Boolean):Path=Path().apply{
       val a=if(left)1f else -1f;val origin=if(left)0f else w
       moveTo(origin+a*w*.25f,h*.12f);lineTo(origin+a*w*.12f,h*.12f)
       lineTo(origin+a*w*.035f,h*.50f);lineTo(origin+a*w*.12f,h*.88f);lineTo(origin+a*w*.20f,h*.88f)
      }
      if(dark){
       // Lightweight vector honeycomb along the wings only; no bitmap or fake readings.
       val cell=9.dp.toPx()
       val grid=Path()
       val stepY=cell*1.73f
       val cols=(w/(cell*1.5f)).toInt()+1
       val rows=(h/stepY).toInt()+1
       for(ix in 0..cols)for(iy in 0..rows){
        val x=ix*cell*1.5f
        val y=iy*stepY+(if(ix%2==0)0f else stepY*.5f)
        if((x<w*.20f||x>w*.80f)&&y>=0f&&y<=h){
         for(k in 0..5){
          val a=k*Math.PI/3
          val px=x+(kotlin.math.cos(a)*cell*.92f).toFloat()
          val py=y+(kotlin.math.sin(a)*cell*.92f).toFloat()
          if(k==0)grid.moveTo(px,py)else grid.lineTo(px,py)
         }
         grid.close()
        }
       }
       drawPath(grid,Color(0xFF54565B).copy(alpha=.18f),style=Stroke(.7.dp.toPx()))
       val wings=Path().apply{
        moveTo(0f,h*.96f);lineTo(w*.22f,h*.79f)
        moveTo(w,h*.96f);lineTo(w*.78f,h*.79f)
       }
       for(i in 4 downTo 1)drawPath(wings,accent.copy(alpha=.025f*i),style=Stroke((i*3).dp.toPx(),cap=StrokeCap.Round))
       drawPath(wings,accent.copy(alpha=.7f),style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
      }
      val wash=androidx.compose.ui.graphics.Brush.verticalGradient(listOf(outline.copy(alpha=if(dark).18f else .10f),Color.Transparent))
      drawPath(Path().apply{moveTo(w*.25f,h*.12f);lineTo(w*.12f,h*.12f);lineTo(w*.035f,h*.50f);lineTo(w*.12f,h*.88f);lineTo(w*.20f,h*.88f);lineTo(w*.10f,h*.50f);close()},brush=wash)
      drawPath(edge(true),outline.copy(alpha=.75f),style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
      drawPath(edge(false),outline.copy(alpha=.75f),style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
      // Dark GT rim is decorative, independent of speed/limit validity.
      if(dark||speed!=null&&speed>0){
       if(dark)for(i in 4 downTo 1)drawPath(edge(true),accent.copy(alpha=.035f*i),style=Stroke((i*3).dp.toPx(),cap=StrokeCap.Round))
       else drawPath(edge(true),accent.copy(alpha=.12f),style=Stroke(9.dp.toPx(),cap=StrokeCap.Round))
       drawPath(edge(true),accent,style=Stroke(2.8.dp.toPx(),cap=StrokeCap.Round))
       if(dark)drawPath(edge(true),Color(0xFFFF7580),style=Stroke(.7.dp.toPx(),cap=StrokeCap.Round))
      }
     }
     if(roadLimit==null){
      Column(Modifier.padding(horizontal=52.dp,vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally){
       Text(speed?.toString()?:"—",fontSize=speedFont,lineHeight=speedFont,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,maxLines=1)
       Text("km/h",fontSize=14.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
      }
     }else{
      Row(Modifier.fillMaxWidth().padding(horizontal=32.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
       Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
        Text(speed?.toString()?:"—",fontSize=limitFont,lineHeight=limitFont,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,maxLines=1,color=if(speed!=null&&speed>roadLimit)accent else MaterialTheme.colorScheme.onSurface)
        Text("km/h",fontSize=14.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
       }
       RoadLimitSign(roadLimit)
      }
     }
    }
    Canvas(Modifier.fillMaxWidth(.56f).height(5.dp)){
     drawLine(track,Offset(0f,size.height/2),Offset(size.width,size.height/2),strokeWidth=size.height,cap=StrokeCap.Round)
     if(speed!=null&&animated>0f)drawLine(accent,Offset(0f,size.height/2),Offset(size.width*animated,size.height/2),strokeWidth=size.height,cap=StrokeCap.Round)
    }
   }
   if(roadLimit!=null)Text("© OpenStreetMap contributors",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   if(roadDiagnostics&&roadEnabled&&showSpeed)Text(stringResource(limitStatus.label()),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis)
   Spacer(Modifier.height(8.dp))
   Text(gpsText,style=MaterialTheme.typography.labelMedium,color=if(fix!=null)Color(0xFF53B97B)else MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis)
   Spacer(Modifier.height(4.dp))
  }
 }
}
