package com.archimede.drivehome

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

internal data class CockpitWeather(val temperature:Int,val category:Int,val received:Long,val clock:String)
private fun requestWeather(area:WeatherPolicy.Area):CockpitWeather? {
 val url=URL("https://api.open-meteo.com/v1/forecast?latitude=${area.latitude}&longitude=${area.longitude}&current=temperature_2m,weather_code&temperature_unit=celsius")
 val connection=url.openConnection() as HttpsURLConnection
 try {
  connection.instanceFollowRedirects=false
  connection.connectTimeout=8000
  connection.readTimeout=8000
  connection.useCaches=false
  if(connection.responseCode!=200)return null
  val raw=connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
   val buffer=CharArray(1024)
   val out=StringBuilder()
   while(true){val n=reader.read(buffer);if(n<0)break;if(out.length+n>32768)return null;out.append(buffer,0,n)}
   out.toString()
  }
  val current=JSONObject(raw).getJSONObject("current")
  val temperature=current.getDouble("temperature_2m")
  val category=WeatherPolicy.category(current.getInt("weather_code"))?:return null
  if(!WeatherPolicy.validTemperature(temperature))return null
  return CockpitWeather(temperature.roundToInt(),category,SystemClock.elapsedRealtime(),LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")))
 } finally { connection.disconnect() }
}

@Composable internal fun rememberCockpitWeather(enabled:Boolean,home:Boolean,fix:Location?):CockpitWeather? {
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 var resumed by remember(lifecycle){mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))}
 DisposableEffect(lifecycle){
  val observer=LifecycleEventObserver{_,_->resumed=lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)}
  lifecycle.addObserver(observer)
  onDispose{lifecycle.removeObserver(observer)}
 }
 val latestFix by rememberUpdatedState(fix)
 var result by remember{mutableStateOf<CockpitWeather?>(null)}
 var lastAttempt by remember{mutableStateOf<Long?>(null)}
 LaunchedEffect(enabled,home,resumed){
  if(!enabled){result=null;return@LaunchedEffect}
  if(!home||!resumed)return@LaunchedEffect
  while(true){
   val now=SystemClock.elapsedRealtime()
   if(result?.let{!WeatherPolicy.fresh(now,it.received)}==true)result=null
   val permitted=ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
   if(!permitted)result=null
   val f=latestFix
   val area=if(permitted&&f!=null&&f.hasAccuracy()&&!f.isFromMockProvider)
    WeatherPolicy.area(f.latitude,f.longitude,(SystemClock.elapsedRealtimeNanos()-f.elapsedRealtimeNanos)/1_000_000L,f.accuracy) else null
   if(area!=null&&WeatherPolicy.due(now,lastAttempt)){
    lastAttempt=now
    val sample=try{withContext(Dispatchers.IO){requestWeather(area)}}catch(e:CancellationException){throw e}catch(_:Exception){null}
    if(sample!=null)result=sample
   }
   delay(5000L)
  }
 }
 return result?.takeIf{enabled&&home&&resumed&&WeatherPolicy.fresh(SystemClock.elapsedRealtime(),it.received)}
}

@Composable internal fun WeatherHeader(value:CockpitWeather?,enabled:Boolean,gps:Boolean,modifier:Modifier,ink:Color,muted:Color,onClick:()->Unit){
 Column(modifier.heightIn(min=48.dp).clickable(onClick=onClick)){
  if(value!=null){
   val condition=when(value.category){0->R.string.weather_clear;1->R.string.weather_partly;2->R.string.weather_cloudy;3->R.string.weather_fog;4->R.string.weather_rain;5->R.string.weather_snow;else->R.string.weather_storm}
   Text("${value.temperature}°C · "+stringResource(condition),fontSize=15.sp,fontWeight=FontWeight.SemiBold,color=ink,maxLines=2)
   Text(stringResource(R.string.weather_attribution,value.clock),style=MaterialTheme.typography.labelSmall,color=muted)
  }else{
   Text(stringResource(R.string.gt_weather),fontSize=14.sp,fontWeight=FontWeight.Medium,color=ink)
   Text(stringResource(if(!enabled)R.string.weather_disabled else if(!gps)R.string.weather_needs_gps else R.string.gt_weather_unavailable),style=MaterialTheme.typography.labelSmall,color=muted)
  }
 }
}
