package com.archimede.drivehome

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Composable fun OfflineNavigationPanel(modifier:Modifier,label:String,store:OfflineMapStore,info:MapInfo?,revision:Int,busy:Boolean,error:Boolean,pick:()->Unit,navigate:()->Unit) {
 Card(modifier,shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
  Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
   Row(verticalAlignment=Alignment.CenterVertically) {
    Text(stringResource(R.string.navigation),modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
    TextButton(onClick=navigate){Text(label,maxLines=1,overflow=TextOverflow.Ellipsis)}
   }
   if(info==null) {
    Column(Modifier.weight(1f).fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
     Text(stringResource(R.string.map_empty),style=MaterialTheme.typography.bodyMedium)
     if(busy) CircularProgressIndicator(Modifier.size(30.dp))
     else Button(onClick=pick){Text(stringResource(R.string.import_map))}
     if(error) Text(stringResource(R.string.map_invalid),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
    }
   } else {
    var position by remember(revision,info){mutableStateOf(info.initial)}
    val bg=MaterialTheme.colorScheme.surfaceVariant.toArgb()
    var image by remember(position,revision,bg) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(position,revision,bg) {
     image=withContext(Dispatchers.IO){store.render(position,bg)}
    }
    Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).pointerInput(position) {
     var x=0f;var y=0f
     detectDragGestures(onDragStart={x=0f;y=0f},onDragEnd={
      if(abs(x)>30f || abs(y)>30f)position=moveMap(position,if(abs(x)>30f)if(x>0)-1 else 1 else 0,if(abs(y)>30f)if(y>0)-1 else 1 else 0)
     }) { change,amount -> change.consume();x+=amount.x;y+=amount.y }
    },contentAlignment=Alignment.Center) {
     val bitmap=image
     if(bitmap!=null) Image(bitmap.asImageBitmap(),contentDescription=stringResource(R.string.offline_map),modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
     else Text(stringResource(R.string.map_no_tiles),style=MaterialTheme.typography.bodySmall)
     Row(Modifier.align(Alignment.TopEnd).padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
      FilledIconButton(onClick={position=zoomMap(position,position.zoom-1)},enabled=position.zoom>info.minZoom){Text("−")}
      FilledIconButton(onClick={position=zoomMap(position,position.zoom+1)},enabled=position.zoom<info.maxZoom){Text("+")}
     }
     TextButton(onClick={position=info.initial},modifier=Modifier.align(Alignment.BottomEnd)){Text(stringResource(R.string.map_reset))}
    }
    Text(info.attribution.ifBlank{stringResource(R.string.map_source)},maxLines=2,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
   }
   Text(stringResource(R.string.map_external),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }
}
