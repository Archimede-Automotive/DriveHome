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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(1.dp)){
   for(i in 0..1){
    val active=selected==i
    val shape=RoundedCornerShape(topStart=if(i==0)7.dp else 2.dp,bottomStart=if(i==0)7.dp else 2.dp,topEnd=if(i==1)7.dp else 2.dp,bottomEnd=if(i==1)7.dp else 2.dp)
    val dark=scheme.background.red<.5f
    val tabColors=if(active)listOf(if(dark)Color(0xFFFF3345)else Color(0xFFD4192D),Color(0xFF790B18),Color(0xFFB9001E))
     else if(dark)listOf(Color(0xFF32353B),Color(0xFF14161A),Color(0xFF090A0C))else listOf(Color.White,Color(0xFFDDE0E5))
    Box(Modifier.weight(1f).heightIn(min=48.dp)
     .selectable(selected=active,role=Role.Tab,onClick={onSelect(i)}).testTag(if(i==0)"trip_a" else "trip_b"),contentAlignment=Alignment.Center){
     Box(Modifier.fillMaxWidth().height(29.dp).background(Brush.verticalGradient(tabColors),shape)
      .border(1.dp,if(active)scheme.primary else scheme.outline.copy(alpha=.65f),shape),contentAlignment=Alignment.Center){
      Text(stringResource(if(i==0)R.string.trip_a else R.string.trip_b),fontSize=11.sp,fontWeight=FontWeight.SemiBold,color=if(active)Color.White else scheme.onSurface,maxLines=1,softWrap=false)
     }
    }
   }
  }
  Column(Modifier.fillMaxWidth().heightIn(min=48.dp).combinedClickable(onClick={onSelect(1-selected)},onLongClickLabel=stringResource(R.string.trip_reset),onLongClick={confirm=selected}).padding(vertical=1.dp),verticalArrangement=Arrangement.Center){
   TripMetric(0){Text(stringResource(R.string.trip_distance,totals.metres/1000.0),fontSize=17.sp,lineHeight=19.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)}
   TripMetric(1){Text(duration(totals.measuredMs),fontSize=12.sp,lineHeight=14.sp,fontWeight=FontWeight.SemiBold,maxLines=1,softWrap=false)}
   val average=totals.meanKmh
   TripMetric(2){Text(if(average==null)stringResource(R.string.trip_mean_unknown)else stringResource(R.string.trip_mean,average),fontSize=10.sp,lineHeight=12.sp,color=scheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)}
  }
 }
 confirm?.let{which->
  AlertDialog(onDismissRequest={confirm=null},title={Text(stringResource(R.string.trip_reset))},
   text={Text(stringResource(R.string.trip_reset_confirm,stringResource(if(which==0)R.string.trip_a else R.string.trip_b)))},
   confirmButton={TextButton(onClick={onReset(which);confirm=null}){Text(stringResource(R.string.trip_reset))}},
   dismissButton={TextButton(onClick={confirm=null}){Text(stringResource(android.R.string.cancel))}})
 }
}
@Composable private fun TripMetric(kind:Int,content:@Composable ()->Unit){
 val ink=MaterialTheme.colorScheme.onSurfaceVariant
 Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
  Canvas(Modifier.size(12.dp)){
   val w=size.width;val h=size.height;val stroke=1.2.dp.toPx()
   when(kind){
    0->{
     drawLine(ink,Offset(w*.10f,h*.90f),Offset(w*.37f,h*.10f),stroke,StrokeCap.Round)
     drawLine(ink,Offset(w*.90f,h*.90f),Offset(w*.63f,h*.10f),stroke,StrokeCap.Round)
     drawLine(ink,Offset(w*.5f,h*.10f),Offset(w*.5f,h*.42f),stroke)
     drawLine(ink,Offset(w*.5f,h*.58f),Offset(w*.5f,h*.9f),stroke)
    }
    1->{
     drawCircle(ink,w*.38f,Offset(w*.5f,h*.56f),style=Stroke(stroke))
     drawLine(ink,Offset(w*.5f,h*.56f),Offset(w*.5f,h*.30f),stroke)
     drawLine(ink,Offset(w*.5f,h*.56f),Offset(w*.67f,h*.65f),stroke)
     drawLine(ink,Offset(w*.38f,h*.06f),Offset(w*.62f,h*.06f),stroke)
    }
    else->{
     drawArc(ink,190f,160f,false,Offset(w*.10f,h*.17f),androidx.compose.ui.geometry.Size(w*.8f,h*.8f),style=Stroke(stroke))
     drawLine(ink,Offset(w*.5f,h*.65f),Offset(w*.75f,h*.35f),stroke,StrokeCap.Round)
    }
   }
  }
  content()
 }
}
@Composable private fun CompassDial(degrees:Double?,modifier:Modifier=Modifier){
 val scheme=MaterialTheme.colorScheme
 val dark=scheme.background.red<.5f
 val red=scheme.primary
 Box(modifier.size(72.dp),contentAlignment=Alignment.Center){
  Canvas(Modifier.matchParentSize()){
   val c=Offset(size.width/2,size.height/2)
   val r=size.minDimension*.39f
   val oval=androidx.compose.ui.geometry.Size(r*2,r*2)
   val top=Offset(c.x-r,c.y-r)
   drawCircle(Brush.radialGradient(if(dark)listOf(Color(0xFF191B20),Color(0xFF07080A))else listOf(Color.White,Color(0xFFDFE2E6)),c,r),r,c)
   if(dark)for(i in 4 downTo 1){
    drawArc(red.copy(alpha=.035f*i),-150f,300f,false,top,oval,style=Stroke((i*2).dp.toPx(),cap=StrokeCap.Round))
   }
   drawCircle(scheme.outline.copy(alpha=.48f),r,c,style=Stroke(1.dp.toPx()))
   drawArc(red,-150f,300f,false,top,oval,style=Stroke(1.7.dp.toPx(),cap=StrokeCap.Round))
   for(i in 0 until 48){
    val a=i*Math.PI/24
    fun point(rr:Float)=Offset(c.x+(sin(a)*rr).toFloat(),c.y-(cos(a)*rr).toFloat())
    val major=i%12==0
    drawLine(scheme.onSurfaceVariant.copy(alpha=if(major)1f else .7f),point(r*.95f),point(r*(if(major).73f else .86f)),(if(major)1.4 else .7).dp.toPx())
   }
   if(degrees!=null){
    rotate(degrees.toFloat(),c){
     val tip=Path().apply{moveTo(c.x,c.y-r*.80f);lineTo(c.x-r*.25f,c.y+r*.08f);lineTo(c.x+r*.25f,c.y+r*.08f);close()}
     val tail=Path().apply{moveTo(c.x,c.y+r*.74f);lineTo(c.x-r*.25f,c.y+r*.08f);lineTo(c.x+r*.25f,c.y+r*.08f);close()}
     if(dark)drawPath(tip,red.copy(alpha=.24f),style=Stroke(5.dp.toPx(),cap=StrokeCap.Round))
     drawPath(tail,Brush.verticalGradient(listOf(Color(0xFFF4F5F7),Color(0xFF777D86)),c.y,c.y+r))
     drawPath(tip,Brush.verticalGradient(listOf(Color(0xFFFF5363),Color(0xFFDB001F)),c.y-r,c.y))
     drawCircle(if(dark)Color(0xFF17191D)else Color.White,1.8.dp.toPx(),c)
    }
   }else{
    // A red symmetric hub, deliberately not a directional arrow.
    val d=r*.27f
    val hub=Path().apply{moveTo(c.x-d,c.y);lineTo(c.x,c.y-d);lineTo(c.x+d,c.y);lineTo(c.x,c.y+d);close()}
    drawPath(hub,red.copy(alpha=.23f))
    drawPath(hub,red,style=Stroke(1.5.dp.toPx()))
    drawLine(red,Offset(c.x-d*.55f,c.y),Offset(c.x+d*.55f,c.y),1.5.dp.toPx(),StrokeCap.Round)
   }
  }
  Text(stringResource(R.string.trip_n),Modifier.align(Alignment.TopCenter),fontSize=11.sp,fontWeight=FontWeight.Bold,color=scheme.onSurface)
  Text(stringResource(R.string.trip_s),Modifier.align(Alignment.BottomCenter),fontSize=11.sp,fontWeight=FontWeight.Bold,color=scheme.onSurface)
  Text(stringResource(R.string.trip_w),Modifier.align(Alignment.CenterStart),fontSize=11.sp,fontWeight=FontWeight.Bold,color=scheme.onSurface)
  Text(stringResource(R.string.trip_e),Modifier.align(Alignment.CenterEnd),fontSize=11.sp,fontWeight=FontWeight.Bold,color=scheme.onSurface)
 }
}
@Composable private fun CompassBlock(heading:TripHeading?,magnetic:MagneticHeading?,modifier:Modifier=Modifier){
 val scheme=MaterialTheme.colorScheme
 val degrees=heading?.degrees?:magnetic?.degrees
 val sector=degrees?.let(::headingSector)
 val labels=listOf(R.string.trip_n,R.string.trip_ne,R.string.trip_e,R.string.trip_se,R.string.trip_s,R.string.trip_sw,R.string.trip_w,R.string.trip_nw)
 val value=if(degrees!=null&&sector!=null)stringResource(R.string.trip_heading_value,stringResource(labels[sector]),roundedHeading(degrees))else "—"
 val label=stringResource(if(heading!=null)R.string.trip_direction_short else if(magnetic!=null)R.string.trip_magnetic_short else R.string.trip_heading_wait)
 val words:@Composable ()->Unit={
  Text(value,fontWeight=FontWeight.Bold,fontSize=16.sp,lineHeight=18.sp,maxLines=1,softWrap=false)
  Text(label,fontSize=10.sp,lineHeight=12.sp,color=scheme.onSurfaceVariant,textAlign=TextAlign.Center,maxLines=2)
 }
 BoxWithConstraints(modifier.testTag("compass_zone")){
  if(maxWidth>=150.dp&&LocalDensity.current.fontScale<=1.15f){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
    CompassDial(degrees)
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){words()}
   }
  }else{
   Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(1.dp)){
    CompassDial(degrees)
    words()
   }
  }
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
@Composable internal fun TripCockpitHeader(reading:TripReading,selected:Int,onSelect:(Int)->Unit,onReset:(Int)->Unit,mode:Int,time:String,date:String,nowElapsed:Long,magnetic:MagneticHeading?=null){
 val heading=reading.headingAt(nowElapsed)
 val magneticFresh=magnetic?.takeIf{it.fresh(nowElapsed)}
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
     CompassBlock(heading,magneticFresh,Modifier.fillMaxWidth())
    }
   }else{
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
     if(mode!=2)TripBlock(reading,selected,onSelect,onReset,Modifier.weight(if(mode==0)1.55f else 1f))
     if(mode==0)ZoneDivider()
     if(mode!=1)CompassBlock(heading,magneticFresh,Modifier.weight(if(mode==0)1f else 1.3f))
     ZoneDivider()
     TripClock(time,date,if(mode==0)Modifier.weight(1.05f) else Modifier.widthIn(min=76.dp))
    }
   }
  }
 }
}
