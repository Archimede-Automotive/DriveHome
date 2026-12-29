package com.archimede.drivehome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** Three red GT slashes, geometric rather than text glyphs. */
@Composable internal fun GtSlashMark(modifier:Modifier=Modifier){
 val red=MaterialTheme.colorScheme.primary
 Canvas(modifier){
  val w=size.width;val h=size.height
  for(i in 0..2){
   val x=w*i*.29f
   val p=Path().apply{moveTo(x,h);lineTo(x+w*.23f,0f);lineTo(x+w*.40f,0f);lineTo(x+w*.17f,h);close()}
   drawPath(p,Brush.linearGradient(listOf(red,red.copy(alpha=.65f)),start=Offset(x,0f),end=Offset(x+w*.25f,h)))
  }
 }
}
@Composable private fun GtObdIcon(temperature:Boolean,modifier:Modifier=Modifier){
 val red=MaterialTheme.colorScheme.primary
 Canvas(modifier){
  val w=size.width;val h=size.height;val stroke=1.5.dp.toPx()
  if(temperature){
   val p=Path().apply{moveTo(w*.37f,h*.63f);lineTo(w*.37f,h*.16f);quadraticBezierTo(w*.5f,-h*.02f,w*.63f,h*.16f);lineTo(w*.63f,h*.63f)}
   drawPath(p,red,style=Stroke(stroke,cap=StrokeCap.Round))
   drawCircle(red,w*.25f,Offset(w*.5f,h*.72f),style=Stroke(stroke))
   drawLine(red,Offset(w*.5f,h*.25f),Offset(w*.5f,h*.73f),stroke,StrokeCap.Round)
  }else{
   drawRect(red,Offset(w*.09f,h*.27f),Size(w*.82f,h*.58f),style=Stroke(stroke))
   for(x in listOf(.25f,.75f))drawLine(red,Offset(w*x,h*.27f),Offset(w*x,h*.14f),stroke)
   drawLine(red,Offset(w*.22f,h*.56f),Offset(w*.42f,h*.56f),stroke)
   drawLine(red,Offset(w*.60f,h*.56f),Offset(w*.80f,h*.56f),stroke)
   drawLine(red,Offset(w*.70f,h*.44f),Offset(w*.70f,h*.68f),stroke)
  }
 }
}
/** Visual shell only. Do not display a connected state or readings without a real approved OBD source. */
@Composable internal fun GtHybridPanel(modifier:Modifier=Modifier){
 val scheme=MaterialTheme.colorScheme
 val dark=scheme.background.red<.5f
 val shape=RoundedCornerShape(10.dp)
 Column(modifier.testTag("hybrid_zone").heightIn(min=112.dp).background(scheme.background,shape).border(1.dp,scheme.primary.copy(alpha=.85f),shape).padding(horizontal=4.dp,vertical=3.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
  Text(stringResource(R.string.gt_obd_unavailable),fontSize=9.sp,lineHeight=11.sp,color=scheme.onSurfaceVariant,textAlign=TextAlign.Center,maxLines=2)
  Box(Modifier.fillMaxWidth().height(52.dp),contentAlignment=Alignment.Center){
   Canvas(Modifier.matchParentSize()){
    val inset=4.dp.toPx()
    val radius=GtDialPolicy.rpmRadius(size.width,size.height,inset)
    if(radius<=0f)return@Canvas
    val top=Offset(size.width*.5f-radius,inset)
    val oval=Size(radius*2,radius*2)
    if(dark)for(i in 3 downTo 1)drawArc(scheme.primary.copy(alpha=.04f*i),180f,180f,false,top,oval,style=Stroke((i*2).dp.toPx()))
    // Neutral ticks, no active arc or fictitious RPM.
    drawArc(scheme.primary.copy(alpha=.55f),180f,180f,false,top,oval,style=Stroke(1.4.dp.toPx()))
    val c=Offset(size.width*.5f,top.y+radius)
    for(i in 0..14){
     val a=(180+i*180.0/14)*Math.PI/180
     fun pt(f:Float)=Offset(c.x+(cos(a)*radius*f).toFloat(),c.y+(sin(a)*radius*f).toFloat())
     drawLine(scheme.onSurfaceVariant.copy(alpha=.6f),pt(.95f),pt(if(i%2==0).80f else .88f),1.dp.toPx())
    }
   }
   Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.padding(top=10.dp)){
    Text("—",fontSize=22.sp,lineHeight=23.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black,maxLines=1)
    Text("RPM",fontSize=9.sp,lineHeight=10.sp,color=scheme.onSurfaceVariant,fontWeight=FontWeight.Bold)
   }
  }
  HorizontalDivider(color=scheme.primary.copy(alpha=.6f))
  Row(Modifier.fillMaxWidth().padding(top=2.dp),verticalAlignment=Alignment.CenterVertically){
   Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)){
     GtObdIcon(true,Modifier.size(12.dp))
     Text("— °C",fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=1)
    }
    Text(stringResource(R.string.gt_obd_motor),fontSize=8.sp,lineHeight=10.sp,maxLines=1,color=scheme.onSurfaceVariant)
   }
   Box(Modifier.width(1.dp).height(22.dp).background(scheme.primary.copy(alpha=.5f)))
   Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)){
     GtObdIcon(false,Modifier.size(12.dp))
     Text("— V",fontSize=11.sp,fontWeight=FontWeight.Bold,maxLines=1)
    }
    Text(stringResource(R.string.gt_obd_voltage),fontSize=8.sp,lineHeight=10.sp,maxLines=1,color=scheme.onSurfaceVariant)
   }
  }
 }
}

