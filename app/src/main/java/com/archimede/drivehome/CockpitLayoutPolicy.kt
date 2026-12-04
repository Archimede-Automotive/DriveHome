package com.archimede.drivehome

/** Automatic fill or explicit widget height; provider minimum always respected. */
internal object CockpitLayoutPolicy {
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
