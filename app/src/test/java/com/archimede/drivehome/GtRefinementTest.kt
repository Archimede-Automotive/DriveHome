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
 @Test fun weatherFailureBackoff(){
  assertEquals(60000L,WeatherPolicy.retryDelay(1))
  assertEquals(120000L,WeatherPolicy.retryDelay(2))
  assertEquals(900000L,WeatherPolicy.retryDelay(99))
  assertEquals(1800000L,WeatherPolicy.retryDelay(0))
  assertFalse(WeatherPolicy.ready(59999,0,1))
  assertTrue(WeatherPolicy.ready(60000,0,1))
 }
 @Test fun nearestIsLocalAndBounded(){
  val towns=listOf(WeatherTownIndex.Town(45.54,10.22,"A"),WeatherTownIndex.Town(45.46,10.02,"B"))
  assertEquals("A",WeatherTownIndex.nearest(towns,WeatherPolicy.Area(45.5,10.2)))
  assertNull(WeatherTownIndex.nearest(towns,WeatherPolicy.Area(41.9,12.5)))
  assertNull(WeatherTownIndex.parse("NaN\t10\tA"))
  assertNotNull(WeatherTownIndex.parse("45.5\t10.2\tA"))
 }
}
