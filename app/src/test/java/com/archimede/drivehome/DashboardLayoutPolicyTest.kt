package com.archimede.drivehome

import org.junit.Assert.*
import org.junit.Test

class DashboardLayoutPolicyTest {
 @Test fun portraitFitsWhenPossible(){
  assertEquals(256,DashboardLayoutPolicy.widgetHeight(640,360f,1f,400,160,false,true,true,false,true,true))
 }
 @Test fun respectsProviderMinimumEvenOnShortScreen(){
  assertEquals(280,DashboardLayoutPolicy.widgetHeight(420,320f,1.3f,400,280,false,true,true,true,true,true))
 }
 @Test fun landscapeReservesOnlyNavigationColumn(){
  assertEquals(262,DashboardLayoutPolicy.widgetHeight(400,340f,1f,400,160,true,true,true,true,true,true))
 }
 @Test fun resizeProviderMinimum(){
  assertEquals(160,DashboardLayoutPolicy.providerMinimum(600,280,true,2f))
  assertEquals(300,DashboardLayoutPolicy.providerMinimum(600,280,false,2f))
  assertEquals(300,DashboardLayoutPolicy.providerMinimum(600,0,true,2f))
 }
}
