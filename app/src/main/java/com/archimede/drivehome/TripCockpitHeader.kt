package com.archimede.drivehome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private fun duration(ms:Long):String {
 val seconds=ms/1000L
 return String.format(Locale.ROOT,"%02d:%02d:%02d",seconds/3600,(seconds/60)%60,seconds%60)
}
@OptIn(ExperimentalFoundationApi::class)
@Composable private fun TripBlock(reading:TripReading,selected:Int,onSelect:(Int)->Unit,onReset:(Int)->Unit,modifier:Modifier=Modifier){
 val scheme=MaterialTheme.colorScheme
 var confirm by remember{mutableStateOf<Int?>(null)}
 val totals=if(selected==0)reading.a else reading.b
 Column(modifier,verticalArrangement=Arrangement.spacedBy(2.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
   for(i in 0..1){
    val active=selected==i
    val shape=RoundedCornerShape(8.dp)
    Box(Modifier.weight(1f).heightIn(min=48.dp).background(if(active)scheme.secondaryContainer else scheme.surface,shape)
     .border(1.dp,if(active)scheme.primary else scheme.outline.copy(alpha=.45f),shape)
     .clickable(role=Role.Tab,onClick={onSelect(i)}),contentAlignment=Alignment.Center){
     Text(stringResource(if(i==0)R.string.trip_a else R.string.trip_b),fontSize=12.sp,fontWeight=FontWeight.SemiBold,color=if(active)scheme.primary else scheme.onSurface)
    }
   }
  }
  Column(Modifier.fillMaxWidth().heightIn(min=48.dp).combinedClickable(onClick={onSelect(1-selected)},onLongClickLabel=stringResource(R.string.trip_reset),onLongClick={confirm=selected}).padding(vertical=2.dp)){
   Text(stringResource(R.string.trip_distance,totals.metres/1000.0),fontSize=21.sp,fontWeight=FontWeight.Bold,maxLines=2)
   Text(duration(totals.measuredMs),style=MaterialTheme.typography.labelMedium,color=scheme.onSurfaceVariant)
   val average=totals.meanKmh
   Text(if(average==null)stringResource(R.string.trip_mean_unknown)else stringResource(R.string.trip_mean,average),style=MaterialTheme.typography.labelSmall,color=scheme.onSurfaceVariant)
  }
 }
 confirm?.let{which->
  AlertDialog(onDismissRequest={confirm=null},title={Text(stringResource(R.string.trip_reset))},
   text={Text(stringResource(R.string.trip_reset_confirm,stringResource(if(which==0)R.string.trip_a else R.string.trip_b)))},
   confirmButton={TextButton(onClick={onReset(which);confirm=null}){Text(stringResource(R.string.trip_reset))}},
   dismissButton={TextButton(onClick={confirm=null}){Text(stringResource(android.R.string.cancel))}})
 }
}
@Composable private fun CompassBlock(heading:TripHeading?,modifier:Modifier=Modifier){
 val scheme=MaterialTheme.colorScheme
 val sector=heading?.let{headingSector(it.degrees)}
 val labels=listOf(R.string.trip_n,R.string.trip_ne,R.string.trip_e,R.string.trip_se,R.string.trip_s,R.string.trip_sw,R.string.trip_w,R.string.trip_nw)
 Row(modifier,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
  Box(Modifier.size(58.dp),contentAlignment=Alignment.Center){
   Canvas(Modifier.matchParentSize()){
    val center=Offset(size.width/2,size.height/2)
    val radius=size.minDimension*.39f
    drawCircle(scheme.outline,radius,center,style=Stroke(1.dp.toPx()))
    for(i in 0 until 24){
     val radians=i*Math.PI/12
     fun point(r:Float)=Offset(center.x+(sin(radians)*r).toFloat(),center.y-(cos(radians)*r).toFloat())
     drawLine(scheme.onSurfaceVariant,point(radius),point(radius*(if(i%6==0).78f else .90f)),1.dp.toPx())
    }
    heading?.let{rotate(it.degrees.toFloat(),center){
     val tip=Path().apply{moveTo(center.x,center.y-radius*.75f);lineTo(center.x-radius*.18f,center.y+radius*.12f);lineTo(center.x,center.y);lineTo(center.x+radius*.18f,center.y+radius*.12f);close()}
     val tail=Path().apply{moveTo(center.x,center.y+radius*.69f);lineTo(center.x-radius*.18f,center.y-radius*.12f);lineTo(center.x,center.y);lineTo(center.x+radius*.18f,center.y-radius*.12f);close()}
     drawPath(tail,scheme.onSurfaceVariant);drawPath(tip,scheme.primary)
    }}
   }
   Text(stringResource(R.string.trip_n),Modifier.align(Alignment.TopCenter),fontSize=9.sp,color=scheme.onSurfaceVariant)
   Text(stringResource(R.string.trip_s),Modifier.align(Alignment.BottomCenter),fontSize=9.sp,color=scheme.onSurfaceVariant)
   Text(stringResource(R.string.trip_w),Modifier.align(Alignment.CenterStart),fontSize=9.sp,color=scheme.onSurfaceVariant)
   Text(stringResource(R.string.trip_e),Modifier.align(Alignment.CenterEnd),fontSize=9.sp,color=scheme.onSurfaceVariant)
  }
  Column(Modifier.weight(1f)){
   Text(if(heading!=null&&sector!=null)stringResource(R.string.trip_heading_value,stringResource(labels[sector]),roundedHeading(heading.degrees))else "—",fontWeight=FontWeight.Bold,fontSize=17.sp)
   Text(stringResource(if(heading==null)R.string.trip_heading_unavailable else R.string.trip_direction),style=MaterialTheme.typography.labelSmall,color=scheme.onSurfaceVariant)
  }
 }
}
@Composable private fun TripClock(time:String,date:String){
 Column(horizontalAlignment=Alignment.End){
  Text(time,fontSize=25.sp,fontWeight=FontWeight.SemiBold)
  Text(date,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2)
 }
}
@Composable internal fun TripCockpitHeader(reading:TripReading,selected:Int,onSelect:(Int)->Unit,onReset:(Int)->Unit,mode:Int,time:String,date:String,nowElapsed:Long){
 val heading=reading.headingAt(nowElapsed)
 val scale=LocalDensity.current.fontScale
 FiestaPanel(corner=14.dp,emphasized=true){
  BoxWithConstraints(Modifier.fillMaxWidth().padding(8.dp)){
   // Wide portrait/landscape gets three columns. Narrow or large text gets a second line.
   val wide=maxWidth.value>=440f*scale
   if(mode==0&&!wide){
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
      TripBlock(reading,selected,onSelect,onReset,Modifier.weight(1f))
      TripClock(time,date)
     }
     HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.35f))
     CompassBlock(heading,Modifier.fillMaxWidth())
    }
   }else{
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
     if(mode!=2)TripBlock(reading,selected,onSelect,onReset,Modifier.weight(if(mode==0)1.1f else 1f))
     if(mode!=1)CompassBlock(heading,Modifier.weight(1f))
     TripClock(time,date)
    }
   }
  }
 }
}
