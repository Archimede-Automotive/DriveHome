package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class GpsCourseTrackerTest{
 private fun f(t:Long,b:Double?=45.0,s:Double?=10.0,ba:Double?=5.0,sa:Double?=.3)=TripFix(t,4.0,s,sa,b,ba)
 @Test fun verifiedCourseAndStop(){
  val tracker=GpsCourseTracker()
  assertEquals(45.0,tracker.accept(f(1000),1000)!!.degrees,0.0)
  assertNull(tracker.accept(f(2000,s=0.0),2000))
  assertNull(tracker.accept(f(3000,b=null),3000))
  assertNull(tracker.accept(f(4000),7000))
 }
 @Test fun missingAccuracyRequiresConsistentFreshMeasuredCourse(){
  val tracker=GpsCourseTracker()
  assertNull(tracker.accept(f(1000,b=359.0,ba=null,sa=null),1000))
  assertEquals(1.0,tracker.accept(f(2000,b=1.0,ba=null,sa=null),2000)!!.degrees,0.0)
  assertNull(tracker.accept(f(3000,b=120.0,ba=null),3000))
  tracker.clear()
  assertNull(tracker.accept(f(4000,b=120.0,ba=null),4000))
 }
 @Test fun rejectsPoorAndOutOfOrderFixes(){
  val tracker=GpsCourseTracker()
  assertNull(tracker.accept(f(1000,ba=90.0),1000))
  assertNotNull(tracker.accept(f(2000),2000))
  assertNull(tracker.accept(f(1900),2000))
  assertNull(tracker.accept(f(3000,s=2.9),3000))
 }
}
