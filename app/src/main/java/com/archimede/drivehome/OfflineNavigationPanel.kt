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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.expressions.Expression
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import org.maplibre.android.style.layers.PropertyFactory
import kotlin.math.*

private fun initialCenter(p:MapPosition):LatLng {
 val n=(1 shl p.zoom).toDouble()
 return LatLng(Math.toDegrees(atan(sinh(PI*(1-2*(p.y+.5)/n)))),(p.x+.5)/n*360-180)
}

private fun localStyle(path:String?,info:MapInfo?,dark:Boolean):String {
 val sources=JSONObject()
 val layers=JSONArray()
 fun layer(id:String,type:String,paint:JSONObject,sourceLayer:String?=null,source:String?=null) {
  val obj=JSONObject().put("id",id).put("type",type).put("paint",paint)
  if(source!=null)obj.put("source",source)
  if(sourceLayer!=null)obj.put("source-layer",sourceLayer)
  layers.put(obj)
 }
 fun paint(key:String,value:Any)=JSONObject().put(key,value)
 layer("base","background",paint("background-color",if(dark)"#22292e" else "#e9e7df"))
 if(path!=null && info!=null) {
  val vector=info.format=="pbf"
  sources.put("local",JSONObject().put("type",if(vector)"vector" else "raster").put("url","mbtiles://"+path).put("minzoom",info.minZoom).put("maxzoom",info.maxZoom).put("attribution",info.attribution.ifBlank{if(vector)"© OpenStreetMap contributors" else "Imported map"}).apply{if(!vector)put("tileSize",256)})
  if(vector) {
   layer("land","fill",paint("fill-color",if(dark)"#29372e" else "#d7e5cd"),"landcover","local")
   layer("water","fill",paint("fill-color",if(dark)"#28465e" else "#a5cfe3"),"water","local")
   layer("building","fill",paint("fill-color",if(dark)"#43474b" else "#d4c9bf"),"building","local")
   layer("road-edge","line",JSONObject().put("line-color",if(dark)"#101519" else "#b1a99e").put("line-width",5),"transportation","local")
   layer("road","line",JSONObject().put("line-color",if(dark)"#c2bbb0" else "#ffffff").put("line-width",3),"transportation","local")
  } else layer("raster","raster",JSONObject().put("raster-opacity",1.0),source="local")
 }
 sources.put("gps-accuracy",JSONObject().put("type","geojson").put("data",JSONObject().put("type","FeatureCollection").put("features",JSONArray())))
 layer("gps-accuracy","fill",JSONObject().put("fill-color","#3b91ef").put("fill-opacity",0.18),source="gps-accuracy")
 sources.put("gps",JSONObject().put("type","geojson").put("data",JSONObject().put("type","FeatureCollection").put("features",JSONArray())))
 layer("position","circle",JSONObject().put("circle-radius",8).put("circle-color","#3b91ef").put("circle-stroke-color","#ffffff").put("circle-stroke-width",2),source="gps")
 return JSONObject().put("version",8).put("sources",sources).put("layers",layers).toString()
}

