package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class WeatherPolicyTest {
 @Test fun roundsCoordinatesAndRejectsBadFix(){
  assertEquals(WeatherPolicy.Area(45.5,10.2),WeatherPolicy.area(45.543,10.214,1000,10f))
  assertNull(WeatherPolicy.area(45.0,10.0,10001,10f))
  assertNull(WeatherPolicy.area(Double.NaN,10.0,0,10f))
  assertNull(WeatherPolicy.area(45.0,10.0,0,Float.NaN))
 }
 @Test fun intervalsAndExpiry(){
  assertTrue(WeatherPolicy.due(0,null))
  assertFalse(WeatherPolicy.due(1799999,0))
  assertTrue(WeatherPolicy.due(1800000,0))
  assertFalse(WeatherPolicy.fresh(3600001,0))
  assertFalse(WeatherPolicy.fresh(0,1))
 }
 @Test fun validatesWeather(){
  assertEquals(4,WeatherPolicy.category(61))
  assertNull(WeatherPolicy.category(100))
  assertFalse(WeatherPolicy.validTemperature(Double.NaN))
  assertTrue(WeatherPolicy.validTemperature(-12.5))
 }
}
