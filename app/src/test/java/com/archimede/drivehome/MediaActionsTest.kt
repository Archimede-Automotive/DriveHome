package com.archimede.drivehome
import org.junit.Test
import org.junit.Assert.*
class MediaActionsTest {
 @Test fun publicRadioTransportDoesNotRequireTrackOrQueue(){
  assertTrue(ExternalTransportPolicy.playPause(true,false,true))
  assertTrue(ExternalTransportPolicy.stop(true,false,true))
  assertFalse(ExternalTransportPolicy.playPause(true,true,false))
  assertFalse(ExternalTransportPolicy.stop(true,true,false))
 }
 @Test fun pinnedPeersRetainTheirItemGate(){
  assertFalse(ExternalTransportPolicy.playPause(false,false,true))
  assertFalse(ExternalTransportPolicy.stop(false,false,true))
  assertTrue(ExternalTransportPolicy.playPause(false,true,true))
  assertTrue(ExternalTransportPolicy.stop(false,true,true))
 }
 @Test fun initialStateDoesNotAllowCommands() {
  val s=RadioState()
  assertFalse(s.verified || s.connected || s.canPlay || s.canStop || s.canNext || s.canPrevious || s.canPause)
 }
}
