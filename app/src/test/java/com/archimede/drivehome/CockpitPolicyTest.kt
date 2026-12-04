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
 @Test fun fillsMapWhenSpaceIsAvailableAndKeepsMinimum(){
  assertEquals(284,CockpitLayoutPolicy.widgetHeight(700,360f,1f,160,400,true,true,false,false,false))
  assertEquals(400,CockpitLayoutPolicy.widgetHeight(460,360f,1f,160,400,true,true,false,false,false))
  assertEquals(520,CockpitLayoutPolicy.widgetHeight(700,360f,1.8f,520,160,true,true,false,false,false))
  assertEquals(236,CockpitLayoutPolicy.widgetHeight(530,420f,1f,160,400,true,true,false,true,false))
 }
}
