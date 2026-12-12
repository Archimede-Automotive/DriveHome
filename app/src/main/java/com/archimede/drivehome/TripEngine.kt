package com.archimede.drivehome

import kotlin.math.floor
import kotlin.math.roundToInt

/** No coordinate, wall-clock timestamp, identifier, storage or network in this model. */
internal data class TripFix(
 val elapsedMs:Long,val accuracyM:Double,val speedMps:Double?,val speedAccuracyMps:Double?,
 val bearingDeg:Double?,val bearingAccuracyDeg:Double?
)
internal data class TripTotals(val metres:Double=0.0,val measuredMs:Long=0L){
 val meanKmh:Double? get()=if(measuredMs>0)metres*3600.0/measuredMs else null
}
internal data class TripHeading(val degrees:Double,val elapsedMs:Long)
internal data class TripReading(val a:TripTotals=TripTotals(),val b:TripTotals=TripTotals(),val heading:TripHeading?=null,val odoMetres:Double?=null){
 fun headingAt(now:Long)=heading?.takeIf{now-it.elapsedMs in 0L..TripEngine.MAX_GAP_MS}
}
internal class TripEngine(initial:TripReading=TripReading()){
 companion object { const val MAX_GAP_MS=3500L }
 private data class Motion(val elapsedMs:Long,val speed:Double)
 private var previous:Motion?=null
 private var state=initial.copy(heading=null)
 fun reading()=state
 fun calibrateOdometer(km:Long):TripReading{
  require(km in 0L..2_000_000L)
  previous=null;state=state.copy(odoMetres=km*1000.0,heading=null);return state
 }
 /** Keep totals, never bridge a lifecycle, invalid-fix or provider gap. */
 fun disconnect():TripReading{previous=null;state=state.copy(heading=null);return state}
 fun reset(which:Int):TripReading{
  require(which in 0..1)
  // Drop the pending interval rather than count any pre-reset distance in a reset counter.
  previous=null
  state=if(which==0)state.copy(a=TripTotals())else state.copy(b=TripTotals())
  return state
 }
 fun accept(f:TripFix,now:Long):TripReading{
  val speed=f.speedMps
  val speedAccuracy=f.speedAccuracyMps
  if(f.elapsedMs<=0||now-f.elapsedMs !in 0L..MAX_GAP_MS||!f.accuracyM.isFinite()||f.accuracyM !in 0.1..25.0||
     speed==null||!speed.isFinite()||speed !in 0.0..85.0||speedAccuracy==null||!speedAccuracy.isFinite()||speedAccuracy !in 0.0..2.0)return disconnect()
  val last=previous
  if(last!=null&&f.elapsedMs<=last.elapsedMs)return disconnect()
  val moving=if(speed>=0.8 && speed>speedAccuracy)speed else 0.0
  previous=Motion(f.elapsedMs,moving)
  val heading=f.bearingDeg
  val headingAcc=f.bearingAccuracyDeg
  val direction=if(speed>=3.0&&speed>speedAccuracy&&heading!=null&&heading.isFinite()&&heading in 0.0..360.0&&headingAcc!=null&&headingAcc.isFinite()&&headingAcc in 0.0..35.0)TripHeading(heading%360.0,f.elapsedMs)else null
  state=state.copy(heading=direction)
  if(last!=null){
   val dt=f.elapsedMs-last.elapsedMs
   if(dt in 1L..MAX_GAP_MS){
    val distance=(last.speed+moving)*0.5*dt/1000.0
    fun add(t:TripTotals)=TripTotals(t.metres+distance,t.measuredMs+dt)
    state=state.copy(a=add(state.a),b=add(state.b),odoMetres=state.odoMetres?.let{it+distance})
   }
  }
  return state
 }
}
internal fun headingSector(degrees:Double):Int{
 require(degrees.isFinite()&&degrees in 0.0..360.0)
 return floor((degrees+22.5)/45.0).toInt()%8
}
internal fun roundedHeading(degrees:Double)=degrees.roundToInt()%360
