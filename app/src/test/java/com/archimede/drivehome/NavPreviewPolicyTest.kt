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
 @Test fun boundedSurfaceAndFreshness(){
  assertTrue(NavPreviewPolicy.surfaceAllowed(720,180,160))
  assertFalse(NavPreviewPolicy.surfaceAllowed(2048,2048,160))
  assertFalse(NavPreviewPolicy.surfaceAllowed(10,180,160))
  assertTrue(NavPreviewPolicy.fresh(1000,4000))
  assertFalse(NavPreviewPolicy.fresh(1000,4001));assertFalse(NavPreviewPolicy.fresh(1000,999))
 }
}
