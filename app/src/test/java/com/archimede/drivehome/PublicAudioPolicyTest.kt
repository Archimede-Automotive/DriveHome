package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test
class PublicAudioPolicyTest {
 @Test fun historicalExclusionRemainsReadOnly(){
  val signer="a".repeat(64)
  assertTrue(PublicAudioPolicy.inspectable("com.tamalut.radio"))
  assertFalse(PublicAudioPolicy.allowed("com.tamalut.radio"))
  assertNull(PublicAudioPolicy.approval("com.tamalut.radio",signer))
  assertFalse(PublicAudioPolicy.inspectable("com.archimede.drivewave"))
 }
 @Test fun fmRequiresExplicitPinnedConfirmationNotJustAnAppName(){
  val signer="a".repeat(64)
  assertFalse(PublicAudioPolicy.confirmedFm("radio.app",null,signer))
  assertFalse(PublicAudioPolicy.confirmedFm("radio.app",signer,"b".repeat(64)))
  assertFalse(PublicAudioPolicy.confirmedFm("radio.app",signer,null))
  assertFalse(PublicAudioPolicy.confirmedFm("com.tamalut.radio",signer,signer))
  assertFalse(PublicAudioPolicy.confirmedFm("com.archimede.drivewave",signer,signer))
  assertTrue(PublicAudioPolicy.confirmedFm("radio.app",signer,signer))
 }
 @Test fun keepsExplicitExternalChoiceWhenOldPeerIsStillPlaying(){
  assertEquals("external",PublicAudioPolicy.choose(setOf("wave","external"),"external",mapOf("wave" to true),mapOf("wave" to true)))
  assertEquals("external",PublicAudioPolicy.choose(setOf("wave","external"),"external",mapOf("wave" to true),emptyMap()))
 }
 @Test fun followsNewRealPlayback(){
  assertEquals("other",PublicAudioPolicy.choose(setOf("wave","other"),"wave",mapOf("wave" to false,"other" to true),mapOf("wave" to true,"other" to false)))
  assertEquals("wave",PublicAudioPolicy.choose(setOf("wave","external"),"external",mapOf("wave" to true),mapOf("wave" to false)))
 }
 @Test fun disconnectAndRemoval(){
  assertEquals("other",PublicAudioPolicy.choose(setOf("wave","other"),"other",mapOf("wave" to true),mapOf("other" to true,"wave" to true)))
  assertEquals("wave",PublicAudioPolicy.choose(setOf("wave"),"other",emptyMap(),emptyMap()))
  assertNull(PublicAudioPolicy.choose(emptySet(),"other",emptyMap(),emptyMap()))
 }
 @Test fun approvalsAreBoundedAndExcludeEcosystemPeers(){
  val signer="a".repeat(64)
  assertNull(PublicAudioPolicy.approval("com.tamalut.radio",signer))
  assertNull(PublicAudioPolicy.approval("com.archimede.drivewave",signer))
  assertNull(PublicAudioPolicy.approval("music.app","bad"))
  assertEquals(4,PublicAudioPolicy.approvals((1..6).map{"app$it|$signer"}.toSet()).size)
 }
}
