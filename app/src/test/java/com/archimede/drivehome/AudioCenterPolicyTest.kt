package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class AudioCenterPolicyTest {
 @Test fun portraitControlsRespectTouchWidths(){
  for(width in listOf(300f,320f,360f,400f)){
   assertTrue(AudioCenterPolicy.inlineControls(width,1f))
   assertTrue((width-20f)/5.7f>=48f)
   assertEquals(2,AudioCenterPolicy.sourceColumns(width,1f))
  }
  assertFalse(AudioCenterPolicy.inlineControls(280f,1f))
  assertFalse(AudioCenterPolicy.inlineControls(360f,1.5f))
  assertEquals(1,AudioCenterPolicy.sourceColumns(280f,1f))
  assertEquals(1,AudioCenterPolicy.sourceColumns(360f,1.5f))
 }
 @Test fun tilesReserveEqualLineSlotsAtEveryViewport(){
  for(scale in listOf(0.85f,1f,1.15f,1.3f))assertEquals(2,AudioCenterPolicy.sourceTileLines(scale))
  for(scale in listOf(1.31f,1.5f,2f))assertEquals(3,AudioCenterPolicy.sourceTileLines(scale))
 }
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