/** Real GPS speed, bounded dial scale, confirmed limit only. Decorative rings are not readings. */
@Composable internal fun GtSpeedDial(speed:Int?,limit:Int?,preferredHeight:Dp,dark:Boolean,approximate:Boolean=false){
 val scheme=MaterialTheme.colorScheme
 val red=scheme.primary
 val fontScale=LocalDensity.current.fontScale.coerceIn(1f,2f)
 val h=CockpitLayoutPolicy.dialHeight(preferredHeight.value,fontScale).dp
 val speedFont=(h.value*(if(limit!=null).36f else .43f)/fontScale).coerceIn(48f,108f).sp
 Box(Modifier.fillMaxWidth().height(h).testTag("gt_speed_dial")){
  Canvas(Modifier.matchParentSize()){
   val w=size.width;val height=size.height
   val cx=w*.5f
   val r=GtDialPolicy.radius(w/density,height/density)*density
   val rx=r;val ry=r
   val cy=r+4.dp.toPx()
   val top=Offset(cx-rx,cy-ry)
   val oval=Size(rx*2,ry*2)
   val start=GtDialPolicy.START;val sweep=GtDialPolicy.SWEEP
   fun point(degrees:Float,f:Float):Offset{
    val a=degrees*Math.PI/180
    return Offset(cx+(cos(a)*rx*f).toFloat(),cy+(sin(a)*ry*f).toFloat())
   }
   val face=if(dark)Color(0xFF08090C)else Color(0xFFF3F4F7)
   drawArc(Brush.radialGradient(if(dark)listOf(Color(0xFF15161A),face,Color.Black)else listOf(Color.White,face),center=Offset(cx,cy),radius=r),start,sweep,true,top,oval)
   if(dark){
    val cell=7.dp.toPx()
    for(ix in 0..((w/(cell*1.5f)).toInt()+1))for(iy in 0..((height/(cell*1.73f)).toInt()+1)){
     val x=ix*cell*1.5f;val y=iy*cell*1.73f+(if(ix%2==0)0f else cell*.865f)
     if(y<=height){
      val p=Path().apply{
       for(k in 0..5){
        val a=k*Math.PI/3
        val px=x+(cos(a)*cell*.92f).toFloat();val py=y+(sin(a)*cell*.92f).toFloat()
        if(k==0)moveTo(px,py)else lineTo(px,py)
       };close()
      }
      val dist=kotlin.math.sqrt((x-cx)*(x-cx)+(y-cy)*(y-cy))
      val wing=dist>r*.99f&& (x<w*.22f||x>w*.78f)
      val inside=dist<r*.93f
      if(wing||inside){
       val intensity=if(wing)(.12f+.42f*(1f-kotlin.math.abs(y-height*.46f)/height).coerceIn(0f,1f))else .09f
       drawPath(p,if(wing)Color(0xFF220009).copy(alpha=.68f)else Color(0xFF101115))
       drawPath(p,if(wing)red.copy(alpha=intensity)else Color(0xFF777981).copy(alpha=.16f),style=Stroke(.65.dp.toPx()))
      }
     }
    }
    val wings=Path().apply{
     moveTo(0f,height*.19f);quadraticBezierTo(w*.13f,height*.09f,w*.27f,height*.02f)
     moveTo(w,height*.19f);quadraticBezierTo(w*.87f,height*.09f,w*.73f,height*.02f)
    }
    for(i in 4 downTo 1)drawPath(wings,red.copy(alpha=.03f*i),style=Stroke((i*3).dp.toPx()))
    drawPath(wings,red.copy(alpha=.80f),style=Stroke(1.6.dp.toPx()))
   }
   drawArc(if(dark)Color(0xFF222329)else Color(0xFF757984),start,sweep,false,top,oval,style=Stroke(9.dp.toPx()))
   drawArc(Brush.linearGradient(if(dark)listOf(Color.White,Color(0xFF6D7079),Color(0xFFE4E6EB),Color(0xFF313239))else listOf(Color(0xFF747984),Color.White,Color(0xFF81858D)),start=Offset(0f,0f),end=Offset(w,height)),start,sweep,false,top,oval,style=Stroke(6.dp.toPx()))
   drawArc(Color.White.copy(alpha=if(dark).66f else .85f),start,sweep,false,top,oval,style=Stroke(.8.dp.toPx()))
   val innerTop=Offset(cx-rx*.93f,cy-ry*.93f);val inner=Size(rx*1.86f,ry*1.86f)
   if(dark)for(i in 4 downTo 1)drawArc(red.copy(alpha=.04f*i),start,sweep,false,innerTop,inner,style=Stroke((i*2).dp.toPx()))
   drawArc(red.copy(alpha=.52f),start,sweep,false,innerTop,inner,style=Stroke(1.5.dp.toPx()))
   val active=GtDialPolicy.fraction(speed)*sweep
   if(speed!=null&&active>0f){
    if(dark)for(i in 3 downTo 1)drawArc(red.copy(alpha=.08f*i),start,active,false,innerTop,inner,style=Stroke((i*3).dp.toPx()))
    drawArc(red,start,active,false,innerTop,inner,style=Stroke(2.4.dp.toPx(),cap=StrokeCap.Round))
    drawLine(red,point(start+active,.75f),point(start+active,.94f),2.dp.toPx(),StrokeCap.Round)
   }
   val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
    color=scheme.onSurface.toArgb()
    textSize=(r/density*.070f).coerceIn(9f,15f).sp.toPx()
    typeface=android.graphics.Typeface.create("sans-serif-condensed",android.graphics.Typeface.BOLD_ITALIC)
    textAlign=android.graphics.Paint.Align.CENTER
   }
   for(i in 0..44){
    val a=start+sweep*i/44f
    val major=i%4==0
    drawLine(scheme.onSurfaceVariant.copy(alpha=if(major)1f else .7f),point(a,.90f),point(a,if(major).81f else .86f),(if(major)1.3f else .6f).dp.toPx())
    if(major){
     val p=point(a,.77f)
     drawContext.canvas.nativeCanvas.drawText((i*5).toString(),p.x,p.y-(paint.ascent()+paint.descent())/2,paint)
    }
   }
  }
  Column(Modifier.align(Alignment.TopCenter).padding(top=h*.25f),horizontalAlignment=Alignment.CenterHorizontally){
   Text("GPS",fontSize=12.sp,lineHeight=13.sp,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black,color=scheme.onSurfaceVariant)
   Text(speed?.toString()?:"—",fontSize=speedFont,lineHeight=speedFont,fontStyle=FontStyle.Italic,fontWeight=FontWeight.Black,maxLines=1,color=if(speed!=null&&limit!=null&&speed>limit)red else scheme.onSurface)
   Text("km/h",fontSize=13.sp,lineHeight=14.sp,fontStyle=FontStyle.Italic,color=scheme.onSurfaceVariant,fontWeight=FontWeight.Bold)
  }
  if(limit!=null){
   val label=stringResource(R.string.road_limit_value,limit)
   Box(Modifier.align(Alignment.BottomCenter).size(33.dp).background(Color.White,CircleShape).border(4.dp,Color(0xFFD82335),CircleShape).semantics{contentDescription=label},contentAlignment=Alignment.Center){
    Text((if(approximate)"≈" else "")+limit.toString(),fontSize=if(approximate)11.sp else if(limit>=100)15.sp else 18.sp,lineHeight=19.sp,fontWeight=FontWeight.Black,color=Color(0xFF151515),maxLines=1)
   }
  }
 }
}

