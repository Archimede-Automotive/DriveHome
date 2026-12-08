package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class MagneticHeadingPolicyTest {
 @Test fun magneticAxesAndVerticalFallback(){
  val flat=floatArrayOf(1f,0f,0f,0f,1f,0f,0f,0f,1f)
  assertEquals(0.0,MagneticHeadingPolicy.fromMatrix(flat,0)!!,1e-6)
  assertEquals(270.0,MagneticHeadingPolicy.fromMatrix(flat,1)!!,1e-6)
  assertEquals(180.0,MagneticHeadingPolicy.fromMatrix(flat,2)!!,1e-6)
  assertEquals(90.0,MagneticHeadingPolicy.fromMatrix(flat,3)!!,1e-6)
  val upright=floatArrayOf(1f,0f,0f,0f,0f,-1f,0f,1f,0f)
  assertEquals(0.0,MagneticHeadingPolicy.fromMatrix(upright,0)!!,1e-6)
  assertNull(MagneticHeadingPolicy.fromMatrix(FloatArray(9),0))
  assertNull(MagneticHeadingPolicy.degrees(Double.NaN,1.0))
 }
 @Test fun headingIsEphemeral(){
  val h=MagneticHeading(45.0,1000L)
  assertTrue(h.fresh(4500))
  assertFalse(h.fresh(4501))
  assertFalse(h.fresh(999))
 }
}
