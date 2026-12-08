package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class GtRefinementTest {
 @Test fun hidingPanelsReclaimsGaugeSpace(){
  val full=CockpitLayoutPolicy.gaugeHeight(660,true,true,false,false,1f)
  val hidden=CockpitLayoutPolicy.gaugeHeight(660,true,false,false,false,1f)
  assertTrue(hidden>full)
  assertTrue(CockpitLayoutPolicy.gaugeHeight(660,false,false,false,false,1f)>=hidden)
  assertTrue(CockpitLayoutPolicy.gaugeHeight(660,true,true,true,false,1f)<=full)
  assertEquals(132,CockpitLayoutPolicy.gaugeHeight(200,true,true,true,false,2f))
 }

}
