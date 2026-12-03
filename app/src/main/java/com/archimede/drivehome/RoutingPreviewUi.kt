package com.archimede.drivehome

import android.location.Location
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class RoutingPreviewState {
 var destination by mutableStateOf<RoutePoint?>(null)
 var destinationName by mutableStateOf("")
 var route by mutableStateOf<RoutePreview?>(null)
 var busy by mutableStateOf(false)
 var failed by mutableStateOf(false)
 fun clear(){destination=null;destinationName="";route=null;failed=false}
}

@Composable internal fun RoutingPreviewControls(store:OfflineRoutingStore,state:RoutingPreviewState,fix:Location?,center:RoutePoint?,gpsEnabled:Boolean){
 var dialog by remember{mutableStateOf(false)}
 var query by remember{mutableStateOf("")}
 var matches by remember{mutableStateOf<List<LocalPlace>>(emptyList())}
 var searching by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 LaunchedEffect(query,dialog){
  matches=emptyList()
  if(dialog&&query.trim().length>=2){
   searching=true
   try{delay(300);matches=withContext(Dispatchers.IO){runCatching{store.search(query)}.getOrDefault(emptyList())}}
   finally{searching=false}
  }else searching=false
 }
 fun choose(point:RoutePoint,name:String){
  state.destination=point;state.destinationName=name;state.route=null;state.failed=false;dialog=false
 }
 val from=fix?.takeIf{gpsEnabled&&it.hasAccuracy()&&it.accuracy<=100f&&(SystemClock.elapsedRealtimeNanos()-it.elapsedRealtimeNanos)/1_000_000L in 0..10_000L}?.let{RoutePoint(it.latitude,it.longitude)}
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(3.dp)){
  if(state.destination!=null){
   Text(state.destinationName.ifBlank{stringResource(R.string.route_map_point)},style=MaterialTheme.typography.titleSmall)
   state.route?.let{r->
    Text(stringResource(R.string.route_distance,r.metres/1000.0),style=MaterialTheme.typography.bodyMedium)
    if(r.seconds>0)Text(stringResource(R.string.route_duration,(r.seconds+59)/60),style=MaterialTheme.typography.labelSmall)
   }
  }
  if(state.failed)Text(stringResource(R.string.route_error),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
  if(state.busy){LinearProgressIndicator(Modifier.fillMaxWidth());Text(stringResource(R.string.route_calculating),style=MaterialTheme.typography.labelSmall)}
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
   OutlinedButton(onClick={dialog=true},enabled=!state.busy,modifier=Modifier.weight(1f)){Text(stringResource(R.string.route_destination))}
   if(state.destination!=null){
    Button(onClick={
     val start=from;val end=state.destination
     if(start!=null&&end!=null&&!state.busy){
      state.busy=true;state.failed=false;state.route=null
      scope.launch{
       try {
        val result=withContext(Dispatchers.Default){runCatching{store.route(start,end)}.getOrNull()}
        state.route=result;state.failed=result==null
       }finally{state.busy=false}
      }
     }
    },enabled=!state.busy&&from!=null,modifier=Modifier.weight(1f)){Text(stringResource(R.string.route_calculate))}
    TextButton(onClick={state.clear()},enabled=!state.busy){Text(stringResource(R.string.route_clear))}
   }
  }
  if(state.destination!=null&&from==null)Text(stringResource(R.string.route_wait_gps),style=MaterialTheme.typography.labelSmall)
  Text(stringResource(R.string.route_preview_only),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 }
 if(dialog)AlertDialog(onDismissRequest={dialog=false},title={Text(stringResource(R.string.route_destination))},text={
  Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text(stringResource(R.string.route_search_hint))
   OutlinedTextField(value=query,onValueChange={query=it.take(120)},singleLine=true,label={Text(stringResource(R.string.route_city))})
   if(searching)LinearProgressIndicator(Modifier.fillMaxWidth())
   if(query.length>=2&&!searching&&matches.isEmpty())Text(stringResource(R.string.route_no_places))
   matches.forEach{place->TextButton(onClick={choose(place.point,place.name+" · "+place.country)},modifier=Modifier.fillMaxWidth()){Text(place.name+" · "+place.country)}}
   OutlinedButton(onClick={center?.let{choose(it,"")}},enabled=center?.valid()==true,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.route_use_center))}
   Text(stringResource(R.string.route_select_stopped),style=MaterialTheme.typography.labelSmall)
  }
 },confirmButton={TextButton(onClick={dialog=false}){Text(stringResource(android.R.string.cancel))}})
}
