package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class AudioCenterPolicyTest {
 @Test fun neverInventAvailability(){
  assertEquals(AudioAvailability.NOT_CONFIGURED,AudioCenterPolicy.availability(false,false,false,false,false))
  assertEquals(AudioAvailability.MISSING,AudioCenterPolicy.availability(false,true,false,false,true))
  assertEquals(AudioAvailability.UNVERIFIED,AudioCenterPolicy.availability(true,true,false,true,true))
  assertEquals(AudioAvailability.WAITING,AudioCenterPolicy.availability(true,true,true,false,true))
  assertEquals(AudioAvailability.CONNECTED,AudioCenterPolicy.availability(true,true,true,true,true))
  assertEquals(AudioAvailability.OPEN_ONLY,AudioCenterPolicy.availability(true,true,false,false,false))
 }
 @Test fun capabilitiesRequireVerifiedLiveSession(){
  val state=RadioState(verified=true,connected=true,canPlay=true,canPrevious=true,canNext=true,canStop=true)
  assertTrue(AudioCenterPolicy.playPause(state));assertTrue(AudioCenterPolicy.previous(state));assertTrue(AudioCenterPolicy.next(state));assertTrue(AudioCenterPolicy.stop(state))
  for(s in listOf(state.copy(verified=false,audible=true),state.copy(connected=false,audible=true))){
   assertFalse(AudioCenterPolicy.playPause(s));assertFalse(AudioCenterPolicy.previous(s));assertFalse(AudioCenterPolicy.next(s));assertFalse(AudioCenterPolicy.stop(s));assertFalse(AudioCenterPolicy.activity(s))
  }
  assertFalse(AudioCenterPolicy.activity(state.copy(playing=true)))
  assertTrue(AudioCenterPolicy.activity(state.copy(audible=true)))
  assertFalse(AudioCenterPolicy.playPause(state.copy(playing=true,canPause=false)))
  assertTrue(AudioCenterPolicy.playPause(state.copy(playing=true,canPause=true)))
 }
}
