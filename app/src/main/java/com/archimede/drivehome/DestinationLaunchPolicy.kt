package com.archimede.drivehome

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

internal object DestinationLaunchPolicy{
 fun clean(value:String)=value.trim().replace(Regex("[\\p{Cntrl}]")," ").take(240).trim()
 fun cleanInput(value:String)=value.replace(Regex("[\\p{Cntrl}]")," ").take(240)
 fun supports(pkg:String)=pkg=="com.google.android.apps.maps"||pkg=="com.waze"
 fun uri(pkg:String,value:String):String?{
  val q=clean(value)
  if(q.isBlank())return null
  val encoded=URLEncoder.encode(q,StandardCharsets.UTF_8.name()).replace("+","%20")
  return when(pkg){
   "com.google.android.apps.maps"->"google.navigation:q="+encoded+"&mode=d"
   "com.waze"->"https://waze.com/ul?q="+encoded+"&navigate=yes"
   else->null
  }
 }
}
