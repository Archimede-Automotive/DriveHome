package com.archimede.drivehome
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset

@Composable internal fun RoadLimitSign(limit:Int,modifier:Modifier=Modifier){
 val label=stringResource(R.string.road_limit_value,limit)
 Box(modifier.size(62.dp).background(Color.White,CircleShape).border(6.dp,Color(0xFFD82335),CircleShape).semantics{contentDescription=label},contentAlignment=Alignment.Center){
  Text(limit.toString(),fontSize=if(limit>=100)23.sp else 28.sp,fontWeight=FontWeight.Bold,color=Color(0xFF151515),maxLines=1)
 }
}
@Composable internal fun RoadLimitSettings(store:RoadLimitStore,enabled:Boolean,onEnabled:(Boolean)->Unit,onChanged:()->Unit,diagnostics:Boolean=false,onDiagnostics:(Boolean)->Unit={}){
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 var data by remember{mutableStateOf<List<RoadLimitDataset>>(emptyList())}
 var removal by remember{mutableStateOf<RoadLimitDataset?>(null)}
 var busy by remember{mutableStateOf(false)}
 var failed by remember{mutableStateOf(false)}
 LaunchedEffect(store){try{data=store.info()}catch(e:CancellationException){throw e}catch(_:Exception){failed=true}}
 val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null&&!busy){
   busy=true;failed=false
   scope.launch{
    try{store.install(uri);onChanged();data=store.info()}
    catch(e:CancellationException){throw e}
    catch(_:Exception){failed=true}
    finally{busy=false}
   }
  }
 }
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.road_limit_enable),Modifier.weight(1f));Switch(enabled,onEnabled)}
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.road_limit_diagnostics),Modifier.weight(1f));Switch(diagnostics,onDiagnostics)}
  Text(stringResource(R.string.road_limit_explanation),style=MaterialTheme.typography.bodySmall)
  OutlinedButton(onClick={
   try{
    context.launchExternalActivity(Intent(Intent.ACTION_MAIN).setClassName("com.archimede.driveroad","com.archimede.driveroad.manager.ManagerActivity").addCategory(Intent.CATEGORY_LAUNCHER))
   }catch(_:Exception){Toast.makeText(context,"DriveRoad non disponibile",Toast.LENGTH_SHORT).show()}
  },enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Apri DriveRoad")}
  Text("Archivio personale · usa solo da fermo. Nessuna modifica automatica ai limiti.",style=MaterialTheme.typography.bodySmall)
  Text(stringResource(R.string.road_limit_inventory,data.size,data.sumOf{it.bytes}/1_000_000),style=MaterialTheme.typography.titleSmall)
  for(region in RoadLimitStore.REGIONS){
   val entry=data.firstOrNull{it.region==region}
   if(region=="italy"&&entry==null)continue
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){
     Text(roadRegionLabel(region),style=MaterialTheme.typography.bodyMedium)
     Text(if(entry==null)stringResource(R.string.road_limit_region_missing) else stringResource(R.string.road_limit_region_details,Instant.ofEpochMilli(entry.timestamp).atZone(ZoneOffset.UTC).toLocalDate().toString(),entry.bytes/1_000_000),style=MaterialTheme.typography.bodySmall)
     if(entry!=null&&!RoadLimitPolicy.freshData(entry.timestamp,System.currentTimeMillis()))Text(stringResource(R.string.road_limit_expired),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
    }
    if(entry!=null)TextButton(onClick={removal=entry},enabled=!busy){Text(stringResource(R.string.road_limit_remove))}
   }
  }
  if(busy){LinearProgressIndicator(Modifier.fillMaxWidth());Text(stringResource(R.string.road_limit_importing))}
  if(failed)Text(stringResource(R.string.road_limit_import_failed),color=MaterialTheme.colorScheme.error)
  OutlinedButton(onClick={pick.launch(arrayOf("*/*"))},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.road_limit_import))}
  TextButton(onClick={try{context.launchExternalActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Archimede-Automotive/DriveHome/releases")))}catch(_:Exception){Toast.makeText(context,R.string.not_installed,Toast.LENGTH_SHORT).show()}},enabled=!busy){Text(stringResource(R.string.road_limit_download))}
  TextButton(onClick={try{context.launchExternalActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Archimede-Automotive/DriveHome/blob/main/docs/fonti-cartografiche-offline.md")))}catch(_:Exception){Toast.makeText(context,R.string.not_installed,Toast.LENGTH_SHORT).show()}},enabled=!busy){Text(stringResource(R.string.road_limit_guide))}
  TextButton(onClick={try{context.launchExternalActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/copyright")))}catch(_:Exception){Toast.makeText(context,R.string.not_installed,Toast.LENGTH_SHORT).show()}}){Text("© OpenStreetMap contributors · ODbL")}
 }
 removal?.let{entry->
  AlertDialog(onDismissRequest={removal=null},title={Text(stringResource(R.string.road_limit_remove))},
   text={Text(stringResource(R.string.road_limit_remove_confirm,roadRegionLabel(entry.region)))},
   confirmButton={TextButton(onClick={
    removal=null;busy=true;failed=false
    scope.launch{
     try{store.remove(entry.region);onChanged();data=store.info()}
     catch(e:CancellationException){throw e}
     catch(_:Exception){failed=true}
     finally{busy=false}
    }
   }){Text(stringResource(R.string.road_limit_remove))}},
   dismissButton={TextButton(onClick={removal=null}){Text(stringResource(android.R.string.cancel))}})
 }
}

@Composable private fun roadRegionLabel(region:String)=stringResource(when(region){
 "nord-ovest"->R.string.road_region_nord_ovest
 "nord-est"->R.string.road_region_nord_est
 "centro"->R.string.road_region_centro
 "sud"->R.string.road_region_sud
 "isole"->R.string.road_region_isole
 else->R.string.road_region_italy
})

internal fun LimitStatus.label()=when(this){
 LimitStatus.WAIT_GPS->R.string.limit_diag_gps
 LimitStatus.DIRECTION->R.string.limit_diag_direction
 LimitStatus.STATIONARY->R.string.limit_diag_stationary
 LimitStatus.NO_ARCHIVE->R.string.limit_diag_archive
 LimitStatus.EXPIRED->R.string.road_limit_expired
 LimitStatus.NO_ROAD->R.string.limit_diag_no_road
 LimitStatus.UNKNOWN->R.string.limit_diag_unknown
 LimitStatus.AMBIGUOUS->R.string.limit_diag_ambiguous
 LimitStatus.ERROR->R.string.limit_diag_error
 LimitStatus.SLOW->R.string.limit_diag_slow
 LimitStatus.CONFIRMING->R.string.limit_diag_confirming
 LimitStatus.CONFIRMED->R.string.limit_diag_confirmed
}
