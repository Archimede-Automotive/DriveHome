package com.archimede.drivehome

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import java.io.IOException
import javax.net.ssl.HttpsURLConnection
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

internal data class CockpitWeather(val temperature:Int,val category:Int,val received:Long,val clock:String,val town:String?=null)
internal enum class WeatherStatus { GPS, LOADING, NETWORK, SERVICE, RETRY, READY }
internal data class WeatherDisplay(val sample:CockpitWeather?=null,val status:WeatherStatus=WeatherStatus.GPS)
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

@Composable internal fun rememberCockpitWeather(enabled:Boolean,home:Boolean,fix:Location?):WeatherDisplay {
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
 var status by remember{mutableStateOf(WeatherStatus.GPS)}
 var lastAttempt by remember{mutableStateOf<Long?>(null)}
 var failures by remember{mutableIntStateOf(0)}
 var catalog by remember{mutableStateOf<List<WeatherTownIndex.Town>?>(null)}
 LaunchedEffect(enabled,home,resumed){
  if(!enabled){result=null;lastAttempt=null;failures=0;status=WeatherStatus.GPS;return@LaunchedEffect}
  if(!home||!resumed)return@LaunchedEffect
  if(status==WeatherStatus.LOADING){failures=(failures+1).coerceAtMost(5);status=WeatherStatus.RETRY}
  while(true){
   val now=SystemClock.elapsedRealtime()
   if(result?.let{!WeatherPolicy.fresh(now,it.received)}==true)result=null
   val permitted=ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
   if(!permitted)result=null
   val f=latestFix
   val area=if(permitted&&f!=null&&f.hasAccuracy()&&!f.isFromMockProvider)
    WeatherPolicy.area(f.latitude,f.longitude,(SystemClock.elapsedRealtimeNanos()-f.elapsedRealtimeNanos)/1_000_000L,f.accuracy) else null
   if(area==null)status=WeatherStatus.GPS
   else if(WeatherPolicy.ready(now,lastAttempt,failures)){
    lastAttempt=now
    status=WeatherStatus.LOADING
    var error=WeatherStatus.SERVICE
    val sample=try{withContext(Dispatchers.IO){requestWeather(area)}}catch(e:CancellationException){failures=(failures+1).coerceAtMost(5);status=WeatherStatus.RETRY;throw e}catch(_:IOException){error=WeatherStatus.NETWORK;null}catch(_:Exception){null}
    if(sample!=null){
     if(catalog==null)catalog=withContext(Dispatchers.IO){
      runCatching{context.assets.open("weather/italy-towns.tsv").bufferedReader(Charsets.UTF_8).useLines{lines->lines.take(8000).mapNotNull(WeatherTownIndex::parse).toList()}}.getOrDefault(emptyList())
     }
     val town=withContext(Dispatchers.Default){WeatherTownIndex.nearest(catalog.orEmpty(),area)}
     result=sample.copy(town=town)
     failures=0;status=WeatherStatus.READY
    }else{failures=(failures+1).coerceAtMost(5);status=error}
   }else if(status==WeatherStatus.GPS||status==WeatherStatus.LOADING){status=if(result!=null)WeatherStatus.READY else WeatherStatus.RETRY}
   delay(5000L)
  }
 }
 return WeatherDisplay(result?.takeIf{enabled&&home&&resumed&&WeatherPolicy.fresh(SystemClock.elapsedRealtime(),it.received)},status)
}

@Composable internal fun WeatherHeader(value:WeatherDisplay,enabled:Boolean,gps:Boolean,modifier:Modifier,ink:Color,muted:Color,onClick:()->Unit){
 val sample=value.sample
 Column(modifier.heightIn(min=48.dp).clickable(onClick=onClick)){
  if(sample!=null){
   val condition=when(sample.category){0->R.string.weather_clear;1->R.string.weather_partly;2->R.string.weather_cloudy;3->R.string.weather_fog;4->R.string.weather_rain;5->R.string.weather_snow;else->R.string.weather_storm}
   val icon=when(sample.category){0->R.drawable.ic_weather_sun;1->R.drawable.ic_weather_partly;2->R.drawable.ic_weather_cloud;3->R.drawable.ic_weather_fog;4->R.drawable.ic_weather_rain;5->R.drawable.ic_weather_snow;else->R.drawable.ic_weather_storm}
   sample.town?.let{Text(stringResource(R.string.weather_near,it),style=MaterialTheme.typography.labelMedium,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis)}
   Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
    Icon(painterResource(icon),contentDescription=null,modifier=Modifier.size(25.dp),tint=MaterialTheme.colorScheme.primary)
    Text("${sample.temperature}°C · "+stringResource(condition),fontSize=15.sp,fontWeight=FontWeight.SemiBold,color=ink,maxLines=2)
   }
   Text(stringResource(R.string.weather_attribution,sample.clock),style=MaterialTheme.typography.labelSmall,color=muted)
   if(value.status==WeatherStatus.NETWORK||value.status==WeatherStatus.SERVICE||value.status==WeatherStatus.RETRY)Text(stringResource(R.string.weather_last_sample),style=MaterialTheme.typography.labelSmall,color=muted)
  }else{
   Text(stringResource(R.string.gt_weather),fontSize=14.sp,fontWeight=FontWeight.Medium,color=ink)
   val message=when{!enabled->R.string.weather_disabled;!gps->R.string.weather_needs_gps;value.status==WeatherStatus.GPS->R.string.weather_wait_gps;value.status==WeatherStatus.NETWORK->R.string.weather_network_error;value.status==WeatherStatus.SERVICE->R.string.weather_service_error;value.status==WeatherStatus.RETRY->R.string.weather_retry_wait;else->R.string.weather_loading}
   Text(stringResource(message),style=MaterialTheme.typography.labelSmall,color=muted)
  }
 }
}
