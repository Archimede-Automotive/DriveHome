package com.archimede.drivehome

import kotlin.math.cos
import kotlin.math.PI

internal object WeatherTownIndex {
 data class Town(val lat:Double,val lon:Double,val name:String)
 fun parse(line:String):Town? {
  val p=line.split('\t',limit=3)
  if(p.size!=3)return null
  val lat=p[0].toDoubleOrNull()?:return null
  val lon=p[1].toDoubleOrNull()?:return null
  if(lat !in 35.0..48.0||lon !in 6.0..19.0||p[2].isBlank()||p[2].length>120)return null
  return Town(lat,lon,p[2])
 }
 /** Approximate nearest catalog point, never a municipal boundary assertion. */
 fun nearest(towns:List<Town>,area:WeatherPolicy.Area):String? {
  if(area.latitude !in 35.0..48.0||area.longitude !in 6.0..19.0)return null
  val factor=cos(area.latitude*PI/180)
  var best=15.0*15.0
  var name:String?=null
  for(t in towns){
   val dy=(t.lat-area.latitude)*111.2
   val dx=(t.lon-area.longitude)*111.2*factor
   val d=dx*dx+dy*dy
   if(d<best){best=d;name=t.name}
  }
  return name
 }
}
