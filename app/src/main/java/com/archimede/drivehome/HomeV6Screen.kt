package com.archimede.drivehome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.rotate
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable internal fun V6Card(modifier: Modifier=Modifier, content: @Composable ColumnScope.()->Unit) {
    val scheme=MaterialTheme.colorScheme
    val shape=RoundedCornerShape(12.dp)
    Column(modifier.background(Brush.verticalGradient(listOf(scheme.surface,scheme.surface.copy(alpha=.65f))),shape)
        .border(1.dp,scheme.outline.copy(alpha=.65f),shape).padding(6.dp),content=content)
}

@Composable internal fun V6Header(gps:Boolean,simulation:Boolean,dark:Boolean,now:java.time.LocalDateTime,toggle:()->Unit){
 val scheme=MaterialTheme.colorScheme
 Row(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("v6_header"),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
  Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){Text("DriveHome",fontSize=22.sp,fontWeight=FontWeight.Black,fontStyle=androidx.compose.ui.text.font.FontStyle.Italic,maxLines=1);GtSlashMark(Modifier.size(24.dp,15.dp))}
  if(simulation)Text("SIM",color=scheme.primary,fontSize=14.sp)
  Text("Est. —°C",color=scheme.onSurfaceVariant,fontSize=14.sp,maxLines=1)
  Icon(painterResource(R.drawable.ic_gps_power),contentDescription=if(gps)"GPS valido" else "GPS in attesa",tint=if(gps)scheme.primary else scheme.onSurfaceVariant,modifier=Modifier.size(24.dp))
  IconButton(onClick=toggle,modifier=Modifier.size(48.dp)){Text(if(dark)"☀" else "☾",fontSize=26.sp,modifier=Modifier.semantics{contentDescription="Cambia tema"})}
  Column(horizontalAlignment=Alignment.End){Text(now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),fontSize=24.sp,fontWeight=FontWeight.Bold);Text(now.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM",Locale.ITALIAN)),fontSize=13.sp,maxLines=1)}
 }
}
@Composable internal fun V6NavigationCard(modifier:Modifier,course:TripHeading?,dark:Boolean,limit:Int?,approximate:Boolean,places:@Composable ()->Unit){
 Row(modifier.testTag("v6_navigation_card"),horizontalArrangement=Arrangement.spacedBy(12.dp)){
  Box(Modifier.weight(.22f).fillMaxHeight()){places()}
  V6Card(Modifier.weight(.78f).fillMaxHeight()){
   Box(Modifier.fillMaxSize()){
    NavPreview(dark,Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),course={V6GpsCourse(course)},courseAtStart=true)
    if(limit!=null)Surface(Modifier.align(Alignment.BottomEnd).padding(10.dp).size(48.dp),shape=androidx.compose.foundation.shape.CircleShape,color=Color.White,border=androidx.compose.foundation.BorderStroke(4.dp,Color(0xFFE31937))){
     Box(contentAlignment=Alignment.Center){Text((if(approximate)"≈" else "")+limit.toString(),color=Color.Black,fontSize=21.sp,fontWeight=FontWeight.Black)}
    }
   }
  }
 }
}
@Composable internal fun V6SpeedRpm(speed:Int?,odo:Double?,modifier:Modifier=Modifier,rpm:Int?=null){
 val accent=MaterialTheme.colorScheme.primary;val muted=MaterialTheme.colorScheme.onSurfaceVariant
 val validRpm=rpm?.takeIf{it in 0..8000}
 val displayedRpm by androidx.compose.animation.core.animateFloatAsState((validRpm?:0).toFloat(),animationSpec=androidx.compose.animation.core.tween(220),label="rpm")
 BoxWithConstraints(modifier.testTag("v6_speed_stage"),contentAlignment=Alignment.Center){
  val speedSize=(maxHeight.value*.37f).coerceIn(48f,88f).sp
  Canvas(Modifier.fillMaxSize().padding(horizontal=8.dp,vertical=4.dp)){
   val radius=minOf(size.width*.39f,size.height*.87f);val center=Offset(size.width/2f,size.height*.91f)
   val bounds=Offset(center.x-radius,center.y-radius);val diameter=Size(radius*2,radius*2);val start=190f;val sweep=160f
   drawArc(muted.copy(alpha=.30f),start,sweep,false,bounds,diameter,style=Stroke(5.dp.toPx()))
   if(validRpm!=null)drawArc(accent,start,sweep*displayedRpm/8000f,false,bounds,diameter,style=Stroke(7.dp.toPx(),cap=StrokeCap.Round))
   drawArc(Color(0xFFE31937),310f,40f,false,bounds,diameter,style=Stroke(3.dp.toPx()))
   val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{textSize=16.sp.toPx();typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD);textAlign=android.graphics.Paint.Align.CENTER}
   repeat(33){i->
    val a=Math.toRadians((start+sweep*i/32).toDouble());val ux=cos(a).toFloat();val uy=sin(a).toFloat();val inner=radius*(if(i%4==0).88f else .94f);val color=if(i>=24)Color(0xFFE31937)else muted
    drawLine(color,Offset(center.x+ux*inner,center.y+uy*inner),Offset(center.x+ux*radius,center.y+uy*radius),if(i%4==0)2.dp.toPx()else 1.dp.toPx())
    if(i%4==0){paint.color=color.toArgb();val r=radius*.77f;drawContext.canvas.nativeCanvas.drawText((i/4).toString(),center.x+ux*r,center.y+uy*r-(paint.ascent()+paint.descent())/2,paint)}
   }
   if(validRpm!=null){val a=Math.toRadians((start+sweep*displayedRpm/8000f).toDouble());drawLine(Color(0xFFE31937),center,Offset(center.x+cos(a).toFloat()*radius*.83f,center.y+sin(a).toFloat()*radius*.83f),3.dp.toPx(),StrokeCap.Round)}
  }
  Column(Modifier.align(Alignment.Center).padding(top=20.dp),horizontalAlignment=Alignment.CenterHorizontally){
   Text("RPM × 1000",fontSize=13.sp,fontWeight=FontWeight.Bold,color=muted)
   Text(validRpm?.let{String.format(Locale.ITALY,"%.1f",it/1000f)}?:"—",fontSize=19.sp,color=accent,fontWeight=FontWeight.Bold)
   Text(speed?.toString()?:"—",fontSize=speedSize,fontWeight=FontWeight.Black,lineHeight=speedSize,modifier=Modifier.testTag("v6_gps_speed"))
   Text(if(speed!=null)"km/h · GPS" else "km/h",fontSize=15.sp,color=muted)
   Text(odo?.let{"ODO ≈ "+String.format(Locale.ITALY,"%,d",(it/1000).toLong())+" km"}?:"ODO — km",fontSize=14.sp,modifier=Modifier.testTag("cockpit_odo"))
  }
 }
}
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable internal fun V6TelemetryTrip(trip:TripReading,selected:Int,onSelect:(Int)->Unit,onReset:(Int)->Unit){
 var reset by remember{mutableStateOf<Int?>(null)}
 V6Card(Modifier.fillMaxWidth().testTag("v6_telemetry")){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){
   listOf(Triple("Refrigerante","— °C",R.drawable.ic_v6_coolant),Triple("Carburante","— %",R.drawable.ic_search_fuel)).forEach{(label,value,icon)->
    Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
     Icon(painterResource(icon),contentDescription=label,modifier=Modifier.size(25.dp));Column{Text(label,fontSize=13.sp,maxLines=1);Text(value,fontSize=20.sp,fontWeight=FontWeight.Bold)}
    }
   }
   Column(Modifier.weight(1f).testTag("trip_zone"),horizontalAlignment=Alignment.CenterHorizontally){
    Text("Trip A / B",fontSize=14.sp,fontWeight=FontWeight.Bold)
    Row{listOf("A","B").forEachIndexed{i,name->
     Text(name,Modifier.weight(1f).heightIn(min=48.dp).testTag(if(i==0)"trip_a" else "trip_b").combinedClickable(onClick={onSelect(i)},onLongClick={reset=i},onLongClickLabel="Azzera Trip $name").padding(6.dp),color=if(selected==i)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
    }}
    Text(String.format(Locale.ITALY,"%.1f km",(if(selected==0)trip.a else trip.b).metres/1000),fontSize=18.sp,fontWeight=FontWeight.Bold)
   }
  }
 }
 reset?.let{index->AlertDialog(onDismissRequest={reset=null},title={Text("Azzera Trip "+if(index==0)"A" else "B")},text={Text("Azzerare il contatore parziale selezionato?")},confirmButton={TextButton(onClick={onReset(index);reset=null}){Text("Azzera")}},dismissButton={TextButton(onClick={reset=null}){Text("Annulla")}})}
}
/** GPS course is not magnetic orientation. Never draw an arrow for unknown or stale data. */
@Composable private fun V6GpsCourse(course: TripHeading?) {
    var now by remember(course) { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(course) {
        if (course != null) {
            val remaining = InstrumentPolicy.SPEED_MAX_AGE_MS - (now - course.elapsedMs)
            if (remaining > 0) delay(remaining)
            now = android.os.SystemClock.elapsedRealtime()
        }
    }
    val valid = course?.takeIf {
        it.degrees.isFinite() && it.degrees >= 0.0 && it.degrees < 360.0 &&
            it.elapsedMs > 0L && now - it.elapsedMs in 0L until InstrumentPolicy.SPEED_MAX_AGE_MS
    }
    if (valid != null) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val ink = MaterialTheme.colorScheme.primary
            Canvas(Modifier.size(20.dp).rotate(valid.degrees.toFloat())) {
                val arrow = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width*.5f, size.height*.08f)
                    lineTo(size.width*.18f, size.height*.88f)
                    lineTo(size.width*.5f, size.height*.66f)
                    lineTo(size.width*.82f, size.height*.88f)
                    close()
                }
                drawPath(arrow, ink)
            }
            Text("Direzione GPS "+listOf("N","NE","E","SE","S","SO","O","NO")[((valid.degrees+22.5)/45).toInt()%8]+" "+valid.degrees.toInt()+"°",fontSize=12.sp,
                modifier=Modifier.testTag("v6_valid_course"))
        }
    }
}
