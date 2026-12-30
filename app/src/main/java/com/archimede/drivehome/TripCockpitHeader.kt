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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected as semanticSelected
import androidx.compose.ui.text.font.FontStyle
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
 val shape=RoundedCornerShape(10.dp)
 Column(modifier.testTag("trip_zone").heightIn(min=112.dp).background(scheme.background,shape).border(1.dp,scheme.primary.copy(alpha=.80f),shape).padding(horizontal=4.dp,vertical=2.dp),verticalArrangement=Arrangement.Center){
  for(i in 0..1){
   val active=selected==i
   val totals=if(i==0)reading.a else reading.b
   val average=totals.meanKmh
   if(i==1)HorizontalDivider(color=scheme.primary.copy(alpha=.48f))
   Column(Modifier.fillMaxWidth().heightIn(min=48.dp)
    .combinedClickable(role=Role.Tab,onClick={onSelect(i)},onLongClickLabel=stringResource(R.string.trip_reset),onLongClick={onSelect(i);confirm=i})
    .semantics{semanticSelected=active}.testTag(if(i==0)"trip_a" else "trip_b")
    .padding(vertical=2.dp),verticalArrangement=Arrangement.Center){
    BoxWithConstraints(Modifier.fillMaxWidth()){
     val inline=maxWidth>=101.dp&&LocalDensity.current.fontScale<=1.15f
     val title:@Composable ()->Unit={
      Row(verticalAlignment=Alignment.CenterVertically){
       Text("/",color=scheme.primary,fontWeight=FontWeight.Black,fontStyle=FontStyle.Italic,fontSize=12.sp)
       Text(stringResource(if(i==0)R.string.trip_a else R.string.trip_b),fontSize=11.sp,fontWeight=FontWeight.Bold,fontStyle=FontStyle.Italic,color=if(active)scheme.onSurface else scheme.onSurfaceVariant,maxLines=1,softWrap=false)
      }
     }
     val distance:@Composable ()->Unit={
      Text(stringResource(R.string.trip_distance,totals.metres/1000.0),fontSize=13.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
     }
     if(inline)Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)){
      title();Box(Modifier.weight(1f),contentAlignment=Alignment.CenterEnd){distance()}
     }else Column{title();TripMetric(0){distance()}}
    }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp),verticalAlignment=Alignment.CenterVertically){
     Box(Modifier.weight(1f)){TripMetric(1){Text(duration(totals.measuredMs),fontSize=9.sp,lineHeight=11.sp,maxLines=1,softWrap=false)}}
     TripMetric(2){Text(if(average==null)"—" else String.format(Locale.getDefault(),"%.0f",average),fontSize=9.sp,lineHeight=11.sp,color=scheme.onSurfaceVariant,maxLines=1)}
     Text("km/h",fontSize=8.sp,lineHeight=10.sp,color=scheme.onSurfaceVariant,maxLines=1)
    }
   }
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
 val ink=MaterialTheme.colorScheme.primary
 Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)){
  Canvas(Modifier.size(10.dp)){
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
@Composable private fun CompassDial(degrees:Double?,rotating:Boolean,modifier:Modifier=Modifier,diameter:androidx.compose.ui.unit.Dp=88.dp){
 val scheme=MaterialTheme.colorScheme
 val dark=scheme.background.red<.5f
 val red=scheme.primary
 Box(modifier.size(diameter),contentAlignment=Alignment.Center){
  Canvas(Modifier.matchParentSize()){
   val c=Offset(size.width/2,size.height/2)
   val r=size.minDimension*.41f
   val metal=if(dark)listOf(Color(0xFFF0F1F4),Color(0xFF6D7079),Color(0xFFD8DBE0),Color(0xFF42444B))else listOf(Color(0xFF888D97),Color.White,Color(0xFF555961))
   drawCircle(Brush.linearGradient(metal),r+3.dp.toPx(),c,style=Stroke(4.dp.toPx()))
   val oval=androidx.compose.ui.geometry.Size(r*2,r*2)
   val top=Offset(c.x-r,c.y-r)
   drawCircle(Brush.radialGradient(if(dark)listOf(Color(0xFF191B20),Color(0xFF07080A))else listOf(Color.White,Color(0xFFDFE2E6)),c,r),r,c)
   if(dark)for(i in 4 downTo 1){
    drawArc(red.copy(alpha=.035f*i),-150f,300f,false,top,oval,style=Stroke((i*2).dp.toPx(),cap=StrokeCap.Round))
   }
   drawCircle(scheme.outline.copy(alpha=.48f),r,c,style=Stroke(1.dp.toPx()))
   drawArc(red,-150f,300f,false,top,oval,style=Stroke(1.7.dp.toPx(),cap=StrokeCap.Round))
   for(i in 0 until 48){
    val a=i*Math.PI/24-Math.toRadians(if(rotating)degrees?:0.0 else 0.0)
    fun point(rr:Float)=Offset(c.x+(sin(a)*rr).toFloat(),c.y-(cos(a)*rr).toFloat())
    val major=i%12==0
    drawLine(scheme.onSurfaceVariant.copy(alpha=if(major)1f else .7f),point(r*.95f),point(r*(if(major).73f else .86f)),(if(major)1.4 else .7).dp.toPx())
   }
   if(degrees!=null){
    rotate(CompassPresentation.needle(degrees,rotating).toFloat(),c){
     val tip=Path().apply{moveTo(c.x,c.y-r*.80f);lineTo(c.x-r*.29f,c.y+r*.08f);lineTo(c.x+r*.29f,c.y+r*.08f);close()}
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
  val cardinals=listOf(R.string.trip_n,R.string.trip_e,R.string.trip_s,R.string.trip_w)
  for(i in cardinals.indices){
   val angle=Math.toRadians(CompassPresentation.cardinal(i,degrees,rotating))
   Text(stringResource(cardinals[i]),Modifier.align(Alignment.Center).offset(
    x=(diameter.value*.42*sin(angle)).dp,y=(-diameter.value*.42*cos(angle)).dp
   ),fontSize=11.sp,fontWeight=FontWeight.Bold,color=if(i==0&&rotating&&degrees!=null)red else scheme.onSurface)
  }
 }
}
@Composable private fun CompassBlock(heading:TripHeading?,magnetic:MagneticHeading?,rotating:Boolean,modifier:Modifier=Modifier){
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
  val adaptiveDiameter=(maxWidth*.47f).coerceIn(88.dp,108.dp)
  if(maxWidth>=150.dp&&LocalDensity.current.fontScale<=1.15f){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
    CompassDial(degrees,rotating,diameter=adaptiveDiameter)
    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){words()}
   }
  }else{
   Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(1.dp)){
    CompassDial(degrees,rotating)
    words()
   }
  }
 }
}
@Composable internal fun TripCockpitHeader(reading:TripReading,selected:Int,onSelect:(Int)->Unit,onReset:(Int)->Unit,mode:Int,nowElapsed:Long,magnetic:MagneticHeading?=null,showHybrid:Boolean=true,rotatingCompass:Boolean=false,gpsHeading:TripHeading?=null){
 val heading=gpsHeading?.takeIf{nowElapsed-it.elapsedMs in 0L until InstrumentPolicy.SPEED_MAX_AGE_MS}
 val magneticFresh=magnetic?.takeIf{it.fresh(nowElapsed)}
 val scale=LocalDensity.current.fontScale
 BoxWithConstraints(Modifier.fillMaxWidth().testTag("travel_header").padding(vertical=3.dp)){
  val three=TravelHeaderPolicy.threeColumns(maxWidth.value-14f,scale)
  if(mode==0&&!three&&showHybrid){
   Column(verticalArrangement=Arrangement.spacedBy(4.dp)){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
     TripBlock(reading,selected,onSelect,onReset,Modifier.weight(1f))
     GtHybridPanel(Modifier.weight(1f))
    }
    CompassBlock(heading,magneticFresh,rotatingCompass,Modifier.fillMaxWidth())
   }
  }else{
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
    if(mode!=2)TripBlock(reading,selected,onSelect,onReset,Modifier.weight(if(mode==0)1.1f else 1f))
    if(mode!=1)CompassBlock(heading,magneticFresh,rotatingCompass,Modifier.weight(if(mode==0).94f else 1f))
    if(showHybrid)GtHybridPanel(Modifier.weight(1.13f))
   }
  }
 }
}
