package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class NwdLayoutPolicyTest{
 @Test fun tallWideHomeMakesUseOfAvailableBody(){
  assertTrue(CockpitLayoutPolicy.gaugeHeight(700, false,true,false,false,1f,748f)>320)
  assertTrue(CockpitLayoutPolicy.gaugeHeight(580,false,true,false,false,1f,748f)<=400)
  assertTrue(CockpitLayoutPolicy.gaugeHeight(600,false,true,false,false,1f,340f)<=320)
 }
 @Test fun constrainedHomeRetainsAccessibleFallback(){
  assertTrue(CockpitLayoutPolicy.fitHomeGaugeHeight(380f,240f,1f)<=240f)
  assertTrue(CockpitLayoutPolicy.homeCanScroll(120))
  assertFalse(CockpitLayoutPolicy.homeCanScroll(0))
 }
}
