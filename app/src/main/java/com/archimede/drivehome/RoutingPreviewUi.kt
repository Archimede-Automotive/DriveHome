package com.archimede.drivehome

import android.location.Location
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class RoutingPreviewState {
 var destination by mutableStateOf<RoutePoint?>(null)
 var destinationName by mutableStateOf("")
 var route by mutableStateOf<RoutePreview?>(null)
 var busy by mutableStateOf(false)
 var failure by mutableStateOf<RouteFailure?>(null)
 fun clear(){destination=null;destinationName="";route=null;failure=null}
}

@Composable internal fun RoutingPreviewControls(store:OfflineRoutingStore,state:RoutingPreviewState,fix:Location?,center:RoutePoint?,gpsEnabled:Boolean){
 var dialog by remember{mutableStateOf(false)}
 var query by remember{mutableStateOf("")}
 var matches by remember{mutableStateOf<List<LocalPlace>>(emptyList())}
 var searching by remember{mutableStateOf(false)}
 var searchFailed by remember{mutableStateOf(false)}
 var saved by remember{mutableStateOf<List<SavedDestination>>(emptyList())}
 var saveMode by remember{mutableStateOf<String?>(null)}
 var favoriteName by remember{mutableStateOf("")}
 var saving by remember{mutableStateOf(false)}
 var saveError by remember{mutableStateOf(false)}
 var savedLoaded by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 val mapPoint=stringResource(R.string.route_map_point)
 val homeLabel=stringResource(R.string.route_saved_home)
 val workLabel=stringResource(R.string.route_saved_work)
 val addLabel=stringResource(R.string.route_saved_add)
 LaunchedEffect(query,dialog){
  matches=emptyList();searchFailed=false
  if(dialog&&query.trim().length>=2){
   searching=true
   try{
    delay(300)
    val requested=query
    val found=withContext(Dispatchers.IO){store.search(requested)}
    if(requested==query) matches=found
   }catch(e:CancellationException){throw e}
   catch(_:Exception){searchFailed=true}
   finally{searching=false}
  }else searching=false
 }
 LaunchedEffect(dialog){
  if(dialog){
   savedLoaded=false;saveError=false
   try{saved=withContext(Dispatchers.IO){store.savedPlaces.load()};savedLoaded=true}
   catch(e:CancellationException){throw e}
   catch(_:Exception){saveError=true}
  }
 }
 fun choose(point:RoutePoint,name:String){
  val mode=saveMode
  if(mode==null){
   state.destination=point;state.destinationName=name;state.route=null;state.failure=null;dialog=false
  }else if(!saving&&savedLoaded){
   saving=true;saveError=false
   val label=if(mode!="home"&&mode!="work") favoriteName.trim().ifBlank{name.ifBlank{mapPoint}} else name.ifBlank{mapPoint}
   scope.launch{
    try{
     saved=withContext(Dispatchers.IO){store.savedPlaces.put(if(mode=="new") null else mode,label,point)}
     saveMode=null;query="";favoriteName=""
    }catch(e:CancellationException){throw e}
    catch(_:Exception){saveError=true}
    finally{saving=false}
   }
  }
 }
 fun delete(id:String){
  if(!saving&&savedLoaded){
   saving=true;saveError=false
   scope.launch{
    try{saved=withContext(Dispatchers.IO){store.savedPlaces.remove(id)}}
    catch(e:CancellationException){throw e}
    catch(_:Exception){saveError=true}
    finally{saving=false}
   }
  }
 }
 fun editSlot(id:String){saveMode=id;query="";favoriteName=if(id=="home"||id=="work"||id=="new")"" else saved.firstOrNull{it.id==id}?.label.orEmpty()}
 val from=fix?.takeIf{gpsEnabled&&it.hasAccuracy()&&it.accuracy<=100f&&(SystemClock.elapsedRealtimeNanos()-it.elapsedRealtimeNanos)/1_000_000L in 0..10_000L}?.let{RoutePoint(it.latitude,it.longitude)}
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(3.dp)){
  if(state.destination!=null){
   Text(state.destinationName.ifBlank{mapPoint},style=MaterialTheme.typography.titleSmall)
   state.route?.let{r->
    Text(stringResource(R.string.route_distance,r.metres/1000.0),style=MaterialTheme.typography.bodyMedium)
    if(r.seconds>0){
     val minutes=(r.seconds+59)/60
     Text(if(minutes>=60)stringResource(R.string.route_duration_hours,minutes/60,minutes%60)else stringResource(R.string.route_duration,minutes),style=MaterialTheme.typography.labelSmall)
    }
   }
  }
  state.failure?.let{failure->Text(stringResource(routeFailureText(failure)),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
  if(state.busy){LinearProgressIndicator(Modifier.fillMaxWidth());Text(stringResource(R.string.route_calculating),style=MaterialTheme.typography.labelSmall)}
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
   OutlinedButton(onClick={query="";saveMode=null;dialog=true},enabled=!state.busy,modifier=Modifier.weight(1f)){Text(stringResource(R.string.route_destination))}
   if(state.destination!=null){
    Button(onClick={
     val start=from;val end=state.destination
     if(start!=null&&end!=null&&!state.busy){
      state.busy=true;state.failure=null;state.route=null
      scope.launch{
       try {
        val result=withContext(Dispatchers.Default){store.route(start,end)}
        state.route=result.preview;state.failure=result.failure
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
 if(dialog)AlertDialog(onDismissRequest={if(!saving)dialog=false},title={Text(stringResource(R.string.route_smart_title))},text={
  Column(Modifier.heightIn(max=480.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
   if(saveMode!=null){
    val title=when(saveMode){"home"->homeLabel;"work"->workLabel;"new"->addLabel;else->saved.firstOrNull{it.id==saveMode}?.label?:addLabel}
    Text(stringResource(R.string.route_saved_select,title),style=MaterialTheme.typography.titleSmall)
    if(saveMode!="home"&&saveMode!="work")OutlinedTextField(value=favoriteName,onValueChange={favoriteName=it.take(80)},label={Text(stringResource(R.string.route_saved_name))},singleLine=true,modifier=Modifier.fillMaxWidth())
   }
   OutlinedTextField(value=query,onValueChange={query=it.take(120)},singleLine=true,label={Text(stringResource(R.string.route_city))},modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),enabled=!saving)
   Text(stringResource(R.string.route_search_hint),style=MaterialTheme.typography.bodySmall)
   if(saving||searching)LinearProgressIndicator(Modifier.fillMaxWidth())
   if(saveError)Text(stringResource(R.string.route_saved_error),color=MaterialTheme.colorScheme.error)
   if(query.isBlank()&&saveMode==null){
    Text(stringResource(R.string.route_saved_title),style=MaterialTheme.typography.titleSmall)
    for((id,title) in listOf("home" to homeLabel,"work" to workLabel)){
     val existing=saved.firstOrNull{it.id==id}
     SavedPlaceRow(title,existing?.label,enabled=savedLoaded&&!saving,onChoose={if(existing==null)editSlot(id)else choose(existing.point,title+" · "+existing.label)},onEdit=existing?.let { { editSlot(id) } },onDelete=existing?.let { { delete(id) } })
    }
    for(place in saved.filter{it.id!="home"&&it.id!="work"}){
     SavedPlaceRow(place.label,null,savedLoaded&&!saving,{choose(place.point,place.label)},{editSlot(place.id)},{delete(place.id)})
    }
    OutlinedButton(onClick={editSlot("new")},enabled=savedLoaded&&!saving,modifier=Modifier.fillMaxWidth()){Text(addLabel)}
   }
   OutlinedButton(onClick={center?.let{choose(it,mapPoint)}},enabled=center?.valid()==true&&!saving,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.route_use_center))}
   if(query.trim().length>=2&&!searching&&matches.isEmpty()){
    Text(stringResource(if(searchFailed)R.string.route_search_error else R.string.route_no_places))
   }
   matches.forEach{place->
    val type=when(place.kind){"PPLC"->stringResource(R.string.route_place_capital);"ADM3"->stringResource(R.string.route_place_municipality);else->stringResource(R.string.route_place_locality)}
    OutlinedButton(onClick={choose(place.point,place.name+" · "+place.context)},enabled=!saving,modifier=Modifier.fillMaxWidth().heightIn(min=56.dp)){
     Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(2.dp)){
      Text(place.name,style=MaterialTheme.typography.titleMedium)
      Text(place.context+" · "+type,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
     }
    }
   }
   Text(stringResource(R.string.route_select_stopped),style=MaterialTheme.typography.labelSmall)
  }
 },confirmButton={TextButton(onClick={if(saveMode!=null){saveMode=null;query=""}else dialog=false},enabled=!saving){Text(stringResource(android.R.string.cancel))}})
}

@Composable private fun SavedPlaceRow(title:String,subtitle:String?,enabled:Boolean,onChoose:()->Unit,onEdit:(()->Unit)?,onDelete:(()->Unit)?){
 Column(Modifier.fillMaxWidth()){
  OutlinedButton(onClick=onChoose,enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){
   Column(Modifier.fillMaxWidth()){
    Text(title,style=MaterialTheme.typography.titleMedium)
    if(subtitle!=null)Text(subtitle,style=MaterialTheme.typography.bodySmall)
   }
  }
  if(onEdit!=null||onDelete!=null)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End){
   if(onEdit!=null)TextButton(onClick=onEdit,enabled=enabled){Text(stringResource(R.string.edit))}
   if(onDelete!=null)TextButton(onClick=onDelete,enabled=enabled){Text(stringResource(R.string.route_saved_delete))}
  }
 }
}

private fun routeFailureText(failure:RouteFailure):Int=when(failure){
 RouteFailure.INVALID_POINTS->R.string.route_err_points
 RouteFailure.MISSING_SEGMENT->R.string.route_err_missing
 RouteFailure.INCOMPATIBLE_SEGMENT->R.string.route_err_version
 RouteFailure.CORRUPT_SEGMENT->R.string.route_err_corrupt
 RouteFailure.NO_ROAD->R.string.route_err_road
 RouteFailure.NO_ROUTE->R.string.route_err_no_route
 RouteFailure.TIMEOUT->R.string.route_err_timeout
 RouteFailure.MEMORY->R.string.route_err_memory
 RouteFailure.ENGINE->R.string.route_err_engine
}
