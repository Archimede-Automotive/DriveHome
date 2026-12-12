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
 @Test fun dialStaysStableAcrossLimitChanges(){
  assertEquals(158f,CockpitLayoutPolicy.dialHeight(150f,1f),0.01f)
  assertEquals(210f,CockpitLayoutPolicy.dialHeight(132f,1.5f),0.01f)
 }
 @Test fun removedGpsSlotReturnsItsSpaceWithoutOverflow(){
  val old=CockpitLayoutPolicy.fitGaugeHeight(220f,200f,24f,1f)
  val current=CockpitLayoutPolicy.fitHomeGaugeHeight(220f,200f,1f)
  assertEquals(176f,old,0.01f)
  assertEquals(200f,current,0.01f)
  assertEquals(244f,CockpitLayoutPolicy.fitHomeGaugeHeight(220f,400f,1f),0.01f)
  assertEquals(320f,CockpitLayoutPolicy.fitHomeGaugeHeight(310f,400f,1f),0.01f)
  assertEquals(158f,CockpitLayoutPolicy.fitHomeGaugeHeight(220f,100f,1f),0.01f)
  assertEquals(180f,CockpitLayoutPolicy.fitHomeGaugeHeight(220f,270f,1.5f),0.01f)
 }
 @Test fun actualControlsAndStatusDetermineRemainingGaugeBudget(){
  assertEquals(180f,CockpitLayoutPolicy.fitGaugeHeight(220f,200f,20f,1f),0.01f)
  assertEquals(158f,CockpitLayoutPolicy.fitGaugeHeight(220f,100f,20f,1f),0.01f)
  assertEquals(160f,CockpitLayoutPolicy.fitGaugeHeight(220f,270f,30f,1.5f),0.01f)
  assertEquals(190f,CockpitLayoutPolicy.fitGaugeHeight(190f,400f,20f,1f),0.01f)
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
