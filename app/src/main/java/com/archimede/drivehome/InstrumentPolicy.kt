package com.archimede.drivehome

import kotlin.math.roundToInt

internal object InstrumentPolicy {
 const val SPEED_MAX_AGE_MS=3_000L
 // Only a fresh measured speed. No distance-derived or extrapolated speed.
 fun speedKmh(speedMps:Float?,ageMs:Long,speedAccuracyMps:Float?,cached:Boolean=false,mock:Boolean=false):Int? {
  if(cached||mock||ageMs !in 0L until SPEED_MAX_AGE_MS || speedMps==null ||
   !speedMps.isFinite() || speedMps<0f || speedMps>100f)return null
  if(speedAccuracyMps!=null && (!speedAccuracyMps.isFinite() || speedAccuracyMps<0f || speedAccuracyMps>2f))return null
  // Do not display low-speed noise indistinguishable from standstill at known uncertainty.
  if(speedMps<=1f && speedAccuracyMps!=null && speedMps<=speedAccuracyMps)return 0
  return (speedMps*3.6f).roundToInt()
 }
}
