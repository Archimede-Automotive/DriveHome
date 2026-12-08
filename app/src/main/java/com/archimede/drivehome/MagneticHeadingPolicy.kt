package com.archimede.drivehome

import kotlin.math.atan2
import kotlin.math.hypot

/** Magnetic north, device orientation only; never supplied to road matching. */
internal data class MagneticHeading(val degrees:Double,val elapsedMs:Long){
 fun fresh(now:Long)=now-elapsedMs in 0L..3500L
}
internal object MagneticHeadingPolicy {
 fun degrees(east:Double,north:Double):Double?{
  if(!east.isFinite()||!north.isFinite()||hypot(east,north)<0.5)return null
  return (Math.toDegrees(atan2(east,north))+360.0)%360.0
 }
 /** World projection of display top. If almost vertical, use display back. */
 fun fromMatrix(m:FloatArray,rotation:Int):Double?{
  if(m.size!=9||m.any{!it.isFinite()})return null
  val (east,north)=when(rotation){
   0->m[1] to m[4]
   1->-m[0] to -m[3]
   2->-m[1] to -m[4]
   3->m[0] to m[3]
   else->return null
  }
  return degrees(east.toDouble(),north.toDouble())?:degrees(-m[2].toDouble(),-m[5].toDouble())
 }
}
