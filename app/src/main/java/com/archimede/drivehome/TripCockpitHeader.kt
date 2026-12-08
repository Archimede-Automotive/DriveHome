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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.selection.selectable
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
 Column(modifier.testTag("trip_zone"),verticalArrangement=Arrangement.spacedBy(1.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
   for(i in 0..1){
    val active=selected==i
    val shape=RoundedCornerShape(7.dp)
    Box(Modifier.weight(1f).heightIn(min=48.dp).background(if(active)scheme.secondaryContainer else scheme.surface,shape)
     .border(1.dp,if(active)scheme.primary else scheme.outline.copy(alpha=.45f),shape)
     .selectable(selected=active,role=Role.Tab,onClick={onSelect(i)}).testTag(if(i==0)"trip_a" else "trip_b"),contentAlignment=Alignment.Center){
     Text(stringResource(if(i==0)R.string.trip_a else R.string.trip_b),fontSize=10.sp,fontWeight=FontWeight.SemiBold,color=if(active)scheme.primary else scheme.onSurface,maxLines=1,softWrap=false)
    }
   }
  }
  Column(Modifier.fillMaxWidth().heightIn(min=48.dp).combinedClickable(onClick={onSelect(1-selected)},onLongClickLabel=stringResource(R.string.trip_reset),onLongClick={confirm=selected}).padding(vertical=1.dp),verticalArrangement=Arrangement.Center){
   Text(stringResource(R.string.trip_distance,totals.metres/1000.0),fontSize=18.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
   Text(duration(totals.measuredMs),fontSize=11.sp,lineHeight=13.sp,color=scheme.onSurfaceVariant,maxLines=1,softWrap=false)
   val average=totals.meanKmh
   Text(if(average==null)stringResource(R.string.trip_mean_unknown)else stringResource(R.string.trip_mean,average),fontSize=10.sp,lineHeight=12.sp,color=scheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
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
 Column(modifier.testTag("compass_zone"),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(1.dp)){
  Box(Modifier.size(62.dp),contentAlignment=Alignment.Center){
   Canvas(Modifier.matchParentSize()){
    val center=Offset(size.width/2,size.height/2)
    val radius=size.minDimension*.38f
    drawCircle(scheme.surface, radius,center)
    drawCircle(scheme.outline.copy(alpha=.65f),radius,center,style=Stroke(1.dp.toPx()))
    drawArc(scheme.primary.copy(alpha=.8f),-140f,100f,false,topLeft=Offset(center.x-radius,center.y-radius),size=androidx.compose.ui.geometry.Size(radius*2,radius*2),style=Stroke(1.4.dp.toPx()))
    for(i in 0 until 32){
     val radians=i*Math.PI/16
     fun point(r:Float)=Offset(center.x+(sin(radians)*r).toFloat(),center.y-(cos(radians)*r).toFloat())
     drawLine(scheme.onSurfaceVariant,point(radius),point(radius*(if(i%4==0).78f else .90f)),1.dp.toPx())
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
  Text(if(heading!=null&&sector!=null)stringResource(R.string.trip_heading_value,stringResource(labels[sector]),roundedHeading(heading.degrees))else "—",fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=17.sp,maxLines=1,softWrap=false)
  Text(stringResource(if(heading==null)R.string.trip_heading_unavailable_short else R.string.trip_direction_short),fontSize=10.sp,lineHeight=12.sp,color=scheme.onSurfaceVariant,textAlign=TextAlign.Center,maxLines=2)
 }
}
@Composable private fun TripClock(time:String,date:String,modifier:Modifier=Modifier){
 Column(modifier.testTag("clock_zone"),horizontalAlignment=Alignment.End){
  Text(time,fontSize=23.sp,lineHeight=26.sp,fontWeight=FontWeight.SemiBold,maxLines=1,softWrap=false)
  Text(date,fontSize=10.sp,lineHeight=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2,textAlign=TextAlign.End)
 }
}
@Composable private fun ZoneDivider(){
 Box(Modifier.width(1.dp).height(78.dp).background(MaterialTheme.colorScheme.outline.copy(alpha=.30f)))
}
@Composable internal fun TripCockpitHeader(reading:TripReading,selected:Int,onSelect:(Int)->Unit,onReset:(Int)->Unit,mode:Int,time:String,date:String,nowElapsed:Long){
 val heading=reading.headingAt(nowElapsed)
 val scale=LocalDensity.current.fontScale
 FiestaPanel(Modifier.testTag("travel_header"),corner=14.dp,emphasized=true){
  BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=7.dp,vertical=5.dp)){
   // Normal phone portrait must use three adjacent zones. Only truly constrained
   // accessibility/viewport cases get a stacked fallback; never shrink text silently.
   val three=TravelHeaderPolicy.threeColumns(maxWidth.value,scale)
   if(mode==0&&!three){
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
      TripBlock(reading,selected,onSelect,onReset,Modifier.weight(1f))
      TripClock(time,date)
     }
     HorizontalDivider(color=MaterialTheme.colorScheme.outline.copy(alpha=.35f))
     CompassBlock(heading,Modifier.fillMaxWidth())
    }
   }else{
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
     if(mode!=2)TripBlock(reading,selected,onSelect,onReset,Modifier.weight(if(mode==0)1.55f else 1f))
     if(mode==0)ZoneDivider()
     if(mode!=1)CompassBlock(heading,Modifier.weight(if(mode==0)1f else 1.3f))
     ZoneDivider()
     TripClock(time,date,if(mode==0)Modifier.weight(1.05f) else Modifier.widthIn(min=76.dp))
    }
   }
  }
 }
}
