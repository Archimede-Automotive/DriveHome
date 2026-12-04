package com.archimede.drivehome

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import android.graphics.Bitmap

@Composable internal fun WidgetPicker(host:HomeWidgetHost,onDismiss:()->Unit,onPick:(AppWidgetProviderInfo)->Unit){
 var query by remember{mutableStateOf("")}
 val providers=host.providers.filter{host.label(it).contains(query,true)||it.provider.packageName.contains(query,true)}
 AlertDialog(onDismissRequest=onDismiss,title={Text(stringResource(R.string.widget_choose))},text={
  Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text(stringResource(R.string.widget_privacy),style=MaterialTheme.typography.bodySmall)
   OutlinedTextField(query,{query=it},singleLine=true,label={Text(stringResource(R.string.widget_search))},modifier=Modifier.fillMaxWidth())
   if(providers.isEmpty())Text(stringResource(R.string.widget_empty))
   else LazyColumn(Modifier.heightIn(max=300.dp)){
    items(providers,key={it.provider.flattenToString()}){info->
     Column(Modifier.fillMaxWidth().heightIn(min=56.dp).clickable{onPick(info)}.padding(8.dp),verticalArrangement=Arrangement.Center){
      Text(host.label(info),style=MaterialTheme.typography.bodyLarge,maxLines=2,overflow=TextOverflow.Ellipsis)
      Text(info.provider.packageName,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
     }
     HorizontalDivider()
    }
   }
  }
 },confirmButton={TextButton(onClick=onDismiss){Text(stringResource(android.R.string.cancel))}})
}

@Composable internal fun WidgetSettings(host:HomeWidgetHost,onAdd:()->Unit,onRemove:()->Unit,automatic:Boolean,onAutomatic:(Boolean)->Unit){
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text(stringResource(R.string.widget_description),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  val info=host.activeInfo
  Text(if(info!=null)host.label(info)else stringResource(if(host.activeId>0)R.string.widget_unavailable else R.string.widget_none))
  if(host.pendingId>0){
   Text(stringResource(R.string.widget_pending),style=MaterialTheme.typography.bodySmall)
   OutlinedButton(onClick={host.cancelPending()},modifier=Modifier.fillMaxWidth()){Text(stringResource(android.R.string.cancel))}
  }
  Button(onClick=onAdd,enabled=host.pendingId<=0,modifier=Modifier.fillMaxWidth()){
   Text(stringResource(if(host.activeId>0)R.string.widget_replace else R.string.widget_add))
  }
  if(host.activeId>0){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.cockpit_widget_auto),modifier=Modifier.weight(1f));Switch(checked=automatic,onCheckedChange=onAutomatic)}
   Text(if(automatic)stringResource(R.string.cockpit_widget_auto_note)else stringResource(R.string.widget_height,host.heightDp))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
    OutlinedButton(onClick={host.resize(host.heightDp-80)},enabled=!automatic&&host.heightDp>160,modifier=Modifier.weight(1f)){Text(stringResource(R.string.widget_smaller))}
    OutlinedButton(onClick={host.resize(host.heightDp+80)},enabled=!automatic&&host.heightDp<400,modifier=Modifier.weight(1f)){Text(stringResource(R.string.widget_larger))}
   }
   TextButton(onClick=onRemove,enabled=host.pendingId<=0){Text(stringResource(R.string.widget_remove))}
  }
  if(host.error!=0)Text(stringResource(host.error),color=MaterialTheme.colorScheme.error)
 }
}

@Composable internal fun HomeWidgetPanel(host:HomeWidgetHost,onSettings:()->Unit,height:Dp){
 val info=host.activeInfo
 val id=host.activeId
 Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(0.dp)){
  Row(Modifier.fillMaxWidth().padding(start=12.dp),verticalAlignment=Alignment.CenterVertically){
   if(info!=null){
     val pm=LocalContext.current.packageManager
     val provider=info.provider.packageName
     val appLabel=remember(provider){runCatching{pm.getApplicationLabel(pm.getApplicationInfo(provider,0)).toString()}.getOrDefault("")}
     val bitmap=remember(provider){runCatching{val d=pm.getApplicationIcon(provider);val b=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);d.setBounds(0,0,64,64);d.draw(android.graphics.Canvas(b));b.asImageBitmap()}.getOrNull()}
     if(bitmap!=null){Image(bitmap,contentDescription=null,modifier=Modifier.size(24.dp));Spacer(Modifier.width(6.dp))}
     Text(listOf(appLabel,host.label(info)).filter{it.isNotBlank()}.distinct().joinToString(" · "),modifier=Modifier.weight(1f),style=MaterialTheme.typography.labelLarge,maxLines=1,overflow=TextOverflow.Ellipsis)
    }else Text(stringResource(R.string.widget_title),modifier=Modifier.weight(1f),style=MaterialTheme.typography.labelLarge,maxLines=1,overflow=TextOverflow.Ellipsis)
   IconButton(onClick=onSettings,modifier=Modifier.size(48.dp)){Icon(painterResource(R.drawable.ic_map_settings),contentDescription=stringResource(R.string.settings))}
  }
  if(info==null)Box(Modifier.fillMaxWidth().heightIn(min=120.dp).padding(12.dp),contentAlignment=Alignment.Center){Text(stringResource(R.string.widget_unavailable),style=MaterialTheme.typography.bodyMedium)}
  else key(id,info.provider){AndroidView(factory={context->host.view(context,id,info)},modifier=Modifier.fillMaxWidth().height(height))}
 }
}
