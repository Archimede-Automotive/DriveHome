package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class NwdLayoutPolicyTest{
 @Test fun tallWideHomeMakesUseOfAvailableBody(){
  assertTrue(CockpitLayoutPolicy.gaugeHeight(700, false,true,false,false,1f,748f)>320)
  assertTrue(CockpitLayoutPolicy.gaugeHeight(580,false,true,false,false,1f,748f)<=400)
  assertTrue(CockpitLayoutPolicy.gaugeHeight(600,false,true,false,false,1f,340f)<=320)
 }
 @Test fun compactSearchUsesWidthWithoutShrinkingTouchTargets(){
  assertTrue(CockpitLayoutPolicy.compactWideHome(748f,580f,1f,false))
  val preferred=CockpitLayoutPolicy.gaugeHeight(580,true,true,false,false,1f,748f)
  assertTrue(preferred>=292)
  assertEquals(304f,CockpitLayoutPolicy.fitHomeGaugeHeight(preferred.toFloat(),304f,1f),.1f)
  assertFalse(CockpitLayoutPolicy.compactWideHome(748f,700f,1f,false))
  assertFalse(CockpitLayoutPolicy.compactWideHome(360f,580f,1f,false))
  assertFalse(CockpitLayoutPolicy.compactWideHome(748f,580f,1.3f,false))
  assertFalse(CockpitLayoutPolicy.compactWideHome(748f,580f,1f,true))
 }
 @Test fun constrainedHomeRetainsAccessibleFallback(){
  assertTrue(CockpitLayoutPolicy.fitHomeGaugeHeight(380f,240f,1f)<=240f)
  assertTrue(CockpitLayoutPolicy.homeCanScroll(120))
  assertFalse(CockpitLayoutPolicy.homeCanScroll(0))
 }
}
