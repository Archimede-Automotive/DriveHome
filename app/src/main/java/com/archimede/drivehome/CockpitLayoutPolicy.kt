package com.archimede.drivehome

/** Automatic fill or explicit widget height; provider minimum always respected. */
internal object CockpitLayoutPolicy {
 /** Allocate the visible dashboard, not hidden panels. Keep scroll as the small-screen fallback. */
 fun gaugeHeight(height:Int,media:Boolean,favorites:Boolean,widget:Boolean,wide:Boolean,fontScale:Float):Int {
  val h=height.coerceAtLeast(0)
  if(wide)return (h*0.34f).toInt().coerceIn(96,200)
  val scale=fontScale.coerceIn(1f,2f)
  val reserved=((230+(if(media)112 else 0)+(if(favorites)130 else 0)+(if(widget)190 else 0))*scale).toInt()
  // When both lower panels are visible, return recovered header height to the favorite row,
  // not to an oversized gauge. Small devices retain the scroll fallback.
  val ceiling=if(media&&favorites&&!widget)160 else if(favorites&&!widget)220 else 340
  val floor=if(media&&favorites&&!widget&&h in 400..600&&scale<=1.15f)116 else 132
  return (h-reserved).coerceIn(floor,ceiling)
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
