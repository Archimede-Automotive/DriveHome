package com.archimede.drivehome

/** One versioned record contains both independent counters, never a position or timestamp. */
internal object TripSnapshot {
 fun encode(reading:TripReading):String{
  val a=reading.a;val b=reading.b
  require(valid(a)&&valid(b))
  return listOf("1",a.metres.toString(),a.measuredMs.toString(),b.metres.toString(),b.measuredMs.toString()).joinToString("|")
 }
 private fun valid(t:TripTotals):Boolean =
  t.measuredMs in 0L..3_155_760_000_000L && t.metres.isFinite() &&
   t.metres>=0.0 && t.metres<=t.measuredMs*0.085+0.001
 fun decode(raw:String?):TripReading?{
  if(raw==null||raw.length>160)return null
  val p=raw.split('|')
  if(p.size!=5||p[0]!="1")return null
  val a=TripTotals(p[1].toDoubleOrNull()?:return null,p[2].toLongOrNull()?:return null)
  val b=TripTotals(p[3].toDoubleOrNull()?:return null,p[4].toLongOrNull()?:return null)
  return if(valid(a)&&valid(b))TripReading(a,b) else null
 }
}
