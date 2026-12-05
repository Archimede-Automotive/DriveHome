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
@Composable internal fun RoadLimitSettings(store:RoadLimitStore,enabled:Boolean,onEnabled:(Boolean)->Unit,onChanged:()->Unit){
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 var data by remember{mutableStateOf<RoadLimitDataset?>(null)}
 var busy by remember{mutableStateOf(false)}
 var failed by remember{mutableStateOf(false)}
 LaunchedEffect(store){data=store.info()}
 val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null&&!busy){
   busy=true;failed=false
   scope.launch{
    try{data=store.install(uri);onChanged()}
    catch(e:CancellationException){throw e}
    catch(_:Exception){failed=true}
    finally{busy=false}
   }
  }
 }
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.road_limit_enable),Modifier.weight(1f));Switch(enabled,onEnabled)}
  Text(stringResource(R.string.road_limit_explanation),style=MaterialTheme.typography.bodySmall)
  Text(data?.let{stringResource(R.string.road_limit_dataset,it.region,Instant.ofEpochMilli(it.timestamp).atZone(ZoneOffset.UTC).toLocalDate().toString())}?:stringResource(R.string.road_limit_no_data),style=MaterialTheme.typography.bodyMedium)
  if(data?.let{!RoadLimitPolicy.freshData(it.timestamp,System.currentTimeMillis())}==true)Text(stringResource(R.string.road_limit_expired),color=MaterialTheme.colorScheme.error)
  if(busy){LinearProgressIndicator(Modifier.fillMaxWidth());Text(stringResource(R.string.road_limit_importing))}
  if(failed)Text(stringResource(R.string.road_limit_import_failed),color=MaterialTheme.colorScheme.error)
  OutlinedButton(onClick={pick.launch(arrayOf("*/*"))},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.road_limit_import))}
  TextButton(onClick={try{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/archimede-projects/DriveHome/releases")))}catch(_:Exception){Toast.makeText(context,R.string.not_installed,Toast.LENGTH_SHORT).show()}},enabled=!busy){Text(stringResource(R.string.road_limit_download))}
  TextButton(onClick={try{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/copyright")))}catch(_:Exception){Toast.makeText(context,R.string.not_installed,Toast.LENGTH_SHORT).show()}}){Text("© OpenStreetMap contributors · ODbL")}
 }
}
