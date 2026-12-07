package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test

class RoadShadowPolicyTest{
 @Test fun comparisonCountsNeverExposeSpeedValues(){
  val comparisons=listOf(compareShadow(50,50),compareShadow(90,50),compareShadow(50,null),
   compareShadow(null,50),compareShadow(null,null),ShadowComparison.ERROR)
  val stats=comparisons.fold(RoadShadowStats()){s,c->s.record(c)}
  assertEquals(RoadShadowStats(6,1,1,1,1,1,1),stats)
 }
}
