package com.archimede.drivehome

import org.junit.Assert.*
import org.junit.Test
class TripSnapshotTest{
 private fun fix(t:Long)=TripFix(t,3.0,10.0,.3,45.0,5.0)
 @Test fun bothCountersRestoredWithoutOldHeadingOrGap(){
  val e=TripEngine()
  e.accept(fix(1000),1000);e.accept(fix(2000),2000)
  e.reset(0)
  e.accept(fix(3000),3000);val old=e.accept(fix(4000),4000)
  val saved=TripSnapshot.decode(TripSnapshot.encode(old))!!
  assertEquals(old.a,saved.a);assertEquals(old.b,saved.b)
  assertNull(saved.heading)
  val restored=TripEngine(saved)
  assertEquals(saved.a,restored.accept(fix(100000),100000).a)
  val next=restored.accept(fix(101000),101000)
  assertEquals(old.a.metres+10,next.a.metres,1e-8)
  assertEquals(old.b.metres+10,next.b.metres,1e-8)
  val reset=TripSnapshot.decode(TripSnapshot.encode(restored.reset(1)))!!
  assertEquals(next.a,reset.a);assertEquals(TripTotals(),reset.b)
 }
 @Test fun invalidRecordRejected(){
  listOf(null,"2|1|1000|2|1000","1|NaN|1000|0|0","1|-1|1000|0|0","1|100|1000|0|0","1|0|-1|0|0","1|0|0").forEach{assertNull(TripSnapshot.decode(it))}
 }
 @Test fun noCoordinatesOrHeadingInRecord(){
  val r=TripReading(TripTotals(10.0,1000),TripTotals(20.0,2000),TripHeading(45.0,9999))
  assertEquals("1|10.0|1000|20.0|2000",TripSnapshot.encode(r))
 }
}
