package com.archimede.drivehome

import kotlin.math.roundToInt

internal object WeatherPolicy {
 const val REFRESH_MS=30*60*1000L
 const val EXPIRY_MS=60*60*1000L
 data class Area(val latitude:Double,val longitude:Double)
 fun area(lat:Double,lon:Double,age:Long,accuracy:Float):Area? {
  if(!lat.isFinite()||!lon.isFinite()||lat !in -90.0..90.0||lon !in -180.0..180.0||
     age !in 0L..10_000L||!accuracy.isFinite()||accuracy<=0f||accuracy>1000f)return null
  return Area((lat*10).roundToInt()/10.0,(lon*10).roundToInt()/10.0)
 }
 fun due(now:Long,last:Long?)=last==null||now-last>=REFRESH_MS
 fun retryDelay(failures:Int):Long=if(failures<=0)REFRESH_MS else (60_000L*(1L shl (failures-1).coerceIn(0,4))).coerceAtMost(15*60_000L)
 fun ready(now:Long,last:Long?,failures:Int)=last==null||now-last>=retryDelay(failures)
 fun fresh(now:Long,received:Long)=now-received in 0L..EXPIRY_MS
 fun validTemperature(value:Double)=value.isFinite()&&value in -90.0..65.0
 fun category(code:Int)=when(code){
  0->0;1,2->1;3->2;45,48->3
  51,53,55,56,57,61,63,65,66,67,80,81,82->4
  71,73,75,77,85,86->5
  95,96,99->6
  else->null
 }
}
