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

/** New page only. No player service, file permission or second controller. */
@Composable internal fun AudioCenter(
 activeApp:LaunchApp?,session:DriveWaveSession?,otherAudible:List<String>,
 waveApp:LaunchApp?,waveInstalled:Boolean,waveState:RadioState,
 fmApp:LaunchApp?,fmConfigured:Boolean,
 linkInstalled:Boolean,externalApps:List<LaunchApp>,activeId:String?,
 onWave:()->Unit,onFm:()->Unit,onBluetooth:()->Unit,onUsb:()->Unit,onInternal:()->Unit,onDab:()->Unit,
 onExternal:()->Unit,onManage:()->Unit,onOpen:()->Unit,appIcon:@Composable (LaunchApp,Modifier)->Unit
){
 val state=session?.state?:RadioState()
 val ready=AudioCenterPolicy.ready(state)
 val audible=AudioCenterPolicy.activity(state)
 val scheme=MaterialTheme.colorScheme
 val sources=AudioHubRegistry.snapshot(waveInstalled,waveApp!=null,waveState,
  fmApp!=null,fmConfigured,linkInstalled,waveApp!=null&&activeId==waveApp.pkg,
  fmApp!=null&&activeId==fmApp.pkg)
 Column(Modifier.fillMaxSize().testTag("audio_center"),verticalArrangement=Arrangement.spacedBy(8.dp)){
  AudioHeading(R.string.gt_audio_label)
  Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=6.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   FiestaPanel(corner=14.dp,emphasized=true){
    AudioBand(if(otherAudible.isNotEmpty()&&!audible)R.string.audio_selected else R.string.audio_current)
    Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
      Box(Modifier.size(78.dp).clip(RoundedCornerShape(12.dp)).background(scheme.surface).border(1.dp,scheme.outline,RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){
       if(activeApp!=null&&activeApp.pkg==AudioPeer.WAVE.pkg)appIcon(activeApp,Modifier.size(68.dp))
       else if(ready&&state.artwork!=null)Image(state.artwork.asImageBitmap(),null,Modifier.size(72.dp))
       else if(activeApp!=null)appIcon(activeApp,Modifier.size(68.dp))
       else Icon(painterResource(R.drawable.ic_quick_music),null,Modifier.size(40.dp),tint=scheme.onSurfaceVariant)
      }
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
       Text(activeApp?.label?:stringResource(R.string.audio_no_source),fontSize=16.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
       if(ready)Text(state.title?:stringResource(if(activeApp?.pkg==AudioPeer.WAVE.pkg)R.string.no_station else R.string.gt_no_track),fontSize=22.sp,fontWeight=FontWeight.Black,maxLines=2,overflow=TextOverflow.Ellipsis)
       if(ready&&!state.subtitle.isNullOrBlank())Text(state.subtitle,style=MaterialTheme.typography.bodySmall,maxLines=2,overflow=TextOverflow.Ellipsis)
       val status=when{
        activeApp==null->R.string.audio_no_source
        audible->R.string.audio_status_playing
        ready&&state.playing->R.string.audio_status_waiting
        ready&&state.title!=null->R.string.audio_status_paused
        ready->R.string.audio_status_idle
        activeApp.pkg==AudioPeer.WAVE.pkg->R.string.gt_audio_connect
        else->R.string.gt_audio_external
       }
       Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
        if(audible)AudioActivity()
        Text(stringResource(status),color=scheme.onSurfaceVariant,style=MaterialTheme.typography.bodySmall)
       }
      }
     }
     if(otherAudible.isNotEmpty())Text(stringResource(if(audible)R.string.audio_other_playing else R.string.audio_other_active,otherAudible.joinToString(", ")),color=scheme.onSurfaceVariant,style=MaterialTheme.typography.bodySmall)
     BoxWithConstraints(Modifier.fillMaxWidth()){
      val inline=AudioCenterPolicy.inlineControls(maxWidth.value,LocalDensity.current.fontScale)
      val controls:@Composable RowScope.()->Unit={
       AudioControl(R.drawable.ic_audio_prev,R.string.previous,AudioCenterPolicy.previous(state),false,Modifier.weight(1f)){session?.previous()}
       AudioControl(if(state.playing)R.drawable.ic_audio_pause else R.drawable.ic_audio_play,if(state.playing)R.string.pause else R.string.play,AudioCenterPolicy.playPause(state),true,Modifier.weight(1f)){session?.toggle()}
       AudioControl(R.drawable.ic_audio_next,R.string.next,AudioCenterPolicy.next(state),false,Modifier.weight(1f)){session?.next()}
       AudioControl(R.drawable.ic_audio_stop,R.string.stop,AudioCenterPolicy.stop(state),false,Modifier.weight(1f)){session?.stop()}
      }
      if(inline)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically){
       controls()
       AudioOpenButton(activeApp!=null,onOpen,Modifier.weight(1.7f))
      }else Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
       Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),content=controls)
       AudioOpenButton(activeApp!=null,onOpen,Modifier.fillMaxWidth())
      }
     }
     Text(stringResource(R.string.audio_controls_note),style=MaterialTheme.typography.labelMedium,color=scheme.onSurfaceVariant)
    }
   }
   FiestaPanel(corner=14.dp,emphasized=true){
    AudioBand(R.string.gt_audio_sources)
    Column(Modifier.fillMaxWidth().padding(8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
     // Two columns in normal portrait; large fonts and narrow screens may stack.
     BoxWithConstraints(Modifier.fillMaxWidth()){
      val density=LocalDensity.current
      val columns=AudioCenterPolicy.sourceColumns(maxWidth.value,density.fontScale)
      val lines=AudioCenterPolicy.sourceTileLines(density.fontScale)
      // One common height for the entire grid, not a per-row intrinsic height.
      val tileHeight=maxOf(74.dp,with(density){(16.sp.toDp()+14.sp.toDp())*lines.toFloat()+20.dp})
      Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
       val tiles=sources.map{tile->
        val (icon,title)=when(tile.source){
         AudioHubSource.AM_FM->R.drawable.ic_audio_fm to R.string.audio_am_fm
         AudioHubSource.DAB_PLUS->R.drawable.ic_audio_fm to R.string.audio_dab
         AudioHubSource.INTERNET->R.drawable.ic_audio_internet to R.string.audio_internet
         AudioHubSource.INTERNAL->R.drawable.ic_audio_storage to R.string.audio_internal
         AudioHubSource.USB->R.drawable.ic_audio_usb to R.string.audio_usb
         AudioHubSource.BLUETOOTH->R.drawable.ic_audio_bluetooth to R.string.audio_bluetooth
        }
        val action=when(tile.route){
         AudioHubRoute.WAVE_SESSION->onWave
         AudioHubRoute.LEGACY_FM,AudioHubRoute.FM_SETUP->onFm
         AudioHubRoute.LINK_DIAGNOSTICS->onBluetooth
         AudioHubRoute.UNAVAILABLE->when(tile.source){
          AudioHubSource.DAB_PLUS->onDab
          AudioHubSource.INTERNAL->onInternal
          AudioHubSource.USB->onUsb
          AudioHubSource.BLUETOOTH->onBluetooth
          else->({ })
         }
        }
        val status=if(tile.route==AudioHubRoute.LEGACY_FM)stringResource(R.string.audio_fm_transitional) else tile.availability.label()
        AudioTileData(icon,title,status,tile.selected,
         tile.source!=AudioHubSource.INTERNET||tile.route==AudioHubRoute.WAVE_SESSION,action)
       }
       for(group in tiles.chunked(columns)){
        Row(Modifier.fillMaxWidth().height(tileHeight),horizontalArrangement=Arrangement.spacedBy(7.dp)){
         group.forEach{AudioSourceTile(it,Modifier.weight(1f).fillMaxHeight())}
        }
       }
      }
     }
     // External apps are secondary, outside the fixed six-source grid.
     val externalStatus=if(externalApps.isEmpty())AudioAvailability.NOT_CONFIGURED.label() else stringResource(R.string.audio_count,externalApps.size)
     AudioSourceTile(AudioTileData(R.drawable.ic_quick_music,R.string.audio_external_apps,externalStatus,
      externalApps.any{it.pkg==activeId},true,onExternal),Modifier.fillMaxWidth().testTag("audio_external_secondary"))
    }
   }
  }
  // Independent of the scroll viewport: always above the original dock.
  Box(Modifier.fillMaxWidth().padding(bottom=6.dp).testTag("audio_manage").audioMetal(false).clickable(role=Role.Button,onClick=onManage).heightIn(min=54.dp).padding(10.dp),contentAlignment=Alignment.Center){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
    Icon(painterResource(R.drawable.ic_audio_manage),null,Modifier.size(28.dp))
    Text(stringResource(R.string.audio_manage_title),fontWeight=FontWeight.Bold,fontStyle=FontStyle.Italic,fontSize=17.sp,modifier=Modifier.weight(1f),maxLines=2,overflow=TextOverflow.Ellipsis)
    Text("›",fontSize=25.sp)
   }
  }
 }
}
private data class AudioTileData(val icon:Int,val title:Int,val status:String,val selected:Boolean,val enabled:Boolean,val action:()->Unit)
@Composable private fun AudioSourceTile(data:AudioTileData,modifier:Modifier){
 val scheme=MaterialTheme.colorScheme
 val lines=AudioCenterPolicy.sourceTileLines(LocalDensity.current.fontScale)
 Row(modifier.audioMetal(data.selected).clickable(enabled=data.enabled,role=Role.Button,onClick=data.action).semantics{selected=data.selected}.heightIn(min=74.dp).padding(horizontal=7.dp,vertical=7.dp),
  verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
  Icon(painterResource(data.icon),null,Modifier.size(30.dp),tint=if(data.selected)scheme.primary else scheme.onSurface)
  Box(Modifier.width(1.dp).height(44.dp).background(scheme.outline.copy(alpha=.65f)))
  Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
   Text(stringResource(data.title),fontWeight=FontWeight.Black,fontStyle=FontStyle.Italic,fontSize=14.sp,lineHeight=16.sp,minLines=lines,maxLines=lines,overflow=TextOverflow.Ellipsis)
   Text(data.status,fontSize=12.sp,lineHeight=14.sp,color=scheme.onSurfaceVariant,minLines=lines,maxLines=lines,overflow=TextOverflow.Ellipsis)
  }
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
