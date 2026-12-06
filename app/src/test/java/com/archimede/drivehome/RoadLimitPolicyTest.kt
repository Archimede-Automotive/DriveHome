package com.archimede.drivehome
import org.junit.Test
import org.junit.Assert.*
class RoadLimitPolicyTest {
 private val now=10000L
 private val fix=LimitFix(45.0,9.0,4f,0f,10f,10f,now)
 private val road=LimitSegment(44999900,9000000,45000100,9000000,50,70)
 @Test fun explicitDirectional(){assertEquals(50,RoadLimitPolicy.match(fix,now,listOf(road)));assertEquals(70,RoadLimitPolicy.match(fix.copy(bearing=180f),now,listOf(road)))}
 @Test fun unknownAndConflict(){assertNull(RoadLimitPolicy.match(fix,now,listOf(road.copy(forward=0))));assertNull(RoadLimitPolicy.match(fix,now,listOf(road,road.copy(forward=30))))}
 @Test fun parallelUnknown(){assertNull(RoadLimitPolicy.match(fix,now,listOf(road,road.copy(ax=9000040,bx=9000040,forward=0))))}
 @Test fun stalePoorStationary(){assertNull(RoadLimitPolicy.match(fix,now+4000,listOf(road)));assertNull(RoadLimitPolicy.match(fix.copy(accuracy=20f),now,listOf(road)));assertNull(RoadLimitPolicy.match(fix.copy(speed=0f),now,listOf(road)))}
 @Test fun noRoad(){assertNull(RoadLimitPolicy.match(fix,now,emptyList()));assertNull(RoadLimitPolicy.match(fix,now,listOf(road.copy(ax=9000500,bx=9000500))))}
 @Test fun junction(){assertNull(RoadLimitPolicy.match(fix,now,listOf(road,LimitSegment(45000000,8999900,45000000,9000100,30,30))))}
 @Test fun confirmDistinctFixes(){val c=LimitConfirmation();assertNull(c.accept(50,1000));assertEquals(50,c.accept(50,2000));assertNull(c.accept(30,3000));assertEquals(30,c.accept(30,4000));assertNull(c.accept(null,5000));assertNull(c.accept(30,6000));assertNull(c.accept(30,6000))}
 @Test fun regionalOverlapAndExpiry(){
  val same=RegionalLimitRows()
  assertTrue(same.add(road,true));assertTrue(same.add(road,true))
  assertEquals(50,same.match(fix,now))
  val conflict=RegionalLimitRows()
  assertTrue(conflict.add(road,true));assertTrue(conflict.add(road.copy(forward=90),true))
  assertNull(conflict.match(fix,now))
  val expired=RegionalLimitRows()
  assertTrue(expired.add(road,true));assertTrue(expired.add(road,false))
  assertNull(expired.match(fix,now))
  val distant=RegionalLimitRows()
  distant.add(road,true);distant.add(road.copy(ax=9000500,bx=9000500),false)
  assertEquals(50,distant.match(fix,now))
 }
 @Test fun regionalPoolBoundAndInvalidRows(){
  val pool=RegionalLimitRows()
  repeat(RoadLimitPolicy.MAX_ROWS){assertTrue(pool.add(road,true))}
  assertFalse(pool.add(road,true));assertNull(pool.match(fix,now))
  val invalid=RegionalLimitRows()
  assertFalse(invalid.add(road.copy(forward=151),true));assertNull(invalid.match(fix,now))
 }
 @Test fun diagnosticsAndFastConfirmation(){
  assertEquals(LimitStatus.NO_ROAD,RoadLimitPolicy.diagnose(fix,now,emptyList()).status)
  assertEquals(LimitStatus.UNKNOWN,RoadLimitPolicy.diagnose(fix,now,listOf(road.copy(forward=0))).status)
  assertEquals(LimitStatus.AMBIGUOUS,RoadLimitPolicy.diagnose(fix,now,listOf(road,road.copy(forward=30))).status)
  val c=LimitConfirmation()
  assertNull(c.accept(50,1000));assertNull(c.accept(50,1200));assertNull(c.accept(50,1400));assertEquals(50,c.accept(50,1600))
  assertNull(c.accept(null,1800))
 }
 @Test fun displayHoldIsBoundedByDistanceTimeAndBearing(){
  assertTrue(RoadLimitPolicy.canHold(fix,fix.copy(lat=45.00002,elapsedMs=now+500),now+500))
  assertFalse(RoadLimitPolicy.canHold(fix,fix.copy(lat=45.0002,elapsedMs=now+500),now+500))
  assertFalse(RoadLimitPolicy.canHold(fix,fix.copy(bearing=40f,elapsedMs=now+500),now+500))
  assertFalse(RoadLimitPolicy.canHold(fix,fix.copy(elapsedMs=now+1001),now+1001))
 }
 @Test fun expiration(){assertTrue(RoadLimitPolicy.freshData(1,1000));assertFalse(RoadLimitPolicy.freshData(1000,1));assertFalse(RoadLimitPolicy.freshData(1,RoadLimitPolicy.MAX_DATA_AGE_MS+2))}
}
