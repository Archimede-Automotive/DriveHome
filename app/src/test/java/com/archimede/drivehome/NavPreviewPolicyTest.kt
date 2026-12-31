package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class NavPreviewPolicyTest{
 @Test fun requiresExactSignerAndUid(){
  val p=NavPreviewPolicy
  assertTrue(p.trusted(5,5,listOf(p.PACKAGE),p.SIGNER))
  assertFalse(p.trusted(5,6,listOf(p.PACKAGE),p.SIGNER))
  assertFalse(p.trusted(5,5,listOf(p.PACKAGE,"other"),p.SIGNER))
  assertFalse(p.trusted(5,5,listOf(p.PACKAGE),null))
 }
 @Test fun rejectsReplayedOrExpiredHeartbeatsEvenWhenVisualStateIsUnchanged(){
  val p=NavPreviewPolicy
  assertTrue(p.accepts(1,1000,0,1000))
  assertFalse(p.accepts(1,2000,1,2000))
  assertFalse(p.accepts(2,1000,1,4001))
  assertTrue(p.accepts(2,2000,1,2000))
  val idle=NavPreviewState("READY","IDLE",null,null,null)
  assertEquals(idle,idle.copy())
  assertNotEquals(idle,idle.copy(nav="NAVIGATING",instruction="Svolta"))
 }
 @Test fun boundedSurfaceAndFreshness(){
  assertTrue(NavPreviewPolicy.surfaceAllowed(720,180,160))
  assertFalse(NavPreviewPolicy.surfaceAllowed(2048,2048,160))
  assertFalse(NavPreviewPolicy.surfaceAllowed(10,180,160))
  assertTrue(NavPreviewPolicy.fresh(1000,4000))
  assertFalse(NavPreviewPolicy.fresh(1000,4001));assertFalse(NavPreviewPolicy.fresh(1000,999))
 }
}
