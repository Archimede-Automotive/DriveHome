package com.archimede.drivehome

/** Keep search mounted while IME resizes the window. Reserve space for real controls;
 * if the provider minimum cannot fit, use the preferred scroll height instead.
 */
internal object CockpitLayoutPolicy {
 fun widgetHeight(height:Int,width:Float,fontScale:Float,minWidget:Int,preferred:Int,media:Boolean,actions:Boolean,favorites:Boolean,wide:Boolean,warning:Boolean):Int{
  val floor=minWidget.coerceIn(160,800)
  val mediaHeight=if(media)if(width>=320f&&fontScale<=1.15f)68 else 122 else 0
  val fixed=52+48+54+48+56+36+(if(warning)44 else 0)+(if(wide)0 else mediaHeight+(if(actions)54 else 0)+(if(favorites)76 else 0))
  val remaining=height-(fixed*fontScale.coerceAtLeast(1f)).toInt()
  return if(remaining>=floor)remaining.coerceIn(floor,800)else maxOf(floor,preferred.coerceIn(160,400))
 }
}
