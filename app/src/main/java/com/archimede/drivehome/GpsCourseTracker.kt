package com.archimede.drivehome

/** Foreground GPS course, independent of Trip/ODO. Never infer north or retain stale heading. */
internal class GpsCourseTracker {
 private var previous:TripFix?=null
 fun clear(){previous=null}
 private fun usable(f:TripFix,now:Long):Boolean{
  val speed=f.speedMps ?: return false
  val bearing=f.bearingDeg ?: return false
  val sa=f.speedAccuracyMps
  val ba=f.bearingAccuracyDeg
  return f.elapsedMs>0 && now-f.elapsedMs in 0L until InstrumentPolicy.SPEED_MAX_AGE_MS &&
   f.accuracyM.isFinite() && f.accuracyM in 0.1..25.0 &&
   speed.isFinite() && speed in 3.0..85.0 &&
   (sa==null || (sa.isFinite() && sa in 0.0..2.0 && speed>sa)) &&
   bearing.isFinite() && bearing in 0.0..360.0 &&
   (ba==null || (ba.isFinite() && ba in 0.0..35.0))
 }
 fun accept(f:TripFix,now:Long):TripHeading?{
  if(!usable(f,now)){clear();return null}
  val last=previous
  previous=f
  val bearing=requireNotNull(f.bearingDeg)
  if(last!=null && f.elapsedMs<=last.elapsedMs){clear();return null}
  // A reported bearing accuracy is authoritative after policy checks. On older
  // receivers with no bearing accuracy, require two fresh consistent real courses.
  if(f.bearingAccuracyDeg==null || f.speedAccuracyMps==null){
   if(last==null || !usable(last,now) || f.elapsedMs-last.elapsedMs !in 1L..2500L)return null
   val delta=kotlin.math.abs((bearing-requireNotNull(last.bearingDeg)+540.0)%360.0-180.0)
   if(delta>25.0)return null
  }
  return TripHeading(bearing%360.0,f.elapsedMs)
 }
}
