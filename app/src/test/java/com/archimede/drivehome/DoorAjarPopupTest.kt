package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class DoorAjarPopupTest {
 @Test fun onlyKnownOpenFromExplicitSource() {
  val open=mapOf(FiestaDoor.HATCH to DoorState.OPEN,FiestaDoor.HOOD to DoorState.OPEN)
  assertFalse(DoorSnapshot().showAjarPopup())
  assertFalse(DoorSnapshot(open,DoorSource.NONE).showAjarPopup())
  assertFalse(DoorSnapshot(open,DoorSource.AUTHENTICATED_DRIVECAN).showAjarPopup())
  assertTrue(DoorSnapshot(open,DoorSource.AUTHENTICATED_DRIVECAN).showAjarPopup(realAlertsSafe=true))
  assertTrue(DoorSnapshot(open,DoorSource.SIMULATION).showAjarPopup())
  assertFalse(DoorSnapshot(mapOf(FiestaDoor.HATCH to DoorState.UNKNOWN),DoorSource.AUTHENTICATED_DRIVECAN).showAjarPopup())
 }
}
