package com.archimede.drivehome

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.text.Normalizer

internal object DestinationLaunchPolicy{
 fun clean(value:String)=value.trim().replace(Regex("[\\p{Cntrl}]")," ").take(240).trim()
 fun cleanInput(value:String)=value.replace(Regex("[\\p{Cntrl}]")," ").take(240)
 fun position(lat:Double,lon:Double,ageMs:Long,accuracy:Float):String? = if(lat.isFinite()&&lon.isFinite()&&lat in -90.0..90.0&&lon in -180.0..180.0&&ageMs in 0L..10_000L&&accuracy.isFinite()&&accuracy>0f&&accuracy<=100f) String.format(Locale.US,"%.6f,%.6f",lat,lon) else null
 fun coordinates(value:String):Boolean {
  val parts=value.split(',');if(parts.size!=2)return false
  val lat=parts[0].trim().toDoubleOrNull()?:return false;val lon=parts[1].trim().toDoubleOrNull()?:return false
  return lat.isFinite()&&lon.isFinite()&&lat in -90.0..90.0&&lon in -180.0..180.0
 }
 private fun normalized(s:String)=Normalizer.normalize(s,Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").lowercase(Locale.ROOT).trim()
 fun suggestions(query:String,entries:List<Pair<String,String>>):List<Pair<String,String>>{
  val q=normalized(query);if(q.length<2)return emptyList()
  return entries.filter{it.second.isNotBlank()&&(normalized(it.first).contains(q)||normalized(it.second).contains(q))}.distinctBy{it.second}.sortedBy{if(normalized(it.first).startsWith(q)||normalized(it.second).startsWith(q))0 else 1}.take(3)
 }
 fun supports(pkg:String)=pkg=="com.google.android.apps.maps"||pkg=="com.waze"||pkg=="com.archimede.drivenav"
 /** DriveNav 0.3.22 accepts explicit ACTION_SEND text/plain; never auto-start a route. */
 fun driveNavShare(pkg:String,value:String):String?=clean(value).takeIf{pkg=="com.archimede.drivenav"&&it.isNotBlank()}
 fun uri(pkg:String,value:String):String?{
  val q=clean(value)
  if(q.isBlank())return null
  val encoded=URLEncoder.encode(q,StandardCharsets.UTF_8.name()).replace("+","%20")
  return when(pkg){
   "com.google.android.apps.maps"->"google.navigation:q="+encoded+"&mode=d"
   "com.waze"->"https://waze.com/ul?"+(if(coordinates(q))"ll=" else "q=")+encoded+"&navigate=yes"
   else->null
  }
 }
}
