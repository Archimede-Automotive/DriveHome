package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class TripEngineTest {
 private fun fix(t:Long,s:Double=10.0,accuracy:Double=3.0,bearing:Double?=45.0,speedAccuracy:Double?=.3)=TripFix(t,accuracy,s,speedAccuracy,bearing,5.0)
 @Test fun integratesSpeedAndTimeWithIndependentReset(){
  val e=TripEngine()
  e.accept(fix(1000),1000)
  val b=e.accept(fix(2000),2000)
  assertEquals(10.0,b.a.metres,1e-8)
  assertEquals(36.0,b.a.meanKmh!!,1e-8)
  assertEquals(b.a,b.b)
  assertEquals(0.0,e.reset(0).a.metres,1e-8)
  e.accept(fix(3000),3000)
  val next=e.accept(fix(4000),4000)
  assertEquals(10.0,next.a.metres,1e-8)
  assertEquals(20.0,next.b.metres,1e-8)
  assertEquals(0.0,e.reset(1).b.metres,1e-8)
 }
 @Test fun stationaryNoiseCountsOnlyMeasuredTime(){
  val e=TripEngine()
  e.accept(fix(1000,.4),1000)
  val result=e.accept(fix(2000,.5),2000)
  assertEquals(0.0,result.a.metres,1e-8)
  assertEquals(1000L,result.a.measuredMs)
  assertNull(result.heading)
 }
 @Test fun gapsStaleAndInvalidAccuracyNeverBridge(){
  val e=TripEngine()
  e.accept(fix(1000),1000)
  assertEquals(0L,e.accept(fix(6000),6000).a.measuredMs)
  assertNull(e.accept(fix(7000),12000).heading)
  assertEquals(0L,e.accept(fix(13000),13000).a.measuredMs)
  assertNull(e.accept(fix(14000,accuracy=40.0),14000).heading)
  assertEquals(0L,e.accept(fix(15000),15000).a.measuredMs)
  assertNull(e.disconnect().heading)
  assertEquals(0L,e.accept(fix(16000),16000).a.measuredMs)
  assertNull(e.accept(fix(17000,speedAccuracy=null),17000).heading)
 }
 @Test fun headingFreshnessAndSectors(){
  val e=TripEngine()
  val s=e.accept(fix(1000,bearing=360.0),1000)
  assertEquals(0.0,s.heading!!.degrees,1e-8)
  assertNotNull(s.headingAt(4500))
  assertNull(s.headingAt(4501))
  assertNull(s.headingAt(999))
  assertEquals(0,headingSector(359.0))
  assertEquals(1,headingSector(22.5))
  assertEquals(7,headingSector(315.0))
  assertEquals(0,roundedHeading(359.8))
  assertNull(e.accept(fix(2000,s=1.0),2000).heading)
 }
}
