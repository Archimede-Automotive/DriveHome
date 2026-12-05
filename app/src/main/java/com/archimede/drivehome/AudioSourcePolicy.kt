package com.archimede.drivehome

/** Trust is pinned to a reviewed release certificate, never the app's display name. */
internal enum class AudioPeer(val pkg:String,val service:String,val signer:String?){
 WAVE("com.archimede.drivewave","com.archimede.drivewave.RadioService","4e5f5b2728262093b1ab3f5105d7ca8c3c600e233e4f7f80c24a3e825cb165d8"),
 // DriveMusic has not been released. No connection is allowed without its actual pinned signer.
 MUSIC("com.archimede.drivemusic","com.archimede.drivemusic.MusicService",null)
}
internal object AudioSourcePolicy {
 fun choose(available:Set<AudioPeer>,audible:Set<AudioPeer>,last:AudioPeer?):AudioPeer?{
  val playing=available.intersect(audible)
  return if(playing.isNotEmpty())last?.takeIf{it in playing}?:AudioPeer.entries.first{it in playing}
  else last?.takeIf{it in available}?:AudioPeer.entries.firstOrNull{it in available}
 }
 fun selector(available:Set<AudioPeer>)=available.size>1
}
