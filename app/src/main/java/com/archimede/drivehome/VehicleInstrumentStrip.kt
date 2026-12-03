package com.archimede.drivehome

import android.location.Location
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** The strip shares the existing foreground map fix. It never requests location itself.
 * The RPM cell is explicitly unavailable until a genuine read-only vehicle source exists.
 */
@Composable internal fun VehicleInstrumentStrip(
 fix:Location?,gpsEnabled:Boolean,showSpeed:Boolean,showRpm:Boolean,dark:Boolean,modifier:Modifier=Modifier
) {
 var expired by remember(fix,gpsEnabled,showSpeed){mutableStateOf(false)}
 LaunchedEffect(fix,gpsEnabled,showSpeed) {
  if(fix!=null && gpsEnabled && showSpeed){
   val age=(SystemClock.elapsedRealtimeNanos()-fix.elapsedRealtimeNanos)/1_000_000L
   delay((InstrumentPolicy.SPEED_MAX_AGE_MS-age).coerceIn(0L,InstrumentPolicy.SPEED_MAX_AGE_MS))
   expired=true
  }
 }
 val speed=if(!expired && gpsEnabled && showSpeed && fix!=null && fix.hasSpeed())
  InstrumentPolicy.speedKmh(fix.speed,(SystemClock.elapsedRealtimeNanos()-fix.elapsedRealtimeNanos)/1_000_000L,if(fix.hasSpeedAccuracy())fix.speedAccuracyMetersPerSecond else null)
 else null
 val muted=MaterialTheme.colorScheme.onSurfaceVariant
 val ink=MaterialTheme.colorScheme.onSurface
 val accent=MaterialTheme.colorScheme.primary
 val surface=if(dark)listOf(Color(0xFF25282D),Color(0xFF151619)) else listOf(Color(0xFFF2F3F5),Color(0xFFE5E7EB))
 Column(modifier.heightIn(min=88.dp).background(Brush.verticalGradient(surface),RoundedCornerShape(14.dp)).padding(horizontal=12.dp,vertical=8.dp),
  verticalArrangement=Arrangement.spacedBy(3.dp)) {
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
   if(showSpeed) Column(Modifier.weight(1f)) {
    Text(stringResource(R.string.instrument_speed),color=muted,style=MaterialTheme.typography.labelSmall,maxLines=1)
    Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
     Text(speed?.toString()?:"—",color=ink,style=TextStyle(fontSize=32.sp,lineHeight=36.sp,fontWeight=FontWeight.SemiBold,fontFeatureSettings="tnum"),maxLines=1)
     Text("km/h",color=muted,style=MaterialTheme.typography.labelSmall,modifier=Modifier.padding(bottom=5.dp),maxLines=1)
    }
    Text(stringResource(if(!gpsEnabled)R.string.gps_off else if(speed==null)R.string.speed_unavailable else R.string.speed_gps_estimate),color=if(speed==null)muted else accent,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
   }
   if(showSpeed&&showRpm)Box(Modifier.width(1.dp).height(48.dp).background(muted.copy(alpha=0.25f)))
   if(showRpm) Column(Modifier.weight(1f)) {
    Text(stringResource(R.string.instrument_rpm),color=muted,style=MaterialTheme.typography.labelSmall,maxLines=1)
    Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
     Text("—",color=ink,style=TextStyle(fontSize=32.sp,lineHeight=36.sp,fontWeight=FontWeight.SemiBold,fontFeatureSettings="tnum"),maxLines=1)
     Text("rpm",color=muted,style=MaterialTheme.typography.labelSmall,modifier=Modifier.padding(bottom=5.dp))
    }
    Text(stringResource(R.string.rpm_unavailable),color=muted,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
   }
  }
  if(showRpm) {
   // All segments inactive: no invented RPM, scale or redline.
   Canvas(Modifier.fillMaxWidth().height(8.dp)){
    val count=32
    val cell=size.width/count
    val w=(cell*0.62f).coerceAtLeast(0.5f)
    for(i in 0 until count){
     drawRoundRect(muted.copy(alpha=0.23f),topLeft=Offset(i*cell,0f),size=Size(w,size.height),cornerRadius=CornerRadius(1.5.dp.toPx()))
    }
   }
  }
 }
}
