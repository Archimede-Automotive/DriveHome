package com.archimede.drivehome

/** Keep the map readable; use scroll fallback rather than clipping controls on short windows. */
internal object HomeLayoutPolicy {
 fun minimumMap(instruments:Boolean,hasDestination:Boolean):Int =
  300+(if(instruments)80 else 0)+(if(hasDestination)112 else 0)
 fun fixedPortrait(heightDp:Float,fontScale:Float,instruments:Boolean,hasDestination:Boolean,media:Boolean,actions:Boolean,favorites:Boolean):Boolean {
  val extra=(if(media)112 else 0)+(if(actions)80 else 0)+(if(favorites)76 else 0)+24
  val needed=(minimumMap(instruments,hasDestination)+extra)*fontScale.coerceAtLeast(1f)
  return heightDp>=needed
 }
}
