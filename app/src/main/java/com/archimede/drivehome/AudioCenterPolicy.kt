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
 // Four 48dp transport targets, 1.7 target-width open action, and four 5dp gaps.
 fun inlineControls(widthDp:Float,fontScale:Float)=widthDp.isFinite()&&fontScale.isFinite()&&fontScale in 0.5f..1.15f&&widthDp>=300f
 fun sourceColumns(widthDp:Float,fontScale:Float)=if(widthDp.isFinite()&&fontScale.isFinite()&&widthDp>=300f&&fontScale in 0.5f..1.3f)2 else 1
 // Identical title/status slots in all six tiles; larger fonts get more room.
 fun sourceTileLines(fontScale:Float)=if(fontScale>1.3f)3 else 2
 fun ready(state:RadioState)=state.verified&&state.connected
 fun activity(state:RadioState)=ready(state)&&state.audible
 fun playPause(state:RadioState)=ready(state)&&(if(state.playing)state.canPause else state.canPlay)
 fun previous(state:RadioState)=ready(state)&&state.canPrevious
 fun next(state:RadioState)=ready(state)&&state.canNext
 fun stop(state:RadioState)=ready(state)&&state.canStop
}
