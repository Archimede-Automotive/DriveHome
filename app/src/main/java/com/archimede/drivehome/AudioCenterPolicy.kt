package com.archimede.drivehome

/** Source status is evidence, not a claim about hardware or audio routing. */
internal enum class AudioAvailability { CONNECTED, WAITING, OPEN_ONLY, NOT_CONFIGURED, MISSING, UNVERIFIED, NOT_INTEGRATED, VERIFY_HARDWARE }
internal object AudioCenterPolicy {
 fun availability(installed:Boolean,configured:Boolean,verified:Boolean,connected:Boolean,requiresSignature:Boolean):AudioAvailability=when {
  !configured->AudioAvailability.NOT_CONFIGURED
  !installed->AudioAvailability.MISSING
  requiresSignature&&!verified->AudioAvailability.UNVERIFIED
  verified&&connected->AudioAvailability.CONNECTED
  requiresSignature->AudioAvailability.WAITING
  else->AudioAvailability.OPEN_ONLY
 }
 fun ready(state:RadioState)=state.verified&&state.connected
 fun activity(state:RadioState)=ready(state)&&state.audible
 fun playPause(state:RadioState)=ready(state)&&(if(state.playing)state.canPause else state.canPlay)
 fun previous(state:RadioState)=ready(state)&&state.canPrevious
 fun next(state:RadioState)=ready(state)&&state.canNext
 fun stop(state:RadioState)=ready(state)&&state.canStop
}
