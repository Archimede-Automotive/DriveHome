package com.archimede.drivehome

import org.junit.Assert.*
import org.junit.Test

class CockpitPolicyTest{
 @Test fun destinationsAreEncodedAndProviderScoped(){
  assertEquals("google.navigation:q=Via%20Roma%205%20%26%20test&mode=d",DestinationLaunchPolicy.uri("com.google.android.apps.maps"," Via Roma 5 & test "))
  assertEquals("https://waze.com/ul?q=Roma%20%23%201&navigate=yes",DestinationLaunchPolicy.uri("com.waze","Roma # 1"))
  assertNull(DestinationLaunchPolicy.uri("com.archimede.drivenav","Roma"))
  assertNull(DestinationLaunchPolicy.uri("com.waze"," "))
  assertEquals("Via Roma ",DestinationLaunchPolicy.cleanInput("Via Roma "))
  assertEquals(240,DestinationLaunchPolicy.cleanInput("x".repeat(300)).length)
 }
 @Test fun driveNavUsesExplicitTextShareNotAnInventedUri(){
  assertTrue(DestinationLaunchPolicy.supports("com.archimede.drivenav"))
  assertEquals("Via Roma 5",DestinationLaunchPolicy.driveNavShare("com.archimede.drivenav"," Via Roma 5 "))
  assertEquals("45.000000,10.000000",DestinationLaunchPolicy.driveNavShare("com.archimede.drivenav","45.000000,10.000000"))
  assertNull(DestinationLaunchPolicy.driveNavShare("com.archimede.drivenav"," "))
  assertNull(DestinationLaunchPolicy.driveNavShare("com.waze","Roma"))
  assertNull(DestinationLaunchPolicy.uri("com.archimede.drivenav","Roma"))
 }
 @Test fun savedPositionAndLocalSuggestions(){
  assertEquals("45.000000,10.000000",DestinationLaunchPolicy.position(45.0,10.0,1000,5f))
  assertNull(DestinationLaunchPolicy.position(45.0,10.0,10001,5f))
  assertNull(DestinationLaunchPolicy.position(91.0,10.0,1,5f))
  assertNull(DestinationLaunchPolicy.position(45.0,10.0,1,101f))
  assertEquals("https://waze.com/ul?ll=45.000000%2C10.000000&navigate=yes",DestinationLaunchPolicy.uri("com.waze","45.000000,10.000000"))
  assertEquals(listOf("Casa" to "Via Roma"),DestinationLaunchPolicy.suggestions("rom",listOf("Casa" to "Via Roma","Work" to "Via Milano","Recent" to "Via Roma")))
  assertTrue(DestinationLaunchPolicy.suggestions("new",listOf("Casa" to "Via Roma")).isEmpty())
 }
 @Test fun fillsMapWhenSpaceIsAvailableAndKeepsMinimum(){
  assertEquals(392,CockpitLayoutPolicy.widgetHeight(700,360f,1f,160,400,true,false,false,true))
  assertEquals(400,CockpitLayoutPolicy.widgetHeight(460,360f,1f,160,400,true,false,false,true))
  assertEquals(520,CockpitLayoutPolicy.widgetHeight(700,360f,1.8f,520,160,true,false,false,true))
  assertEquals(290,CockpitLayoutPolicy.widgetHeight(530,420f,1f,160,400,true,false,true,true))
  assertEquals(240,CockpitLayoutPolicy.widgetHeight(700,360f,1f,160,240,true,false,false,false))
  assertEquals(320,CockpitLayoutPolicy.widgetHeight(700,360f,1f,320,160,true,false,false,false))
 }
}
