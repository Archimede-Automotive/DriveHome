package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class TravelHeaderPolicyTest {
 @Test fun ordinaryPortraitKeepsThreeZones(){
  assertTrue(TravelHeaderPolicy.threeColumns(326f,1f))
  assertTrue(TravelHeaderPolicy.threeColumns(359f,1f))
  assertTrue(TravelHeaderPolicy.threeColumns(359f,1.15f))
  assertFalse(TravelHeaderPolicy.threeColumns(270f,1f))
  assertFalse(TravelHeaderPolicy.threeColumns(326f,1.5f))
  assertFalse(TravelHeaderPolicy.threeColumns(Float.NaN,1f))
 }
 @Test fun recoveredSpaceIsNotConsumedByGauge(){
  assertEquals(160,CockpitLayoutPolicy.gaugeHeight(900,true,true,false,false,1f))
  assertTrue(CockpitLayoutPolicy.gaugeHeight(900,true,false,false,false,1f)>160)
  assertEquals(132,CockpitLayoutPolicy.gaugeHeight(200,true,true,false,false,1f))
  assertEquals(116,CockpitLayoutPolicy.gaugeHeight(540,true,true,false,false,1f))
 }
}
