package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class HomeSharedLimitPolicyTest{
 @Test fun exactOriginAndExpiry(){
  val f=LimitFix(44.9,11.0,4f,90f,5f,10f,10000)
  val s=HomeSharedLimitPolicy.create(f,90,"LEGACY_NUMERIC")!!
  assertTrue(s.approximate)
  assertFalse(HomeSharedLimitPolicy.create(f,90,"EXPLICIT_OSM")!!.approximate)
  assertNull(HomeSharedLimitPolicy.create(f,90,"UNKNOWN"))
  assertEquals(s,HomeSharedLimitPolicy.current(s,f,10500))
  assertNull(HomeSharedLimitPolicy.current(s,f,11501))
  assertNull(HomeSharedLimitPolicy.current(s,f.copy(bearing=270f),10500))
 }
}
