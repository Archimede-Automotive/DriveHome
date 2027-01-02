package com.archimede.drivehome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

internal val premiumDoors=FiestaDoor.entries.filter{it!=FiestaDoor.HOOD}
internal fun DoorSnapshot.premiumOpen()=premiumDoors.filter{it in opened}
internal fun premiumDoorResource(door:FiestaDoor):Int=when(door){
 FiestaDoor.FRONT_LEFT->R.drawable.popup_anteriore_sx
 FiestaDoor.FRONT_RIGHT->R.drawable.popup_anteriore_dx
 FiestaDoor.REAR_LEFT->R.drawable.popup_posteriore_sx
 FiestaDoor.REAR_RIGHT->R.drawable.popup_posteriore_dx
 FiestaDoor.HATCH->R.drawable.popup_bagagliaio
 FiestaDoor.HOOD->error("Hood not rendered")
}
/** Original PNGs; combined states copy aligned photographic regions, not opaque cards. */
@Composable internal fun TopDownCarView(snapshot:DoorSnapshot,modifier:Modifier=Modifier){
 val doors=snapshot.premiumOpen()
 if(doors.isEmpty())return
 val description=doors.joinToString(", "){it.label}+if(snapshot.hasUnknown)"; altri stati non disponibili" else ""
 if(doors.size==1){
  Image(painterResource(premiumDoorResource(doors.single())),description,modifier.aspectRatio(475f/435f).testTag("fiesta_top_down"),contentScale=ContentScale.Fit)
  return
 }
 val fl=ImageBitmap.imageResource(R.drawable.popup_anteriore_sx)
 val fr=ImageBitmap.imageResource(R.drawable.popup_anteriore_dx)
 val rl=ImageBitmap.imageResource(R.drawable.popup_posteriore_sx)
 val rr=ImageBitmap.imageResource(R.drawable.popup_posteriore_dx)
 val hatch=ImageBitmap.imageResource(R.drawable.popup_bagagliaio)
 Canvas(modifier.aspectRatio(475f/435f).testTag("fiesta_top_down").semantics{contentDescription=description}){
  val scale=minOf(size.width/475f,size.height/435f)
  val ox=(size.width-475*scale)/2;val oy=(size.height-435*scale)/2
  fun region(bitmap:ImageBitmap,shift:Int,x:Int,y:Int,w:Int,h:Int){
   val l=(ox+x*scale).roundToInt();val t=(oy+y*scale).roundToInt()
   val r=(ox+(x+w)*scale).roundToInt();val b=(oy+(y+h)*scale).roundToInt()
   drawImage(bitmap,srcOffset=IntOffset(x-shift,y),srcSize=IntSize(w,h),dstOffset=IntOffset(l,t),dstSize=IntSize((r-l).coerceAtLeast(1),(b-t).coerceAtLeast(1)))
  }
  region(fl,0,0,0,475,435)
  if(FiestaDoor.FRONT_LEFT !in doors)region(fr,25,48,70,139,145)
  if(FiestaDoor.FRONT_RIGHT in doors)region(fr,25,316,70,142,145)
  if(FiestaDoor.HATCH in doors)region(hatch,12,145,250,230,174)
  if(FiestaDoor.REAR_LEFT in doors)region(rl,20,45,208,126,126)
  if(FiestaDoor.REAR_RIGHT in doors)region(rr,15,330,208,130,126)
 }
}
/** Normal dashboard vehicle artwork: no second warning panel or red border. */
@Composable internal fun FiestaDoorOverlay(snapshot:DoorSnapshot,modifier:Modifier=Modifier){
    val accent=MaterialTheme.colorScheme.primary
    Column(modifier.padding(4.dp).testTag("fiesta_vehicle_card"),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
        Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){
            Canvas(Modifier.fillMaxSize()){
                drawOval(accent.copy(alpha=.28f),Offset(size.width*.10f,size.height*.72f),
                    Size(size.width*.8f,size.height*.20f),style=Stroke(2.dp.toPx()))
            }
            Image(painterResource(R.drawable.fiesta_3d_blue),"Fiesta blu metallizzato",
                Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
        }
        // While an opening is present, only the centered popup represents the event.
        // An unvalidated real source must not silently report all closures safe.
        if(snapshot.opened.isEmpty())Text(if(snapshot.allClosed && snapshot.source==DoorSource.SIMULATION)
            "Porte chiuse" else "Stato porte non disponibile",
            fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        else if(snapshot.source!=DoorSource.SIMULATION)Text("Stato porte non disponibile",
            fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Local, explicitly labelled simulation is available at rest. A real alert additionally
 * requires a separately validated safety signal (reverse camera/dashcam have priority).
 * No real-safety signal is wired in this candidate; fail closed, never fake one. */
internal fun DoorSnapshot.showAjarPopup(realAlertsSafe:Boolean=false):Boolean=
    premiumOpen().isNotEmpty() && (source==DoorSource.SIMULATION||
        (source==DoorSource.AUTHENTICATED_DRIVECAN&&realAlertsSafe))

@Composable internal fun DoorAjarPopup(snapshot:DoorSnapshot){
 if(!snapshot.showAjarPopup())return
 val scheme=MaterialTheme.colorScheme
 val maxWidth=minOf(480,((androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp-96).coerceAtLeast(120)*475/435)).dp
 Popup(alignment=Alignment.Center,properties=PopupProperties(focusable=false,dismissOnBackPress=false,dismissOnClickOutside=false)){
  Surface(modifier=Modifier.widthIn(max=maxWidth).padding(horizontal=16.dp).testTag("door_ajar_popup"),
   color=scheme.surface.copy(alpha=.88f),contentColor=scheme.onSurface,shape=RoundedCornerShape(16.dp),
   shadowElevation=6.dp){
   Column(Modifier.padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally){
    if(snapshot.source==DoorSource.SIMULATION)Text("SIMULAZIONE",color=scheme.primary,fontSize=16.sp,fontWeight=FontWeight.Bold,modifier=Modifier.testTag("v6_popup_simulation_title"))
    TopDownCarView(snapshot,Modifier.fillMaxWidth().onSizeChanged{if(BuildConfig.DEBUG)android.util.Log.i("DriveHomePopup","imagePx="+it.width+"x"+it.height+" openings="+snapshot.premiumOpen().size)})
   }
  }
 }
}
