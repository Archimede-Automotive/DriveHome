package com.archimede.drivehome

/** Stable logical identifiers, independent of package names and the current transport.
 * Future provider ownership is a contract candidate, not an installed or trusted peer.
 */
internal enum class AudioHubProvider { RADIO, LINK }
internal enum class AudioHubSource(val wireId:String,val owner:AudioHubProvider) {
 AM_FM("am_fm",AudioHubProvider.RADIO),
 DAB_PLUS("dab_plus",AudioHubProvider.RADIO),
 INTERNET("internet",AudioHubProvider.RADIO),
 INTERNAL("internal",AudioHubProvider.RADIO),
 USB("usb",AudioHubProvider.RADIO),
 BLUETOOTH("bluetooth",AudioHubProvider.LINK)
}
internal enum class AudioHubRoute { WAVE_SESSION, LEGACY_FM, FM_SETUP, LINK_DIAGNOSTICS, UNAVAILABLE }
internal data class AudioHubTile(
 val source:AudioHubSource,val availability:AudioAvailability,val route:AudioHubRoute,
 val selected:Boolean=false
)
internal object AudioHubRegistry {
 // No Radio/Link media token, certificate, or custom command is provisioned in phase 2A.
 const val CANDIDATE_CONTRACT_VERSION=1
 fun snapshot(
  waveInstalled:Boolean,waveTrusted:Boolean,waveState:RadioState,
  fmInstalled:Boolean,fmConfigured:Boolean,
  linkInstalled:Boolean,selectedWave:Boolean,selectedFm:Boolean
 ):List<AudioHubTile> {
  val waveReady=waveTrusted&&AudioCenterPolicy.ready(waveState)
  val waveStatus=AudioCenterPolicy.availability(waveInstalled,true,waveTrusted,waveReady,true)
  // A connected legacy media session is not proof of AM/FM tuner control.
  val fmStatus=when {
   !fmConfigured->AudioAvailability.NOT_CONFIGURED
   !fmInstalled->AudioAvailability.MISSING
   else->AudioAvailability.VERIFY_HARDWARE
  }
  return listOf(
   AudioHubTile(AudioHubSource.AM_FM,fmStatus,
    if(fmInstalled&&fmConfigured)AudioHubRoute.LEGACY_FM else AudioHubRoute.FM_SETUP,
    fmInstalled&&fmConfigured&&selectedFm),
   AudioHubTile(AudioHubSource.DAB_PLUS,AudioAvailability.NOT_INTEGRATED,AudioHubRoute.UNAVAILABLE),
   AudioHubTile(AudioHubSource.INTERNET,waveStatus,
    if(waveInstalled&&waveTrusted)AudioHubRoute.WAVE_SESSION else AudioHubRoute.UNAVAILABLE,
    waveInstalled&&waveTrusted&&selectedWave),
   AudioHubTile(AudioHubSource.INTERNAL,AudioAvailability.NOT_INTEGRATED,AudioHubRoute.UNAVAILABLE),
   AudioHubTile(AudioHubSource.USB,AudioAvailability.NOT_INTEGRATED,AudioHubRoute.UNAVAILABLE),
   AudioHubTile(AudioHubSource.BLUETOOTH,
    if(linkInstalled)AudioAvailability.VERIFY_HARDWARE else AudioAvailability.MISSING,
    if(linkInstalled)AudioHubRoute.LINK_DIAGNOSTICS else AudioHubRoute.UNAVAILABLE)
  )
 }
}
