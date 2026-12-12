package com.archimede.drivehome

/** Version 2 preserves both legacy counters and an optional calibrated GPS odometer.
 * No position, vehicle identifier, timestamp or heading is stored. */
internal object TripSnapshot {
 fun encode(reading:TripReading):String{
  val a=reading.a;val b=reading.b
  require(valid(a)&&valid(b)&&validOdo(reading.odoMetres))
  return listOf("2",a.metres.toString(),a.measuredMs.toString(),b.metres.toString(),b.measuredMs.toString(),reading.odoMetres?.toString()?:"-").joinToString("|")
 }
 private fun valid(t:TripTotals):Boolean =
  t.measuredMs in 0L..3_155_760_000_000L && t.metres.isFinite() &&
   t.metres>=0.0 && t.metres<=t.measuredMs*0.085+0.001
 private fun validOdo(m:Double?)=m==null||(m.isFinite()&&m in 0.0..10_000_000_000.0)
 fun decode(raw:String?):TripReading?{
  if(raw==null||raw.length>256)return null
  val p=raw.split('|')
  if(!(p.size==5&&p[0]=="1")&&!(p.size==6&&p[0]=="2"))return null
  val a=TripTotals(p[1].toDoubleOrNull()?:return null,p[2].toLongOrNull()?:return null)
  val b=TripTotals(p[3].toDoubleOrNull()?:return null,p[4].toLongOrNull()?:return null)
  val odo=if(p[0]=="2"&&p[5]!="-")p[5].toDoubleOrNull()?:return null else null
  return if(valid(a)&&valid(b)&&validOdo(odo))TripReading(a,b,odoMetres=odo) else null
 }
 fun read(input:java.io.InputStream):TripReading?{
  val bytes=ByteArray(257);var count=0
  while(count<bytes.size){val n=input.read(bytes,count,bytes.size-count);if(n<0)break;if(n==0)return null;count+=n}
  return decode(String(bytes,0,count,Charsets.UTF_8))
 }
}
