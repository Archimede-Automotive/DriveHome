package com.archimede.drivehome

import org.junit.Assert.*
import org.junit.Test

class AudioHubRegistryTest {
 private fun snapshot(waveInstalled:Boolean=false,waveTrusted:Boolean=false,
  state:RadioState=RadioState(),fmInstalled:Boolean=false,fmConfigured:Boolean=false,
  linkInstalled:Boolean=false,selectedWave:Boolean=false,selectedFm:Boolean=false)=
  AudioHubRegistry.snapshot(waveInstalled,waveTrusted,state,fmInstalled,fmConfigured,linkInstalled,selectedWave,selectedFm)
 @Test fun sixStableSourcesAndOwners() {
  val tiles=snapshot()
  assertEquals(listOf("am_fm","dab_plus","internet","internal","usb","bluetooth"),tiles.map{it.source.wireId})
  assertEquals(6,tiles.map{it.source}.distinct().size)
  assertEquals(5,tiles.count{it.source.owner==AudioHubProvider.RADIO})
  assertEquals(AudioHubProvider.LINK,tiles.last().source.owner)
 }
 @Test fun futureSourcesNeverClaimConnection() {
  val tiles=snapshot(linkInstalled=true)
  for(source in listOf(AudioHubSource.DAB_PLUS,AudioHubSource.INTERNAL,AudioHubSource.USB)){
   val tile=tiles.single{it.source==source}
   assertEquals(AudioAvailability.NOT_INTEGRATED,tile.availability)
   assertEquals(AudioHubRoute.UNAVAILABLE,tile.route)
   assertFalse(tile.selected)
  }
  assertEquals(AudioAvailability.VERIFY_HARDWARE,tiles.last().availability)
  assertEquals(AudioHubRoute.LINK_DIAGNOSTICS,tiles.last().route)
 }
 @Test fun waveNeedsTrustAndActualConnection() {
  fun wave(t:List<AudioHubTile>)=t.single{it.source==AudioHubSource.INTERNET}
  val live=RadioState(verified=true,connected=true,canPlay=true)
  assertEquals(AudioAvailability.UNVERIFIED,wave(snapshot(true,false,live)).availability)
  assertEquals(AudioHubRoute.UNAVAILABLE,wave(snapshot(true,false,live)).route)
  assertEquals(AudioAvailability.WAITING,wave(snapshot(true,true,RadioState(verified=true))).availability)
  val connected=wave(snapshot(true,true,live,selectedWave=true))
  assertEquals(AudioAvailability.CONNECTED,connected.availability)
  assertEquals(AudioHubRoute.WAVE_SESSION,connected.route)
  assertTrue(connected.selected)
  assertEquals(AudioAvailability.WAITING,wave(snapshot(true,true,RadioState(verified=true),selectedWave=true)).availability)
 }
 @Test fun legacyFmIsNotTunerIntegration() {
  fun fm(t:List<AudioHubTile>)=t.first()
  assertEquals(AudioHubRoute.FM_SETUP,fm(snapshot()).route)
  assertEquals(AudioAvailability.MISSING,fm(snapshot(fmConfigured=true)).availability)
  val legacy=fm(snapshot(fmInstalled=true,fmConfigured=true,selectedFm=true))
  assertEquals(AudioHubRoute.LEGACY_FM,legacy.route)
  assertEquals(AudioAvailability.VERIFY_HARDWARE,legacy.availability)
  assertTrue(legacy.selected)
 }
}
