package com.archimede.drivehome
import kotlin.math.*
internal data class HomeSharedLimit(val fix:LimitFix,val kmh:Int,val approximate:Boolean)
internal object HomeSharedLimitPolicy{
 fun create(f:LimitFix,kmh:Int,origin:String?):HomeSharedLimit?{
  if(kmh !in 5..150)return null
  return when(origin){
   "EXPLICIT_OSM"->HomeSharedLimit(f,kmh,false)
   "ENCODED_IMPLICIT","LEGACY_NUMERIC"->HomeSharedLimit(f,kmh,true)
   else->null
  }
 }
 fun current(s:HomeSharedLimit?,f:LimitFix?,now:Long):HomeSharedLimit?{
  val old=s?.fix?:return null
  if(f==null||!RoadLimitPolicy.usable(old,now)||!RoadLimitPolicy.usable(f,now)||now-old.elapsedMs>1500||now-f.elapsedMs>1500||f.elapsedMs-old.elapsedMs !in 0L..1000L)return null
  val dx=(f.lon-old.lon)*111195*cos(Math.toRadians(f.lat))
  val dy=(f.lat-old.lat)*111195
  return s.takeIf{hypot(dx,dy)<=20&&abs(((f.bearing-old.bearing+540)%360)-180)<=15}
 }
}
