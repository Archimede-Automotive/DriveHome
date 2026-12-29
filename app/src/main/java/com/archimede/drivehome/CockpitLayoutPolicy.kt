package com.archimede.drivehome

/** Automatic fill or explicit widget height; provider minimum always respected. */
internal object CockpitLayoutPolicy {
 // Combine the ODO label and shortcut row only at wide, height-constrained normal font sizes.
 fun compactWideHome(width:Float,height:Float,fontScale:Float,landscape:Boolean)=!landscape&&width>=600f&&height<650f&&fontScale<=1.15f
 // ScrollState uses MAX_VALUE until its first real measurement.
 fun homeCanScroll(maxScrollPx:Int):Boolean=maxScrollPx in 1 until Int.MAX_VALUE
 // Reserve road-sign clearance even when no limit is displayed.
 private fun dialScale(fontScale:Float)=fontScale.coerceIn(1f,2f)
 private fun dialMinimum(fontScale:Float)=if(dialScale(fontScale)>1.15f)140f else 158f
 fun dialHeight(preferred:Float,fontScale:Float)=maxOf(preferred,dialMinimum(fontScale))*dialScale(fontScale)
 fun fitGaugeHeight(preferred:Float,budget:Float,reserved:Float,fontScale:Float):Float{
  val minimum=dialMinimum(fontScale)
  return minOf(maxOf(preferred,minimum),maxOf(minimum,(budget-reserved)/dialScale(fontScale)))
 }
 // Reclaim the former single-line status area and its padding, without stretching
 // the approved GT dial indefinitely or exceeding the actual measured viewport.
 fun fitHomeGaugeHeight(preferred:Float,budget:Float,fontScale:Float):Float=
  fitGaugeHeight((preferred+24f).coerceAtMost(if(preferred>320f)420f else 320f),budget,0f,fontScale)

 /** Allocate the visible dashboard, not hidden panels. Keep scroll as the small-screen fallback. */
 fun gaugeHeight(height:Int,media:Boolean,favorites:Boolean,widget:Boolean,wide:Boolean,fontScale:Float,width:Float=360f):Int {
  val h=height.coerceAtLeast(0)
  val scale=fontScale.coerceIn(1f,2f)
  if(wide)return (h*.42f).toInt().coerceIn(112,250)
  // Reference gauge occupies ~43% of screen width in height. Preserve lower controls;
  // on constrained screens the body scrolls rather than flattening the instrument.
  val reserved=((150+(if(media)86 else 0)+(if(favorites)98 else 0)+(if(widget)190 else 0))*scale).toInt()
  // Keep the approved full-panel proportions, but reclaim space when panels are hidden.
  val floor=if(scale>1.15f)132 else 150
  val ratio=when {
   !media&&!favorites -> .66f
   !favorites -> .59f
   !media -> .56f
   else -> .49f
  }
  val target=(width*ratio).toInt().coerceIn(floor,if(width>=600f)400 else 320)
  // Portrait Home measures all controls before fitting the gauge. In the compact wide
  // layout the old fixed reserve double-counts the ODO row that shares the shortcut row.
  // Use the responsive target; fitHomeGaugeHeight still clamps to measured available space.
  if(h>=500 && compactWideHome(width,h.toFloat(),fontScale,wide))return target
  return (h-reserved).coerceIn(floor,target)
 }

 fun widgetHeight(height:Int,width:Float,fontScale:Float,minWidget:Int,preferred:Int,media:Boolean,favorites:Boolean,wide:Boolean,automatic:Boolean):Int{
  val floor=minWidget.coerceIn(160,800)
  val manual=maxOf(floor,preferred.coerceIn(160,400))
  if(!automatic)return manual
  val mediaHeight=if(media)if(width>=320f&&fontScale<=1.15f)68 else 122 else 0
  val fixed=114+48+48+30+(if(wide)0 else mediaHeight+(if(favorites)76 else 0))
  val remaining=height-(fixed*fontScale.coerceAtLeast(1f)).toInt()
  return if(remaining>=floor)remaining.coerceIn(floor,800)else manual
 }
}

/** Inner header width after page and card padding. Accessibility fallback only. */
internal object TravelHeaderPolicy {
 fun threeColumns(innerWidthDp:Float,fontScale:Float):Boolean = innerWidthDp.isFinite()&&fontScale.isFinite()&&fontScale>0f&&innerWidthDp>=290f*fontScale.coerceAtLeast(1f)
}
