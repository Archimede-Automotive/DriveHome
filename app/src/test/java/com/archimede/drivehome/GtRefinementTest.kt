package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class GtRefinementTest {
 @Test fun portraitProportionsAndReadableFallback(){
  for(width in listOf(320f,360f,400f,480f)){
   val full=CockpitLayoutPolicy.gaugeHeight(720,true,true,false,false,1f,width)
   assertTrue(full in 150..320)
   assertTrue(GtDialPolicy.radius(width,full.toFloat())<=width*.405f)
   assertTrue(CockpitLayoutPolicy.gaugeHeight(720,false,false,false,false,1f,width)>=full)
   assertTrue(CockpitLayoutPolicy.gaugeHeight(360,true,true,true,false,1.5f,width)>=132)
  }
 }
 @Test fun hidingPanelsReclaimsGaugeSpace(){
  val full=CockpitLayoutPolicy.gaugeHeight(660,true,true,false,false,1f)
  val hidden=CockpitLayoutPolicy.gaugeHeight(660,true,false,false,false,1f)
  assertTrue(hidden>full)
  assertTrue(CockpitLayoutPolicy.gaugeHeight(660,false,false,false,false,1f)>=hidden)
  assertTrue(CockpitLayoutPolicy.gaugeHeight(660,true,true,true,false,1f)<=full)
  assertEquals(132,CockpitLayoutPolicy.gaugeHeight(200,true,true,true,false,2f))
 }

}
