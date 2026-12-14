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
 @Test fun externalNavigationTracksAdvertisedCommandsAndTimeline(){
  assertEquals(NavigationAction.NONE,ExternalTransportPolicy.navigation(false,false,false,false))
  assertEquals(NavigationAction.NONE,ExternalTransportPolicy.navigation(false,false,true,true))
  assertEquals(NavigationAction.NONE,ExternalTransportPolicy.navigation(true,false,true,false))
  assertEquals(NavigationAction.ITEM,ExternalTransportPolicy.navigation(true,false,true,true))
  assertEquals(NavigationAction.ITEM,ExternalTransportPolicy.navigation(true,false,false,false))
  assertEquals(NavigationAction.GENERIC,ExternalTransportPolicy.navigation(true,true,true,false))
  assertEquals(NavigationAction.GENERIC,ExternalTransportPolicy.navigation(false,true,true,false))
  assertEquals(NavigationAction.ITEM,ExternalTransportPolicy.navigation(true,true,true,true))
 }
 @Test fun connectionErrorsAreClassifiedWithoutPrivateMessages(){
  assertEquals("FUTURE:SECURITY_EXCEPTION",ConnectionDiagnostics.failure("FUTURE",java.util.concurrent.ExecutionException(SecurityException("private"))))
  assertEquals("BUILD:INVALID_ARGUMENT",ConnectionDiagnostics.failure("BUILD",IllegalArgumentException("private")))
  assertEquals("FUTURE:CANCELLED",ConnectionDiagnostics.failure("FUTURE",java.util.concurrent.CancellationException()))
  assertEquals("FUTURE:TIMEOUT",ConnectionDiagnostics.failure("FUTURE",java.util.concurrent.TimeoutException()))
  assertEquals("FUTURE:OTHER_EXCEPTION",ConnectionDiagnostics.failure("FUTURE",RuntimeException("private")))
 }
 @Test fun initialStateDoesNotAllowCommands() {
  val s=RadioState()
  assertFalse(s.verified || s.connected || s.canPlay || s.canStop || s.canNext || s.canPrevious || s.canPause)
 }
}