@Composable internal fun GtNavigateShell(content:@Composable ColumnScope.()->Unit){
 val scheme=MaterialTheme.colorScheme
 val dark=scheme.background.red<.5f
 BoxWithConstraints(Modifier.fillMaxWidth()){
  val sideInset=(maxWidth*.16f).coerceAtLeast(32.dp)
  Canvas(Modifier.matchParentSize()){
   val w=size.width;val h=size.height
   val frame=Path().apply{moveTo(w*.16f,2.dp.toPx());lineTo(w*.84f,2.dp.toPx());lineTo(w*.94f,h-2.dp.toPx());lineTo(w*.06f,h-2.dp.toPx());close()}
   drawPath(frame,Brush.verticalGradient(if(dark)listOf(Color(0xFF26070F),Color.Black,Color(0xFF120308))else listOf(Color.White,Color(0xFFF5DDE1))))
   if(dark)for(i in 4 downTo 1)drawPath(frame,scheme.primary.copy(alpha=.04f*i),style=Stroke((i*2).dp.toPx()))
   drawPath(frame,scheme.primary,style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
   for(side in 0..1){
    for(i in 0..2){
     val x=w*(.015f+i*.022f);val y=h*.42f
     fun px(v:Float)=if(side==0)v else w-v
     val slash=Path().apply{moveTo(px(x),y+h*.25f);lineTo(px(x+w*.025f),y);lineTo(px(x+w*.043f),y);lineTo(px(x+w*.018f),y+h*.25f);close()}
     drawPath(slash,scheme.primary.copy(alpha=.38f+i*.22f))
    }
   }
  }
  Column(Modifier.fillMaxWidth().padding(horizontal=sideInset),content=content)
 }
}
