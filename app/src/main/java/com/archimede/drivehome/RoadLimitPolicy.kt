package com.archimede.drivehome
import kotlin.math.*

internal data class LimitSegment(val ay:Int,val ax:Int,val by:Int,val bx:Int,val forward:Int,val backward:Int)
internal data class LimitFix(val lat:Double,val lon:Double,val accuracy:Float,val bearing:Float,val bearingAccuracy:Float,val speed:Float,val elapsedMs:Long)
internal enum class LimitStatus { WAIT_GPS, DIRECTION, STATIONARY, NO_ARCHIVE, EXPIRED, NO_ROAD, UNKNOWN, AMBIGUOUS, ERROR, SLOW, CONFIRMING, CONFIRMED }
internal data class LimitResult(val status:LimitStatus,val value:Int?=null)
/** Explicit car limits only. Unknown and conflicting roads still compete. */
internal object RoadLimitPolicy {
 const val CELL=5000
 const val MAX_AGE_MS=3500L
 const val MAX_DATA_AGE_MS=90L*24*60*60*1000
 const val MAX_ROWS=4096
 fun freshData(timestamp:Long,now:Long)=timestamp>0&&now>=timestamp&&now-timestamp<=MAX_DATA_AGE_MS
 fun usable(f:LimitFix,now:Long)=f.lat.isFinite()&&f.lon.isFinite()&&f.lat in -85.0..85.0&&f.lon in -180.0..180.0&&
  f.accuracy.isFinite()&&f.accuracy in 0.1f..12f&&f.bearing.isFinite()&&f.bearing in 0f..360f&&
  f.bearingAccuracy.isFinite()&&f.bearingAccuracy in 0f..25f&&f.speed.isFinite()&&f.speed>=3f&&
  f.elapsedMs>0&&now>=f.elapsedMs&&now-f.elapsedMs<=MAX_AGE_MS
 fun cell(value:Double)=floor(value*1_000_000/CELL).toInt()
 /** Brief display continuity for nearby, fresh, same-direction fixes while lookup is pending. */
 fun canHold(old:LimitFix,current:LimitFix,now:Long):Boolean{
  if(!usable(old,now)||!usable(current,now)||current.elapsedMs-old.elapsedMs !in 0L..1000L)return false
  val x=(current.lon-old.lon)*111195.0*cos(Math.toRadians(current.lat))
  val y=(current.lat-old.lat)*111195.0
  return hypot(x,y)<=8.0&&delta(current.bearing.toDouble(),old.bearing.toDouble())<=15
 }
 private fun delta(a:Double,b:Double)=abs(((a-b+540)%360)-180)
 fun match(f:LimitFix,now:Long,rows:List<LimitSegment>):Int?=diagnose(f,now,rows).value
 fun diagnose(f:LimitFix,now:Long,rows:List<LimitSegment>):LimitResult{
  if(!usable(f,now))return LimitResult(LimitStatus.WAIT_GPS)
  if(rows.size>MAX_ROWS)return LimitResult(LimitStatus.ERROR)
  val xScale=111195.0*cos(Math.toRadians(f.lat))
  val candidates=mutableListOf<Pair<Double,Int?>>()
  for(r in rows){
   val ax=(r.ax/1e6-f.lon)*xScale;val ay=(r.ay/1e6-f.lat)*111195
   val bx=(r.bx/1e6-f.lon)*xScale;val by=(r.by/1e6-f.lat)*111195
   val dx=bx-ax;val dy=by-ay;val len=dx*dx+dy*dy
   if(len<0.25)continue
   val t=(-(ax*dx+ay*dy)/len).coerceIn(0.0,1.0)
   val distance=hypot(ax+t*dx,ay+t*dy)
   if(distance>f.accuracy+8)continue
   val direction=(Math.toDegrees(atan2(dx,dy))+360)%360
   val a=delta(direction,f.bearing.toDouble());val b=delta((direction+180)%360,f.bearing.toDouble())
   val limit=when{a<=30->r.forward;b<=30->r.backward;distance<=f.accuracy+3->0;else->continue}
   candidates+=distance to limit.takeIf{it in 5..150}
  }
  val best=candidates.minOfOrNull{it.first}?:return LimitResult(LimitStatus.NO_ROAD)
  if(best>min(8.0,f.accuracy.toDouble()+2))return LimitResult(LimitStatus.NO_ROAD)
  val limits=candidates.filter{it.first<=best+max(5.0,f.accuracy.toDouble())}.map{it.second}.distinct()
  return when {
   limits.size!=1->LimitResult(LimitStatus.AMBIGUOUS)
   limits.first()==null->LimitResult(LimitStatus.UNKNOWN)
   else->LimitResult(LimitStatus.CONFIRMED,limits.first())
  }
 }
}
internal class LimitConfirmation {
 private var last:Int?=null
 private var time=0L
 fun reset(){last=null;time=0}
 fun accept(value:Int?,elapsedMs:Long):Int?{
  if(value==null){reset();return null}
  if(elapsedMs<=time)return null
  if(value==last&&elapsedMs-time<500L)return null
  val confirmed=value==last&&elapsedMs-time in 500L..RoadLimitPolicy.MAX_AGE_MS
  last=value;time=elapsedMs
  return value.takeIf{confirmed}
 }
}

/** All regions share a bounded candidate pool. Expired geometry remains an unknown competitor. */
internal class RegionalLimitRows {
 private val rows=linkedSetOf<LimitSegment>()
 private var count=0
 private var valid=true
 fun add(row:LimitSegment,fresh:Boolean):Boolean{
  if(!valid)return false
  if(++count>RoadLimitPolicy.MAX_ROWS||row.ay !in -85_000_000..85_000_000||row.by !in -85_000_000..85_000_000||
   row.ax !in -180_000_000..180_000_000||row.bx !in -180_000_000..180_000_000||
   row.forward !in 0..150||row.backward !in 0..150){valid=false;return false}
  rows.add(if(fresh)row else row.copy(forward=0,backward=0))
  return true
 }
 fun diagnose(f:LimitFix,now:Long):LimitResult=if(valid)RoadLimitPolicy.diagnose(f,now,rows.toList()) else LimitResult(LimitStatus.ERROR)
 fun match(f:LimitFix,now:Long):Int?=diagnose(f,now).value
}
