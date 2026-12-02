package com.archimede.drivehome

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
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
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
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
 sources.put("gps",JSONObject().put("type","geojson").put("data",JSONObject().put("type","FeatureCollection").put("features",JSONArray())))
 layer("position","circle",JSONObject().put("circle-radius",8).put("circle-color","#3b91ef").put("circle-stroke-color","#ffffff").put("circle-stroke-width",2),source="gps")
 return JSONObject().put("version",8).put("sources",sources).put("layers",layers).toString()
}

@Composable fun OfflineNavigationPanel(modifier:Modifier,label:String,store:OfflineMapStore,info:MapInfo?,revision:Int,busy:Boolean,error:Boolean,dark:Boolean,gpsEnabled:Boolean,setGps:(Boolean)->Unit,pick:()->Unit,navigate:()->Unit) {
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 var location by remember { mutableStateOf<Location?>(null) }
 var status by remember { mutableIntStateOf(R.string.gps_off) }
 var follow by remember { mutableStateOf(false) }
 val permissions=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
  val granted=result[Manifest.permission.ACCESS_FINE_LOCATION]==true
  setGps(granted);follow=granted
  status=if(granted)R.string.gps_wait else R.string.gps_precise_required
 }
 val startGps:()->Unit={
  if(ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED) {setGps(true);follow=true}
  else permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
 }
 DisposableEffect(gpsEnabled,lifecycle) {
  val manager=context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
  var listening=false
  val listener=object:LocationListener {
   override fun onLocationChanged(value:Location) { location=value;status=R.string.gps_active }
   @Suppress("DEPRECATION")
   override fun onStatusChanged(provider:String?,status:Int,extras:android.os.Bundle?) {}
   override fun onProviderEnabled(provider:String) {status=R.string.gps_wait}
   override fun onProviderDisabled(provider:String) {location=null;status=R.string.gps_unavailable}
  }
  fun stop() { if(listening)manager.removeUpdates(listener);listening=false;location=null }
  fun start() {
   if(!gpsEnabled || listening)return
   if(ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {status=R.string.gps_precise_required;return}
   try {
    status=if(manager.isProviderEnabled(LocationManager.GPS_PROVIDER))R.string.gps_wait else R.string.gps_unavailable
    manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,2f,listener,Looper.getMainLooper())
    listening=true
   } catch(_:SecurityException){status=R.string.gps_precise_required} catch(_:IllegalArgumentException){status=R.string.gps_unavailable}
  }
  val observer=LifecycleEventObserver { _,event -> when(event) {Lifecycle.Event.ON_RESUME->start();Lifecycle.Event.ON_PAUSE,Lifecycle.Event.ON_STOP->stop();else->Unit} }
  lifecycle.addObserver(observer)
  if(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))start()
  if(!gpsEnabled){location=null;status=R.string.gps_off}
  onDispose { lifecycle.removeObserver(observer);stop() }
 }
 Card(modifier,shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
  Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
   Row(verticalAlignment=Alignment.CenterVertically) {
    Text(stringResource(R.string.navigation),modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
    TextButton(onClick=navigate){Text(label,maxLines=1,overflow=TextOverflow.Ellipsis)}
   }
   Box(Modifier.weight(1f).fillMaxWidth()) {
    key(revision,dark,info) {
     LocalMap(Modifier.fillMaxSize(),store,info,dark,location,follow,{follow=false})
    }
    if(info==null) Column(Modifier.align(Alignment.TopStart).padding(6.dp)) {
     if(busy) CircularProgressIndicator(Modifier.size(26.dp))
     else FilledTonalButton(onClick=pick){Text(stringResource(R.string.import_map))}
     if(error) Text(stringResource(R.string.map_invalid),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.labelSmall)
    }
    Row(Modifier.align(Alignment.BottomEnd).padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
     if(gpsEnabled) FilledTonalButton(onClick={setGps(false);follow=false}) {Text(stringResource(R.string.gps_off))}
     FilledTonalButton(onClick={if(gpsEnabled){follow=true}else startGps()}){Text(stringResource(if(gpsEnabled)R.string.gps_center else R.string.gps_enable))}
    }
   }
   Text(stringResource(status),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   Text(if(info==null)stringResource(R.string.map_empty) else info.attribution.ifBlank{if(info.format=="pbf")"© OpenStreetMap contributors" else stringResource(R.string.map_source)},maxLines=1,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
  }
 }
}

@Composable private fun LocalMap(modifier:Modifier,store:OfflineMapStore,info:MapInfo?,dark:Boolean,location:Location?,follow:Boolean,onGesture:()->Unit) {
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 val currentGesture by rememberUpdatedState(onGesture)
 var map by remember { mutableStateOf<MapLibreMap?>(null) }
 var style by remember { mutableStateOf<Style?>(null) }
 var failed by remember { mutableStateOf(false) }
 val view=remember {
  MapLibre.getInstance(context)
  MapLibre.setConnected(false)
  MapView(context,MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply {onCreate(null)}
 }
 DisposableEffect(view,lifecycle) {
  var started=false;var resumed=false;var disposed=false
  fun start(){if(!started){view.onStart();started=true}}
  fun resume(){start();if(!resumed){view.onResume();resumed=true}}
  fun pause(){if(resumed){view.onPause();resumed=false}}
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
    m.addOnCameraMoveStartedListener { reason -> if(reason==MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE)currentGesture() }
    m.moveCamera(CameraUpdateFactory.newLatLngZoom(info?.let{initialCenter(it.initial)} ?: LatLng(0.0,0.0),info?.initial?.zoom?.toDouble() ?: 1.0))
    m.setStyle(Style.Builder().fromJson(localStyle(if(info!=null)store.file.absolutePath else null,info,dark))) { s->if(!disposed)style=s }
   }
  }
  onDispose {disposed=true;lifecycle.removeObserver(observer);stop();view.onDestroy()}
 }
 LaunchedEffect(style,map,location,follow) {
  val s=style ?: return@LaunchedEffect
  val l=location
  val json=if(l==null) "{\"type\":\"FeatureCollection\",\"features\":[]}" else JSONObject().put("type","Feature").put("geometry",JSONObject().put("type","Point").put("coordinates",JSONArray().put(l.longitude).put(l.latitude))).put("properties",JSONObject()).toString()
  s.getSourceAs<GeoJsonSource>("gps")?.setGeoJson(json)
  if(l!=null && follow) {
   val m=map ?: return@LaunchedEffect
   m.easeCamera(CameraUpdateFactory.newLatLngZoom(LatLng(l.latitude,l.longitude),max(13.0,m.cameraPosition.zoom)),600)
  }
 }
 Box(modifier) {
  AndroidView(factory={view},modifier=Modifier.fillMaxSize())
  if(failed) Text(stringResource(R.string.map_render_failed),modifier=Modifier.align(Alignment.Center),color=MaterialTheme.colorScheme.error)
 }
}
