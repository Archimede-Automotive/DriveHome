package com.archimede.drivehome

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.*

@Composable private fun AudioAvailability.label():String=stringResource(when(this){
 AudioAvailability.CONNECTED->R.string.audio_tile_connected
 AudioAvailability.WAITING->R.string.audio_tile_waiting
 AudioAvailability.OPEN_ONLY->R.string.audio_source_open_only
 AudioAvailability.NOT_CONFIGURED->R.string.audio_not_configured
 AudioAvailability.MISSING->R.string.audio_app_missing
 AudioAvailability.UNVERIFIED->R.string.audio_tile_unverified
 AudioAvailability.NOT_INTEGRATED->R.string.audio_not_integrated
 AudioAvailability.VERIFY_HARDWARE->R.string.audio_verify_hardware
})

/** Media page: one controller, no local or video engine, no main-page scroll. */
@Composable internal fun AudioCenter(
 activeApp:LaunchApp?,session:DriveWaveSession?,otherAudible:List<String>,
 externalApps:List<LaunchApp>,activeId:String?,multimediaCount:Int,
 onUsb:()->Unit,onInternal:()->Unit,onVideo:()->Unit,onMultimedia:()->Unit,
 onExternal:()->Unit,onManage:()->Unit,onOpen:()->Unit,appIcon:@Composable (LaunchApp,Modifier)->Unit
){
 val state=session?.state?:RadioState()
 val ready=AudioCenterPolicy.ready(state)
 val audible=AudioCenterPolicy.activity(state)
 val scheme=MaterialTheme.colorScheme
 var details by remember(session,ready,state.title){mutableStateOf(MediaPresentation())}
 LaunchedEffect(session,ready,state.title){
  if(ready&&session!=null)while(true){
   details=session.presentation()
   kotlinx.coroutines.delay(750L)
  }else details=MediaPresentation()
 }
 BoxWithConstraints(Modifier.fillMaxSize().testTag("audio_center")){
  // At short viewport heights keep the essential controls and all six tiles visible.
  // Nominal portrait: 2 columns x 3 rows, fixed heading, compact adaptive player.
  val compact=maxHeight<560.dp||maxWidth<340.dp||LocalDensity.current.fontScale>1.2f
  val gap=if(compact)4.dp else 7.dp
  Column(Modifier.fillMaxSize().padding(bottom=4.dp),verticalArrangement=Arrangement.spacedBy(gap)){
   AudioHeading(R.string.gt_media_label)
   FiestaPanel(corner=14.dp,emphasized=true){
    AudioBand(if(otherAudible.isNotEmpty()&&!audible)R.string.audio_selected else R.string.audio_current)
    Column(Modifier.fillMaxWidth().padding(if(compact)5.dp else 8.dp),verticalArrangement=Arrangement.spacedBy(gap)){
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
      val cover=if(compact)54.dp else 76.dp
      Box(Modifier.size(cover).clip(RoundedCornerShape(10.dp)).background(scheme.surface).border(1.dp,scheme.outline,RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){
       if(ready&&state.artwork!=null)Image(state.artwork.asImageBitmap(),null,Modifier.fillMaxSize().padding(3.dp))
       else if(activeApp!=null)appIcon(activeApp,Modifier.size(cover-8.dp))
       else Icon(painterResource(R.drawable.ic_quick_music),null,Modifier.size(32.dp),tint=scheme.onSurfaceVariant)
      }
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)){
       Text(activeApp?.label?:stringResource(R.string.audio_no_source),fontSize=12.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
       if(ready)Text(state.title?:stringResource(if(activeApp?.pkg==AudioPeer.WAVE.pkg)R.string.no_station else R.string.gt_no_track),fontSize=if(compact)16.sp else 21.sp,fontWeight=FontWeight.Black,maxLines=1,overflow=TextOverflow.Ellipsis)
       if(ready) {
        val secondary=listOfNotNull(details.artist?:state.subtitle,details.album).distinct().joinToString(" · ")
        if(secondary.isNotBlank())Text(secondary,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
       }
       val status=when{
        activeApp==null->R.string.audio_no_source
        audible->R.string.audio_status_playing
        ready&&state.playing->R.string.audio_status_waiting
        ready&&state.title!=null->R.string.audio_status_paused
        ready->R.string.audio_status_idle
        activeApp.pkg==AudioPeer.WAVE.pkg->R.string.gt_audio_connect
        else->R.string.gt_audio_external
       }
       Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
        if(audible)AudioActivity()
        Text(stringResource(status),fontSize=11.sp,color=scheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
       }
      }
     }
     if(otherAudible.isNotEmpty())Text(stringResource(if(audible)R.string.audio_other_playing else R.string.audio_other_active,otherAudible.joinToString(", ")),color=scheme.onSurfaceVariant,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
     val progress=MediaPagePolicy.progress(details.positionMs,details.durationMs)
     if(ready&&progress!=null){
      Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
       Text(mediaTime(details.positionMs),fontSize=10.sp)
       Box(Modifier.weight(1f).height(5.dp).background(scheme.outline.copy(alpha=.45f),RoundedCornerShape(4.dp))){
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(scheme.primary,RoundedCornerShape(4.dp)))
       }
       Text(mediaTime(details.durationMs),fontSize=10.sp)
      }
     }else Text(stringResource(R.string.media_duration_unknown),fontSize=10.sp,color=scheme.onSurfaceVariant,maxLines=1)
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically){
      AudioControl(R.drawable.ic_audio_prev,R.string.previous,AudioCenterPolicy.previous(state),false,Modifier.weight(1f)){session?.previous()}
      AudioControl(if(state.playing)R.drawable.ic_audio_pause else R.drawable.ic_audio_play,if(state.playing)R.string.pause else R.string.play,AudioCenterPolicy.playPause(state),true,Modifier.weight(1f)){session?.toggle()}
      AudioControl(R.drawable.ic_audio_next,R.string.next,AudioCenterPolicy.next(state),false,Modifier.weight(1f)){session?.next()}
      AudioControl(R.drawable.ic_audio_stop,R.string.stop,AudioCenterPolicy.stop(state),false,Modifier.weight(1f)){session?.stop()}
      AudioControl(R.drawable.ic_audio_open,R.string.open_external_app,activeApp!=null,false,Modifier.weight(1f),onOpen)
     }
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
      val repeatLabel=when(details.repeatMode){
       androidx.media3.common.Player.REPEAT_MODE_ALL->R.string.media_repeat_all
       androidx.media3.common.Player.REPEAT_MODE_ONE->R.string.media_repeat_one
       androidx.media3.common.Player.REPEAT_MODE_OFF->R.string.media_repeat_off
       else->R.string.media_repeat_unavailable
      }
      val shuffleLabel=when(details.shuffleEnabled){true->R.string.media_shuffle_on;false->R.string.media_shuffle_off;null->R.string.media_shuffle_unavailable}
      MediaModeButton(repeatLabel,ready&&details.repeatMode!=null,Modifier.weight(1f)){session?.cycleRepeat();details=session?.presentation()?:MediaPresentation()}
      MediaModeButton(shuffleLabel,ready&&details.shuffleEnabled!=null,Modifier.weight(1f)){session?.toggleShuffle();details=session?.presentation()?:MediaPresentation()}
     }
    }
   }
   val externalStatus=if(externalApps.isEmpty())stringResource(R.string.audio_not_configured) else stringResource(R.string.audio_count,externalApps.size)
   val tiles=MediaPagePolicy.tiles.map{tile->when(tile){
    MediaTile.MUSIC_APPS->MediaTileData(tile,R.drawable.ic_quick_music,R.string.audio_external_apps,externalStatus,externalApps.any{it.pkg==activeId},onExternal)
    MediaTile.INTERNAL->MediaTileData(tile,R.drawable.ic_audio_storage,R.string.audio_internal,stringResource(R.string.audio_not_integrated),false,onInternal)
    MediaTile.USB->MediaTileData(tile,R.drawable.ic_audio_usb,R.string.audio_usb,stringResource(R.string.audio_not_integrated),false,onUsb)
    MediaTile.VIDEO->MediaTileData(tile,R.drawable.ic_audio_play,R.string.media_video,stringResource(R.string.media_video_locked),false,onVideo)
    MediaTile.MULTIMEDIA_APPS->MediaTileData(tile,R.drawable.ic_sport_apps,R.string.media_multimedia_apps,stringResource(R.string.media_apps_count,multimediaCount),false,onMultimedia)
    MediaTile.MANAGE->MediaTileData(tile,R.drawable.ic_audio_manage,R.string.audio_manage_title,stringResource(R.string.media_manage_hint),false,onManage)
   }}
   Column(Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(gap)){
    for(group in tiles.chunked(2)){
     Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(gap)){
      group.forEach{MediaSourceTile(it,Modifier.weight(1f).fillMaxHeight(),compact)}
     }
    }
   }
  }
 }
}
private fun mediaTime(ms:Long?):String{
 if(ms==null||ms<0L)return "—"
 val seconds=ms/1000L
 return if(seconds>=3600L)String.format(java.util.Locale.ROOT,"%d:%02d:%02d",seconds/3600L,(seconds/60L)%60L,seconds%60L)
 else String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60L,seconds%60L)
}
private data class MediaTileData(val tile:MediaTile,val icon:Int,val title:Int,val status:String,val selected:Boolean,val action:()->Unit)
@Composable private fun MediaSourceTile(data:MediaTileData,modifier:Modifier,compact:Boolean){
 val scheme=MaterialTheme.colorScheme
 Row(modifier.testTag("media_"+data.tile.name.lowercase(java.util.Locale.ROOT)).audioMetal(data.selected).clickable(role=Role.Button,onClick=data.action).semantics{selected=data.selected}.padding(horizontal=5.dp,vertical=2.dp),
  verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
  Icon(painterResource(data.icon),null,Modifier.size(if(compact)23.dp else 30.dp),tint=if(data.selected)scheme.primary else scheme.onSurface)
  Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)){
   Text(stringResource(data.title),fontWeight=FontWeight.Black,fontStyle=FontStyle.Italic,fontSize=if(compact)12.sp else 14.sp,lineHeight=if(compact)13.sp else 16.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
   Text(data.status,fontSize=if(compact)10.sp else 12.sp,lineHeight=if(compact)11.sp else 14.sp,color=scheme.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis)
  }
 }
}
@Composable private fun MediaModeButton(label:Int,enabled:Boolean,modifier:Modifier,onClick:()->Unit){
 val scheme=MaterialTheme.colorScheme
 Box(modifier.heightIn(min=48.dp).audioMetal(false).clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=3.dp),contentAlignment=Alignment.Center){
  Text(stringResource(label),fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis,color=scheme.onSurface.copy(alpha=if(enabled)1f else .45f))
 }
}
@Composable private fun AudioHeading(label:Int){
 val scheme=MaterialTheme.colorScheme
 Box(Modifier.fillMaxWidth().heightIn(min=45.dp).clip(RoundedCornerShape(bottomEnd=12.dp))){
  Canvas(Modifier.matchParentSize()){
   val y=size.height-1.dp.toPx()
   drawLine(scheme.primary.copy(alpha=.24f),Offset(0f,y),Offset(size.width,y),5.dp.toPx())
   drawLine(scheme.primary,Offset(0f,y),Offset(size.width,y),1.dp.toPx())
  }
  Row(Modifier.fillMaxWidth().padding(vertical=7.dp,horizontal=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
   GtSlashMark(Modifier.size(42.dp,22.dp))
   Text(stringResource(label),fontSize=29.sp,fontWeight=FontWeight.Black,fontStyle=FontStyle.Italic)
  }
 }
}
@Composable private fun AudioBand(label:Int){
 val scheme=MaterialTheme.colorScheme
 val dark=scheme.background.red<.5f
 Box(Modifier.fillMaxWidth().background(if(dark)Brush.horizontalGradient(listOf(Color(0xFF71000F),Color(0xFF230005),Color(0xFF101114))) else Brush.horizontalGradient(listOf(scheme.secondaryContainer,scheme.surface)))){
  if(dark)Canvas(Modifier.matchParentSize()){
   val r=6.dp.toPx()
   val dx=r*1.5f
   val dy=r*sqrt(3f)
   var x=size.width*.50f;var col=0
   while(x<size.width+r){
    var y=if(col%2==0)0f else dy/2
    while(y<size.height+r){
     val p=Path()
     for(i in 0..5){val a=i*PI/3;val px=x+r*cos(a).toFloat();val py=y+r*sin(a).toFloat();if(i==0)p.moveTo(px,py)else p.lineTo(px,py)}
     p.close()
     drawPath(p,scheme.primary.copy(alpha=.18f),style=Stroke(.7.dp.toPx()))
     y+=dy
    };x+=dx;col++
   }
  }
  Text(stringResource(label).uppercase(java.util.Locale.getDefault()),modifier=Modifier.padding(horizontal=12.dp,vertical=8.dp),fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black,fontSize=16.sp,color=scheme.onSurface)
 }
}
@Composable private fun Modifier.audioMetal(selected:Boolean):Modifier{
 val scheme=MaterialTheme.colorScheme
 val dark=scheme.background.red<.5f
 val shape=RoundedCornerShape(10.dp)
 val face=if(dark)Brush.verticalGradient(if(selected)listOf(Color(0xFF930016),Color(0xFF280009),Color(0xFF090003))else listOf(Color(0xFF424449),Color(0xFF191B1E),Color(0xFF08090B))) else Brush.verticalGradient(if(selected)listOf(scheme.secondaryContainer,scheme.surface)else listOf(Color.White,Color(0xFFDDE1E6)))
 val edge=if(selected)Brush.verticalGradient(listOf(scheme.primary,scheme.primary.copy(alpha=.75f),scheme.primary))else Brush.verticalGradient(if(dark)listOf(Color(0xFFE4E6EB),Color(0xFF6D7079),Color(0xFF313239),Color(0xFFB7B9BE))else listOf(scheme.outline,scheme.outline.copy(alpha=.55f)))
 return clip(shape).background(face).border(if(selected)1.8.dp else 1.dp,edge,shape)
}
@Composable private fun AudioControl(icon:Int,label:Int,enabled:Boolean,primary:Boolean,modifier:Modifier,onClick:()->Unit){
 val scheme=MaterialTheme.colorScheme
 val desc=stringResource(label)
 Box(modifier.heightIn(min=52.dp).audioMetal(primary&&enabled).clickable(enabled=enabled,role=Role.Button,onClick=onClick).semantics{contentDescription=desc},contentAlignment=Alignment.Center){
  Icon(painterResource(icon),null,Modifier.size(26.dp),tint=scheme.onSurface.copy(alpha=if(enabled)1f else .30f))
 }
}
@Composable private fun AudioOpenButton(enabled:Boolean,onClick:()->Unit,modifier:Modifier){
 Box(modifier.heightIn(min=52.dp).audioMetal(false).clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=7.dp,vertical=6.dp),contentAlignment=Alignment.Center){
  Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
   Icon(painterResource(R.drawable.ic_audio_open),null,Modifier.size(20.dp),tint=MaterialTheme.colorScheme.onSurface.copy(alpha=if(enabled)1f else .30f))
   Text(stringResource(R.string.open_external_app),fontSize=14.sp,fontWeight=FontWeight.Bold,maxLines=2,color=MaterialTheme.colorScheme.onSurface.copy(alpha=if(enabled)1f else .30f))
  }
 }
}
/** Fixed-shape activity lamp, not waveform, spectrum, volume or sampled audio. */
@Composable private fun AudioActivity(){
 val scheme=MaterialTheme.colorScheme
 val anim=rememberInfiniteTransition(label="realPlaybackActivity")
 val alpha by anim.animateFloat(initialValue=.4f,targetValue=1f,animationSpec=infiniteRepeatable(tween(720),RepeatMode.Reverse),label="lamp")
 val desc=stringResource(R.string.audio_activity)
 Canvas(Modifier.size(24.dp,14.dp).semantics{contentDescription=desc}){
  for(i in 0..3){val x=size.width*(i+.5f)/4;drawLine(scheme.primary.copy(alpha=alpha),Offset(x,size.height*.12f),Offset(x,size.height*.88f),3.dp.toPx(),cap=StrokeCap.Round)}
 }
}
