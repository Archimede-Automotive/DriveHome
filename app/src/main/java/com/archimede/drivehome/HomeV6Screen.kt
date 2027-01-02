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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.draw.shadow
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
    val shape=RoundedCornerShape(14.dp)
    Column(modifier.shadow(3.dp,shape).background(Brush.verticalGradient(listOf(scheme.surfaceVariant.copy(alpha=.76f),scheme.surface,scheme.surface)),shape)
        .border(1.dp,scheme.outline.copy(alpha=.7f),shape).padding(8.dp),content=content)
}

@Composable internal fun V6Header(gps:HeaderGpsState,simulation:Boolean,dark:Boolean,now:java.time.LocalDateTime,automatic:Boolean=false,bt:HeaderBluetoothState=HeaderBluetoothState.UNKNOWN,requestBluetooth:()->Unit={},toggle:()->Unit){
 val scheme=MaterialTheme.colorScheme
 BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min=56.dp).testTag("v6_header")){
  val full=maxWidth>=600.dp
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(full)9.dp else 4.dp)){
   Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){Text("DriveHome",fontSize=if(full)26.sp else 20.sp,fontWeight=FontWeight.Black,fontStyle=FontStyle.Italic,maxLines=1);GtSlashMark(Modifier.size(26.dp,17.dp))}
   if(simulation)Text("SIM",color=scheme.primary,fontSize=14.sp,fontWeight=FontWeight.Bold)
   if(full){
    VerticalDivider(Modifier.height(27.dp))
    Icon(painterResource(R.drawable.ic_v6_temperature),contentDescription="Temperatura esterna non disponibile",modifier=Modifier.size(22.dp))
    Text("Est. —°C",color=scheme.onSurfaceVariant,fontSize=16.sp,maxLines=1)
    VerticalDivider(Modifier.height(27.dp))
    IconButton(onClick=requestBluetooth,enabled=bt==HeaderBluetoothState.PERMISSION_REQUIRED,modifier=Modifier.size(48.dp).testTag("v6_bt_status")){
     Icon(painterResource(R.drawable.ic_v6_bluetooth),contentDescription=bt.description,tint=if(bt==HeaderBluetoothState.ACTIVE||bt==HeaderBluetoothState.AUDIO_CONNECTED)scheme.primary else scheme.onSurfaceVariant.copy(alpha=.55f),modifier=Modifier.size(22.dp))
    }
   }
   Icon(painterResource(R.drawable.ic_gps_power),contentDescription=gps.description,tint=if(gps==HeaderGpsState.LIVE)scheme.primary else scheme.onSurfaceVariant.copy(alpha=.55f),modifier=Modifier.size(25.dp).testTag("v6_gps_status"))
   if(full)Icon(painterResource(R.drawable.ic_v6_obd_off),contentDescription="OBD non collegato a DriveHome; stato adattatore non verificato",tint=scheme.onSurfaceVariant,modifier=Modifier.size(26.dp).testTag("v6_obd_status"))
   if(full)Icon(painterResource(R.drawable.ic_v6_signal),contentDescription="Rete non disponibile",tint=scheme.onSurfaceVariant.copy(alpha=.48f),modifier=Modifier.size(22.dp))
   IconButton(onClick=toggle,modifier=Modifier.size(48.dp)){Icon(painterResource(if(automatic) R.drawable.ic_v6_auto else if(dark)R.drawable.ic_v6_moon else R.drawable.ic_v6_sun),contentDescription=if(automatic)"Tema automatico; cambia tema" else if(dark)"Tema notte; cambia tema" else "Tema giorno; cambia tema",modifier=Modifier.size(29.dp))}
   Column(horizontalAlignment=Alignment.End){Text(now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),fontSize=if(full)30.sp else 24.sp,fontWeight=FontWeight.Black,maxLines=1);Text(now.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM",Locale.ITALIAN)),fontSize=if(full)16.sp else 13.sp,maxLines=1)}
  }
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
 val accent=MaterialTheme.colorScheme.primary;val muted=MaterialTheme.colorScheme.onSurfaceVariant;val hubFill=MaterialTheme.colorScheme.surface
 val validRpm=rpm?.takeIf{it in 0..8000}
 val displayedRpm by androidx.compose.animation.core.animateFloatAsState((validRpm?:0).toFloat(),animationSpec=androidx.compose.animation.core.tween(220),label="rpm")
 BoxWithConstraints(modifier.testTag("v6_speed_stage"),contentAlignment=Alignment.Center){
  val speedSize=(maxHeight.value*.46f).coerceIn(48f,112f).sp
  val tall=maxHeight>=210.dp
  Canvas(Modifier.fillMaxSize().padding(horizontal=8.dp,vertical=2.dp)){
   val radius=minOf(size.width*.38f,size.height*.85f);val center=Offset(size.width/2f,size.height*.90f)
   val bounds=Offset(center.x-radius,center.y-radius);val diameter=Size(radius*2,radius*2);val start=190f;val sweep=160f
   drawArc(muted.copy(alpha=.17f),start,sweep,false,bounds,diameter,style=Stroke(13.dp.toPx()))
   drawArc(muted.copy(alpha=.46f),start,sweep,false,bounds,diameter,style=Stroke(2.dp.toPx()))
   if(validRpm!=null)drawArc(accent,start,sweep*displayedRpm/8000f,false,bounds,diameter,style=Stroke(10.dp.toPx(),cap=StrokeCap.Round))
   drawArc(Color(0xFFE31937),310f,40f,false,bounds,diameter,style=Stroke(3.dp.toPx()))
   val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{textSize=(if(tall)20 else 14).sp.toPx();typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD_ITALIC);textAlign=android.graphics.Paint.Align.CENTER}
   repeat(33){i->
    val a=Math.toRadians((start+sweep*i/32).toDouble());val ux=cos(a).toFloat();val uy=sin(a).toFloat();val inner=radius*(if(i%4==0).91f else .96f);val color=if(i>=24)Color(0xFFE31937)else muted
    drawLine(color,Offset(center.x+ux*inner,center.y+uy*inner),Offset(center.x+ux*radius,center.y+uy*radius),if(i%4==0)2.dp.toPx()else 1.dp.toPx())
    if(i%4==0){paint.color=color.toArgb();val r=radius*.81f;drawContext.canvas.nativeCanvas.drawText((i/4).toString(),center.x+ux*r,center.y+uy*r-(paint.ascent()+paint.descent())/2,paint)}
   }
   if(validRpm!=null){val a=Math.toRadians((start+sweep*displayedRpm/8000f).toDouble());val pin=Offset(center.x-radius*.40f,center.y-radius*.33f);drawLine(accent,pin,Offset(center.x+cos(a).toFloat()*radius*.89f,center.y+sin(a).toFloat()*radius*.89f),4.dp.toPx(),StrokeCap.Round);drawCircle(muted,7.dp.toPx(),pin);drawCircle(hubFill,5.dp.toPx(),pin);drawCircle(accent,2.dp.toPx(),pin)}
  }
  Column(Modifier.align(Alignment.BottomCenter).padding(bottom=3.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy((-2).dp)){
   Text("RPM × 1000",fontSize=if(tall)16.sp else 12.sp,fontWeight=FontWeight.Bold,color=muted)
   Text(validRpm?.let{String.format(Locale.ITALY,"%.1f",it/1000f)}?:"—",fontSize=if(tall)25.sp else 17.sp,color=accent,fontWeight=FontWeight.Bold)
   Text(speed?.toString()?:"—",fontSize=speedSize,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black,lineHeight=speedSize,modifier=Modifier.testTag("v6_gps_speed"))
   Text(if(speed!=null)"km/h · GPS" else "km/h",fontSize=if(tall)24.sp else 15.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Bold,color=muted)
   Text(odo?.let{"ODO ≈ "+String.format(Locale.ITALY,"%,d",(it/1000).toLong())+" km"}?:"ODO — km",fontSize=if(tall)15.sp else 12.sp,modifier=Modifier.testTag("cockpit_odo"))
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
     Icon(painterResource(icon),contentDescription=label,modifier=Modifier.size(33.dp));Column{Text(label,fontSize=16.sp,maxLines=1);Text(value,fontSize=25.sp,fontWeight=FontWeight.Bold)}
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