@Composable fun OfflineNavigationPanel(modifier:Modifier,label:String,navigator:String,navOptions:List<Pair<String,String>>,selectNavigator:(String)->Unit,store:OfflineMapStore,info:MapInfo?,revision:Int,busy:Boolean,error:Boolean,dark:Boolean,gpsEnabled:Boolean,setGps:(Boolean)->Unit,online:Boolean,assisted:Boolean,google:Boolean,headingUp:Boolean,autoZoom:Boolean,expanded:Boolean,onExpand:()->Unit,openSettings:()->Unit,pick:()->Unit,navigate:()->Unit) {
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 var location by remember { mutableStateOf<Location?>(null) }
 var status by remember { mutableIntStateOf(R.string.gps_off) }
 var follow by remember { mutableStateOf(gpsEnabled) }
 var cachedFix by remember { mutableStateOf(false) }
 var googleFix by remember { mutableStateOf(false) }
 var recenter by remember { mutableIntStateOf(0) }
 var navMenu by remember { mutableStateOf(false) }
 val permissions=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
  val granted=result[Manifest.permission.ACCESS_FINE_LOCATION]==true
  setGps(granted);follow=granted
  status=if(granted)R.string.gps_wait else R.string.gps_precise_required
 }
 val startGps:()->Unit={
  if(ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED) {setGps(true);follow=true}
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

 Card(modifier,shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
  Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
   Row(verticalAlignment=Alignment.CenterVertically) {
    Text(stringResource(R.string.navigation),modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleMedium,maxLines=1,overflow=TextOverflow.Ellipsis)
    Box(Modifier.widthIn(max=140.dp)) {
     TextButton(onClick={navMenu=true},contentPadding=PaddingValues(horizontal=4.dp)){Text(label+" ▾",maxLines=1,overflow=TextOverflow.Ellipsis)}
     DropdownMenu(expanded=navMenu,onDismissRequest={navMenu=false}) {
      navOptions.forEach { (id,name) ->
       DropdownMenuItem(text={Text((if(id==navigator)"✓  " else "")+name)},onClick={navMenu=false;selectNavigator(id)})
      }
     }
    }
    if(navigator!="drivehome") TextButton(onClick=navigate,contentPadding=PaddingValues(horizontal=4.dp)){Text(stringResource(R.string.open_external_app),maxLines=1)}
   }
   Box(Modifier.weight(1f).fillMaxWidth()) {
    key(revision,dark,info,online) {
     LocalMap(Modifier.fillMaxSize(),store,info,dark,online,location,follow,recenter,headingUp,autoZoom,{follow=false})
    }
    if(info==null && !online) Column(Modifier.align(Alignment.Center).padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally) {
     if(busy) CircularProgressIndicator(Modifier.size(26.dp))
     else FilledTonalButton(onClick=pick){Text(stringResource(R.string.import_map))}
     if(error) Text(stringResource(R.string.map_invalid),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelSmall)
    }
   }
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
    Column(Modifier.weight(1f)) {
     val fix=location
     val description=if(fix!=null)stringResource(if(cachedFix) R.string.gps_cached_accuracy else R.string.gps_accuracy,fix.accuracy.roundToInt()) else stringResource(status)
     Text(description,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
     Text("DriveHome · "+stringResource(if(online)R.string.map_online_mode else R.string.map_offline_mode)+(if(googleFix)" · GPS Google" else ""),style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
    val center:()->Unit={
     if(gpsEnabled && ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED){follow=true;recenter++}
     else startGps()
    }
    if(!gpsEnabled || !follow) FilledTonalButton(onClick=center,contentPadding=PaddingValues(horizontal=10.dp)) {
     Text(stringResource(if(gpsEnabled)R.string.recenter else R.string.gps_enable),maxLines=1)
    } else FilledTonalIconButton(onClick=center) {
     Icon(painterResource(R.drawable.ic_locate),contentDescription=stringResource(R.string.gps_center))
    }
    IconButton(onClick=onExpand){Icon(painterResource(if(expanded)R.drawable.ic_collapse_map else R.drawable.ic_expand_map),contentDescription=stringResource(if(expanded)R.string.collapse_map else R.string.expand_map))}
    IconButton(onClick=openSettings){Icon(painterResource(R.drawable.ic_map_settings),contentDescription=stringResource(R.string.map_settings))}
   }
   if(navigator=="drivehome") Text(stringResource(R.string.internal_map_preview),style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
   Text(if(online)"© OpenStreetMap · OpenFreeMap · OpenMapTiles" else if(info==null)stringResource(R.string.map_empty) else info.attribution.ifBlank{if(info.format=="pbf")"© OpenStreetMap contributors" else stringResource(R.string.map_source)},maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
  }
 }
}

@Composable private fun LocalMap(modifier:Modifier,store:OfflineMapStore,info:MapInfo?,dark:Boolean,online:Boolean,location:Location?,follow:Boolean,recenter:Int,headingUp:Boolean,autoZoom:Boolean,onGesture:()->Unit) {
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 val currentGesture by rememberUpdatedState(onGesture)
 var map by remember { mutableStateOf<MapLibreMap?>(null) }
 var style by remember { mutableStateOf<Style?>(null) }
 var failed by remember { mutableStateOf(false) }
 var rendered by remember { mutableStateOf<Location?>(null) }
 var lastTarget by remember { mutableStateOf<Location?>(null) }
 var lastFollow by remember { mutableStateOf(false) }
 var lastHeadingMode by remember { mutableStateOf(false) }
 var lastRecenter by remember { mutableIntStateOf(-1) }
 var renderedBearing by remember { mutableStateOf<Double?>(null) }
 val view=remember {
  MapLibre.getInstance(context)
  MapLibre.setConnected(false)
  MapView(context,MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply {onCreate(null)}
 }
 DisposableEffect(view,lifecycle) {
  var started=false;var resumed=false;var disposed=false
  fun start(){if(!started){view.onStart();started=true}}
  fun resume(){start();if(!resumed){MapLibre.setConnected(online);view.onResume();resumed=true}}
  fun pause(){MapLibre.setConnected(false);if(resumed){view.onPause();resumed=false}}
  fun stop(){pause();if(started){view.onStop();started=false}}
  val observer=LifecycleEventObserver { _,event -> when(event) {
   Lifecycle.Event.ON_START->start();Lifecycle.Event.ON_RESUME->resume();Lifecycle.Event.ON_PAUSE->pause();Lifecycle.Event.ON_STOP->stop();else->Unit
  }}
  lifecycle.addObserver(observer)
  if(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))start()
  if(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))resume()
  view.addOnDidFailLoadingMapListener { failed=true }
  view.getMapAsync { m ->
   if(!disposed) {
    map=m
    m.addOnCameraMoveStartedListener { reason ->
     if(reason==MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE){currentGesture()}
    }
    m.moveCamera(CameraUpdateFactory.newLatLngZoom(if(online)LatLng(42.5,12.5)else info?.let{initialCenter(it.initial)} ?: LatLng(0.0,0.0),if(online)5.0 else info?.initial?.zoom?.toDouble() ?: 1.0))
    val builder=if(online)Style.Builder().fromUri(if(dark)"https://tiles.openfreemap.org/styles/fiord" else "https://tiles.openfreemap.org/styles/liberty") else Style.Builder().fromJson(localStyle(if(info!=null)store.file.absolutePath else null,info,dark))
    m.setStyle(builder) { s->
     if(!disposed) {
      if(online) {
       s.addSource(GeoJsonSource("gps-accuracy","{\"type\":\"FeatureCollection\",\"features\":[]}"))
       s.addLayer(FillLayer("drivehome-accuracy","gps-accuracy").withProperties(PropertyFactory.fillColor(android.graphics.Color.rgb(59,145,239)),PropertyFactory.fillOpacity(0.18f)))
       s.addSource(GeoJsonSource("gps","{\"type\":\"FeatureCollection\",\"features\":[]}"))
       s.addLayer(CircleLayer("drivehome-position","gps").withProperties(PropertyFactory.circleRadius(8f),PropertyFactory.circleColor(android.graphics.Color.rgb(59,145,239)),PropertyFactory.circleStrokeColor(android.graphics.Color.WHITE),PropertyFactory.circleStrokeWidth(2f)))
      }
      // Same marker layers for local and online styles. No remote marker assets.
      s.addImage("drivehome-arrow-icon",directionBitmap())
      s.addSource(GeoJsonSource("gps-direction","{\"type\":\"FeatureCollection\",\"features\":[]}"))
      s.addLayer(SymbolLayer("drivehome-arrow","gps-direction").withProperties(
       PropertyFactory.iconImage("drivehome-arrow-icon"),
       PropertyFactory.iconSize(0.75f),
       PropertyFactory.iconAllowOverlap(true),
       PropertyFactory.iconIgnorePlacement(true),
       PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
       PropertyFactory.iconRotate(Expression.get("bearing"))
      ))
      if(online && dark) improveNightRoads(s)
      failed=false;style=s
     }
    }
   }
  }
  onDispose {disposed=true;lifecycle.removeObserver(observer);stop();view.onDestroy()}
 }
 LaunchedEffect(style,map,location,follow,recenter,headingUp,autoZoom) {
  val s=style ?: return@LaunchedEffect
  val m=map ?: return@LaunchedEffect
  val l=location
  fun render(point:Location?,direction:Double?) {
   val empty="{\"type\":\"FeatureCollection\",\"features\":[]}"
   val json=if(point==null) empty else JSONObject().put("type","Feature").put("geometry",JSONObject().put("type","Point").put("coordinates",JSONArray().put(point.longitude).put(point.latitude))).put("properties",JSONObject().apply{if(direction!=null)put("bearing",(direction+360.0)%360.0)}).toString()
   s.getSourceAs<GeoJsonSource>("gps")?.setGeoJson(if(direction==null)json else empty)
   s.getSourceAs<GeoJsonSource>("gps-direction")?.setGeoJson(if(direction!=null)json else empty)
   s.getSourceAs<GeoJsonSource>("gps-accuracy")?.setGeoJson(accuracyGeoJson(point))
  }
  if(l==null){
   rendered=null;lastTarget=null;lastRecenter=-1;lastFollow=false
   renderedBearing=null;render(null,null)
   return@LaunchedEffect
  }
  if(!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))return@LaunchedEffect
  val old=rendered
  val previousTarget=lastTarget
  val recentering=follow && (!lastFollow || lastRecenter!=recenter || old==null)
  val modeChanged=headingUp!=lastHeadingMode
  lastFollow=follow;lastHeadingMode=headingUp;lastRecenter=recenter;lastTarget=Location(l)
  val target=Location(l)
  // Suppress only small stationary jitter. Accuracy and timestamps still come from the real fix.
  if(old!=null && l.hasSpeed() && MotionPolicy.stationaryJitter(l.speed,old.distanceTo(l),l.accuracy)) {
   target.latitude=old.latitude;target.longitude=old.longitude
  }
  val start=old ?: target
  val cameraStart=m.cameraPosition
  val desiredZoom=MotionPolicy.navigationZoom(if(l.hasSpeed())l.speed else null,autoZoom)
  val zoomLimit=if(online)19.0 else (info?.maxZoom?.toDouble() ?: 16.0)
  val finalZoom=if(recentering || (autoZoom && follow))desiredZoom.coerceAtMost(zoomLimit) else cameraStart.zoom
  val oldDirection=renderedBearing
  val measuredDirection=if(l.hasSpeed() && l.hasBearing() && l.hasBearingAccuracy() && MotionPolicy.reliableBearing(l.speed,l.bearingAccuracyDegrees) && l.bearing.isFinite())l.bearing.toDouble() else null
  val targetDirection=measuredDirection ?: if(l.hasSpeed() && l.speed<=0.8f)oldDirection else null
  val bearing=if(!headingUp)0.0 else targetDirection ?: if(modeChanged)0.0 else cameraStart.bearing
  val duration=if(old==null || recentering || modeChanged)0L else MotionPolicy.duration(previousTarget?.let{(l.elapsedRealtimeNanos-it.elapsedRealtimeNanos)/1_000_000L} ?: 1000L)
  fun frame(f:Double) {
   val point=Location(target).apply {
    latitude=start.latitude+(target.latitude-start.latitude)*f
    longitude=MotionPolicy.interpolateAngle(start.longitude,target.longitude,f)
   }
   rendered=point
   val direction=targetDirection?.let{ if(oldDirection==null)it else MotionPolicy.interpolateAngle(oldDirection,it,f) }
   renderedBearing=direction
   render(point,direction)
   if(follow) {
    val angle=MotionPolicy.interpolateAngle(cameraStart.bearing,bearing,f)
    m.moveCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(LatLng(point.latitude,point.longitude)).zoom(cameraStart.zoom+(finalZoom-cameraStart.zoom)*f).bearing((angle+360.0)%360.0).tilt(cameraStart.tilt).build()))
   }
  }
  if(duration==0L)frame(1.0)
  else {
   val begun=withFrameNanos{it}
   var lastFrame=begun
   while(true) {
    val now=withFrameNanos{it}
    if(!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))break
    val fraction=((now-begun)/1_000_000.0/duration).coerceIn(0.0,1.0)
    if(fraction>=1.0 || now-lastFrame>=33_000_000L){
     frame(fraction);lastFrame=now
    }
    if(fraction>=1.0)break
   }
  }
 }
 Box(modifier) {
  AndroidView(factory={view},modifier=Modifier.fillMaxSize())
  if(failed) Text(stringResource(R.string.map_render_failed),modifier=Modifier.align(Alignment.Center),color=MaterialTheme.colorScheme.error)
 }
}

