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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

private val DoorAlert=Color(0xFFFF5151)
private val DoorBlue=Color(0xFF16395F)
private val DoorGap=Color(0xFF101820)

/** Schematic open-panel silhouettes aligned to the original blue top-down Fiesta.
 *  The geometry identifies the closure, not a measured angle. All six can coexist.
 *  Photo-realistic 3/4 opening assets need separate visual approval. */
@Composable internal fun TopDownCarView(snapshot:DoorSnapshot,modifier:Modifier=Modifier){
    Box(modifier.aspectRatio(.75f).testTag("fiesta_top_down")){
        Image(painterResource(R.drawable.fiesta_top_blue),"Fiesta vista dall'alto",
            Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
        Canvas(Modifier.fillMaxSize()){
            val w=minOf(size.width,size.height*.75f)
            val h=w/.75f
            val ox=(size.width-w)/2f
            val oy=(size.height-h)/2f
            fun path(points:List<Pair<Float,Float>>)=Path().apply{
                points.forEachIndexed{i,(x,y)->if(i==0)moveTo(ox+x*w,oy+y*h)else lineTo(ox+x*w,oy+y*h)}
                close()
            }
            fun panel(gap:List<Pair<Float,Float>>,opened:List<Pair<Float,Float>>){
                drawPath(path(gap),DoorGap)
                drawPath(path(opened),DoorBlue)
                drawPath(path(opened),DoorAlert,style=Stroke(2.dp.toPx()))
            }
            fun side(left:Boolean,front:Boolean){
                fun mirror(points:List<Pair<Float,Float>>)=points.map{(x,y)->(if(left)x else 1f-x) to y}
                val top=if(front).36f else .55f
                val bottom=if(front).55f else .75f
                panel(mirror(listOf(.245f to top,.315f to (top+.035f),.325f to bottom,.245f to bottom)),
                    mirror(listOf(.245f to top,.19f to (top+.025f),.075f to (bottom-.045f),.13f to bottom,.245f to (top+.035f))))
            }
            snapshot.opened.forEach{door->when(door){
                FiestaDoor.FRONT_LEFT->side(true,true)
                FiestaDoor.FRONT_RIGHT->side(false,true)
                FiestaDoor.REAR_LEFT->side(true,false)
                FiestaDoor.REAR_RIGHT->side(false,false)
                FiestaDoor.HOOD->panel(listOf(.29f to .10f,.71f to .10f,.70f to .25f,.30f to .25f),
                    listOf(.29f to .245f,.34f to .045f,.66f to .045f,.71f to .245f))
                FiestaDoor.HATCH->panel(listOf(.30f to .78f,.70f to .78f,.72f to .91f,.28f to .91f),
                    listOf(.30f to .80f,.70f to .80f,.67f to .97f,.33f to .97f))
            }}
        }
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
    opened.isNotEmpty() && (source==DoorSource.SIMULATION||
        (source==DoorSource.AUTHENTICATED_DRIVECAN&&realAlertsSafe))

@Composable internal fun DoorAjarPopup(snapshot:DoorSnapshot){
    if(!snapshot.showAjarPopup())return
    val scheme=MaterialTheme.colorScheme
    Popup(alignment=Alignment.Center,
        properties=PopupProperties(focusable=false,dismissOnBackPress=false,dismissOnClickOutside=false)){
        Surface(modifier=Modifier.widthIn(max=480.dp).padding(horizontal=16.dp).testTag("door_ajar_popup"),
            color=scheme.surface,contentColor=scheme.onSurface,shape=RoundedCornerShape(20.dp),
            border=androidx.compose.foundation.BorderStroke(1.dp,scheme.outline),shadowElevation=12.dp){
            Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(14.dp)){
                TopDownCarView(snapshot,Modifier.width(136.dp))
                Column(Modifier.widthIn(max=260.dp).weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Text(if(snapshot.source==DoorSource.SIMULATION)"SIMULAZIONE" else "ATTENZIONE",
                        color=scheme.primary,fontSize=12.sp,fontWeight=FontWeight.Bold)
                    Text(if(snapshot.opened.size==1)"Apertura rilevata" else "Aperture rilevate",
                        fontSize=18.sp,fontWeight=FontWeight.SemiBold)
                    snapshot.opened.forEach{door->
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            Canvas(Modifier.size(8.dp)){drawCircle(DoorAlert)}
                            Text(door.label+if(door==FiestaDoor.HATCH||door==FiestaDoor.HOOD)" aperto" else " aperta",
                                fontSize=15.sp,fontWeight=FontWeight.Medium,
                                modifier=Modifier.testTag("door_alert_"+door.name.lowercase()))
                        }
                    }
                    if(snapshot.hasUnknown)Text("Altri stati non disponibili",fontSize=12.sp,color=scheme.onSurfaceVariant)
                }
            }
        }
    }
}
