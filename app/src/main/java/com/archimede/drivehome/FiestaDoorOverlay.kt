package com.archimede.drivehome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DoorAlert = Color(0xFFFF2A2A)

/** Markers align to the supplied 864x1152 top-down image, front facing up.
 *  Never claims a physical opening angle: a highlight identifies the door only. */
@Composable internal fun TopDownCarView(snapshot: DoorSnapshot, modifier: Modifier = Modifier) {
    Box(modifier.aspectRatio(.75f).testTag("fiesta_top_down")) {
        Image(painterResource(R.drawable.fiesta_top_blue), "Fiesta vista dall'alto",
            Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        Canvas(Modifier.fillMaxSize()) {
            // Match ContentScale.Fit, including letterbox offsets on compact viewports.
            val w = minOf(size.width, size.height * .75f)
            val h = w / .75f
            val ox = (size.width - w) / 2f
            val oy = (size.height - h) / 2f
            val stroke = 3.dp.toPx()
            snapshot.opened.forEach { door ->
                val (x, y, ww, hh) = when (door) {
                    FiestaDoor.FRONT_LEFT -> listOf(.225f, .445f, .10f, .17f)
                    FiestaDoor.FRONT_RIGHT -> listOf(.675f, .445f, .10f, .17f)
                    FiestaDoor.REAR_LEFT -> listOf(.225f, .62f, .10f, .16f)
                    FiestaDoor.REAR_RIGHT -> listOf(.675f, .62f, .10f, .16f)
                    FiestaDoor.HATCH -> listOf(.28f, .80f, .44f, .10f)
                    FiestaDoor.HOOD -> listOf(.28f, .09f, .44f, .14f)
                }
                drawRoundRect(DoorAlert.copy(alpha = .30f), Offset(ox+x*w,oy+y*h), Size(ww*w,hh*h),
                    androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
                drawRoundRect(DoorAlert, Offset(ox+x*w,oy+y*h), Size(ww*w,hh*h),
                    androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()), style=Stroke(stroke))
            }
        }
    }
}

@Composable internal fun FiestaDoorOverlay(snapshot: DoorSnapshot, modifier: Modifier = Modifier) {
    val alerts = snapshot.opened
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.then(if (alerts.isNotEmpty()) Modifier.border(2.dp,DoorAlert,shape) else Modifier)
        .padding(4.dp).testTag("fiesta_vehicle_card"),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        if (snapshot.source == DoorSource.SIMULATION)
            Text("SIMULAZIONE", color=accent,fontSize=11.sp,fontWeight=FontWeight.Bold,
                modifier=Modifier.testTag("door_simulation_badge"))
        if (alerts.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawOval(accent.copy(alpha=.28f), Offset(size.width*.10f,size.height*.72f),
                        Size(size.width*.8f,size.height*.20f),style=Stroke(2.dp.toPx()))
                }
                Image(painterResource(R.drawable.fiesta_3d_blue),"Fiesta blu metallizzato",
                    Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
            }
            Text(if(snapshot.allClosed) "Porte chiuse" else "Stato porte non disponibile",
                fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(Modifier.weight(1f).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight(),contentAlignment=Alignment.Center) {
                    TopDownCarView(snapshot,Modifier.fillMaxHeight().widthIn(max=140.dp))
                }
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    alerts.forEach { door ->
                        Text(door.label.uppercase() + if(door == FiestaDoor.HATCH || door == FiestaDoor.HOOD) " APERTO" else " APERTA",
                            color=MaterialTheme.colorScheme.onSurface,fontSize=11.sp,lineHeight=12.sp,
                            fontWeight=FontWeight.Bold,modifier=Modifier.fillMaxWidth()
                                .border(1.dp,DoorAlert,shape).background(DoorAlert.copy(alpha=.10f),shape)
                                .padding(4.dp).testTag("door_alert_"+door.name.lowercase()))
                    }
                    if (snapshot.hasUnknown) Text("Altri stati non disponibili",
                        fontSize=10.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