private fun accuracyGeoJson(location:Location?):String {
 if(location==null || !location.hasAccuracy())return "{\"type\":\"FeatureCollection\",\"features\":[]}"
 val radius=location.accuracy.toDouble()/6371000.0
 val latitude=Math.toRadians(location.latitude)
 val longitude=Math.toRadians(location.longitude)
 val ring=JSONArray()
 for(i in 0..48) {
  val theta=2*PI*(i%48)/48
  val lat=asin((sin(latitude)*cos(radius)+cos(latitude)*sin(radius)*cos(theta)).coerceIn(-1.0,1.0))
  val lon=longitude+atan2(sin(theta)*sin(radius)*cos(latitude),cos(radius)-sin(latitude)*sin(lat))
  ring.put(JSONArray().put(Math.toDegrees(lon)).put(Math.toDegrees(lat)))
 }
 return JSONObject().put("type","Feature").put("properties",JSONObject()).put("geometry",JSONObject().put("type","Polygon").put("coordinates",JSONArray().put(ring))).toString()
}

private fun directionBitmap():Bitmap {
 val bitmap=Bitmap.createBitmap(48,48,Bitmap.Config.ARGB_8888)
 bitmap.density=android.util.DisplayMetrics.DENSITY_DEFAULT
 val canvas=Canvas(bitmap)
 val path=Path().apply {moveTo(24f,4f);lineTo(42f,42f);lineTo(24f,33f);lineTo(6f,42f);close()}
 val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {color=android.graphics.Color.rgb(36,121,219);style=Paint.Style.FILL}
 canvas.drawPath(path,paint)
 paint.color=android.graphics.Color.WHITE;paint.style=Paint.Style.STROKE;paint.strokeWidth=3f;paint.strokeJoin=Paint.Join.ROUND
 canvas.drawPath(path,paint)
 return bitmap
}

private fun improveNightRoads(style:Style) {
 // Keep the upstream geometry, widths and filters. Only adjust selected road fills.
 style.layers.filterIsInstance<LineLayer>().forEach { layer ->
  val id=layer.id.lowercase(java.util.Locale.ROOT)
  if(layer.sourceLayer=="transportation" && listOf("road","highway","bridge","tunnel").any{id.contains(it)} &&
   listOf("case","casing","rail","ferry","path","track","pedestrian","dash","outline").none{id.contains(it)}) {
   val color=if(listOf("motorway","trunk","primary").any{id.contains(it)})"#9DA6B3" else "#718095"
   layer.setProperties(PropertyFactory.lineColor(color))
  }
 }
}
