package com.archimede.drivehome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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

@Composable internal fun V6Header(gps: Boolean, simulation: Boolean, dark: Boolean, toggle: ()->Unit) {
    val scheme=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("v6_header"),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Drive",fontWeight=FontWeight.Bold,fontSize=22.sp)
            Text("Home ///",fontWeight=FontWeight.Bold,fontSize=22.sp,color=scheme.primary)
        }
        Spacer(Modifier.weight(1f))
        Text(if(gps) "● GPS valido" else "GPS in attesa",color=if(gps) Color(0xFF278D44) else scheme.onSurfaceVariant,fontSize=13.sp)
        Text(if(simulation) "SIMULAZIONE" else "OBD non disponibile",color=scheme.onSurfaceVariant,fontSize=13.sp)
        IconButton(onClick=toggle,modifier=Modifier.size(48.dp)) {
            Text(if(dark) "☀" else "☾",fontSize=24.sp,color=scheme.primary)
        }
    }
}

/** Authenticated map preview only: idle actions inside the map card. */
@Composable internal fun V6NavigationCard(modifier: Modifier, navigate: ()->Unit, course: TripHeading?, dark:Boolean, places:@Composable ()->Unit) {
    V6Card(modifier.testTag("v6_navigation_card")) {
        NavPreview(dark,Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),idleControls={
            places()
            OutlinedButton(onClick=navigate,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("navigate_action"),
                border=androidx.compose.foundation.BorderStroke(2.dp,MaterialTheme.colorScheme.primary),shape=RoundedCornerShape(14.dp)) {
                Icon(painterResource(R.drawable.ic_quick_navigation),contentDescription=null,modifier=Modifier.size(24.dp))
                Spacer(Modifier.width(6.dp))
                Text("Naviga ›",fontWeight=FontWeight.Bold,fontSize=17.sp)
            }
        },course={V6GpsCourse(course)})
    }
}
@Composable internal fun V6SpeedRpm(speed:Int?, odo:Double?,modifier:Modifier=Modifier) {
    val accent=MaterialTheme.colorScheme.primary
    val muted=MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier.testTag("v6_speed_stage"),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            val diameter=minOf(size.width*.98f,size.height*.98f)
            val left=(size.width-diameter)/2f
            val top=(size.height-diameter)/2f
            val center=Offset(size.width/2f,top+diameter/2f)
            val radius=diameter*.5f
            drawArc(accent.copy(alpha=.55f),150f,240f,false,Offset(left,top),Size(diameter,diameter),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
            drawArc(Color(0xFFFF5500),150f+240f*6.5f/8f,240f*1.5f/8f,false,Offset(left,top),Size(diameter,diameter),style=Stroke(3.dp.toPx(),cap=StrokeCap.Round))
            repeat(33){ i ->
                val angle=Math.toRadians(150.0+240.0*i/32)
                val inner=radius*(if(i%4==0).88f else .94f)
                drawLine(if(i>=26) Color(0xFFFF5500) else muted,
                    Offset(center.x+cos(angle).toFloat()*inner,center.y+sin(angle).toFloat()*inner),
                    Offset(center.x+cos(angle).toFloat()*radius,center.y+sin(angle).toFloat()*radius),1.dp.toPx())
            }
            val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color=muted.toArgb()
                textSize=16.sp.toPx()
                typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD)
                textAlign=android.graphics.Paint.Align.CENTER
            }
            repeat(9){i->
                val angle=Math.toRadians(150.0+240.0*i/8)
                val r=radius*.73f
                drawContext.canvas.nativeCanvas.drawText(i.toString(),center.x+cos(angle).toFloat()*r,
                    center.y+sin(angle).toFloat()*r-(paint.ascent()+paint.descent())/2f,paint)
            }
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            Text(speed?.toString() ?: "—",fontSize=50.sp,fontWeight=FontWeight.Black,modifier=Modifier.testTag("v6_gps_speed"))
            Text("km/h",fontSize=15.sp,color=muted)
            Text(odo?.let{"ODO ≈ "+String.format(Locale.ITALY,"%,d",(it/1000).toLong())+" km"}?:"ODO — km",
                fontSize=13.sp,fontWeight=FontWeight.Medium,modifier=Modifier.testTag("cockpit_odo"))
            Text("RPM — x1000",fontSize=15.sp,color=accent)
        }
    }
}

@Composable internal fun V6TelemetryTrip(trip: TripReading, onReset:(Int)->Unit) {
    Row(Modifier.fillMaxWidth().testTag("v6_telemetry"),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf(Triple("Refrigerante","— °C",R.drawable.ic_v6_coolant),Triple("ECU","— V",R.drawable.ic_v6_battery),Triple("Carburante","— %",R.drawable.ic_search_fuel)).forEach { (name,value,icon)->
            V6Card(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                    Icon(painterResource(icon),contentDescription=null,modifier=Modifier.size(28.dp),tint=MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(8.dp))
                    Column { Text(name,fontSize=13.sp,maxLines=1); Text(value,fontWeight=FontWeight.Bold,fontSize=18.sp) }
                }
            }
        }
    }
    var reset by remember { mutableStateOf<Int?>(null) }
    V6Card(Modifier.fillMaxWidth().testTag("trip_zone")) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf(trip.a,trip.b).forEachIndexed { index,total ->
                Box(Modifier.weight(1f).heightIn(min=48.dp).testTag(if(index==0)"trip_a" else "trip_b")
                    .clickable{reset=index},contentAlignment=Alignment.Center) {
                    Text("Trip "+if(index==0)"A  "+String.format(Locale.ITALY,"%.1f km",total.metres/1000)
                    else "B  "+String.format(Locale.ITALY,"%.1f km",total.metres/1000),fontWeight=FontWeight.Bold)
                }
            }
        }
    }
    reset?.let { index ->
        AlertDialog(onDismissRequest={reset=null},title={Text("Azzera Trip "+if(index==0)"A" else "B")},
            text={Text("Azzerare il contatore parziale selezionato?")},
            confirmButton={TextButton(onClick={onReset(index);reset=null}){Text("Azzera")}},
            dismissButton={TextButton(onClick={reset=null}){Text("Annulla")}})
    }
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
