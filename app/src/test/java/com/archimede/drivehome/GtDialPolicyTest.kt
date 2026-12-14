package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test

class GtDialPolicyTest {
 @Test fun dialUsesBoundedMeasuredSpeed(){
  assertEquals(0f,GtDialPolicy.fraction(null),0f)
  assertEquals(0f,GtDialPolicy.fraction(-10),0f)
  assertEquals(76f/220f,GtDialPolicy.fraction(76),.0001f)
  assertEquals(1f,GtDialPolicy.fraction(220),0f)
  assertEquals(1f,GtDialPolicy.fraction(300),0f)
 }
 @Test fun radiusFitsBothAxes(){
  assertEquals(137.7f,GtDialPolicy.radius(340f,200f),.01f)
  assertTrue(GtDialPolicy.radius(340f,150f)*1.31f<=142.01f)
 }
 @Test fun proprietaryAppsAreOptionalSeparateSuggestions(){
  assertEquals(listOf("com.archimede.drivedab"),GtDialPolicy.suggestedPackages.single{ "com.archimede.drivedab" in it })
  assertEquals(listOf("com.archimede.drivelink"),GtDialPolicy.suggestedPackages.single{ "com.archimede.drivelink" in it })
 }
 @Test fun localLabelIsOptionalAndBounded(){
  assertEquals("Ford Fiesta VI",GtDialPolicy.vehicleLabel("Ford Fiesta VI"))
  assertEquals("Golf",GtDialPolicy.vehicleLabel("Golf"))
  assertEquals("",GtDialPolicy.vehicleLabel(""))
  assertEquals("ab",GtDialPolicy.vehicleLabel("a\nb"))
  assertEquals(40,GtDialPolicy.vehicleLabel("x".repeat(80)).length)
 }
}
