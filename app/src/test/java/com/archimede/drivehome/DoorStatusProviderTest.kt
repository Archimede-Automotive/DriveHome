package com.archimede.drivehome

import org.junit.Assert.*
import org.junit.Test

class DoorStatusProviderTest {
 @Test fun noSourceNeverImpliesClosed() {
  val p=DoorStatusProvider()
  p.setOpen(FiestaDoor.HATCH,true)
  assertFalse(p.read().allClosed)
  assertTrue(p.read().opened.isEmpty())
  assertEquals(DoorSource.NONE,p.read().source)
 }
 @Test fun simulationHandlesAllFiveAndResets() {
  val p=DoorStatusProvider()
  p.enableSimulation()
  assertTrue(p.read().allClosed)
  FiestaDoor.entries.forEach { p.setOpen(it,true) }
  assertEquals(FiestaDoor.entries.toSet(),p.read().opened.toSet())
  p.setOpen(FiestaDoor.FRONT_LEFT,false)
  assertEquals(4,p.read().opened.size)
  p.disableSimulation()
  assertFalse(p.read().allClosed)
  assertTrue(p.read().opened.isEmpty())
 }
 @Test fun staleFutureAndPartialAreNotClosed() {
  val s=DoorSnapshot(mapOf(FiestaDoor.HATCH to DoorState.CLOSED),DoorSource.AUTHENTICATED_DRIVECAN,1000)
  assertFalse(s.current(1500).allClosed)
  assertEquals(DoorSource.NONE,s.current(999).source)
  assertEquals(DoorSource.NONE,s.current(4501).source)
 }
}
