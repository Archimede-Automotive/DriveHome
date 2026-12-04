package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class WidgetPolicyTest {
 @Test fun boundedHeights(){
  assertEquals(160,WidgetPolicy.height(Int.MIN_VALUE))
  assertEquals(400,WidgetPolicy.height(Int.MAX_VALUE))
  assertEquals(240,WidgetPolicy.height(240))
  assertEquals(320,WidgetPolicy.height(315))
 }
}
