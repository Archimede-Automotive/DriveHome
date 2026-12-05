package com.archimede.drivehome

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

data class RadioState(
 val verified:Boolean=false,val connected:Boolean=false,
 val title:String?=null,val subtitle:String?=null,val artwork:Bitmap?=null,
 val playing:Boolean=false,val canPlay:Boolean=false,val canPause:Boolean=false,
 val canStop:Boolean=false,val canPrevious:Boolean=false,val canNext:Boolean=false,val audible:Boolean=false
)
internal class DriveWaveSession(private val context:Context,private val peer:AudioPeer=AudioPeer.WAVE) {
 private val pkg=peer.pkg
 private fun trusted()=peer.signer?.let{hasExactSigner(context,pkg,it)}==true
 private var future:ListenableFuture<MediaController>?=null
 private var controller:MediaController?=null
 private var active=false
 private val handler=android.os.Handler(android.os.Looper.getMainLooper())
 private val retry=Runnable { if(active && controller==null && future==null) connect() }
 private fun retryConnection(){handler.removeCallbacks(retry);if(active)handler.postDelayed(retry,3000L)}
 var state by mutableStateOf(RadioState())
  private set
 private val playerListener=object:Player.Listener {
  override fun onEvents(player:Player,events:Player.Events) { refresh() }
 }
 fun start() {
  if(active) return
  active=true
  connect()
 }
 private fun connect() {
  val verified=trusted()
  state=RadioState(verified=verified)
  if(!verified || !active) return
  try {
   val token=SessionToken(context,ComponentName(pkg,peer.service))
   val pending=MediaController.Builder(context,token).setListener(object:MediaController.Listener {
    override fun onDisconnected(c:MediaController) {
     if(controller===c) {
      c.removeListener(playerListener)
      controller=null
      future?.let{MediaController.releaseFuture(it)}
      future=null
      state=RadioState(verified=trusted())
      retryConnection()
     }
    }
   }).buildAsync()
   future=pending
   pending.addListener({
    if(active && future===pending) {
     val c=runCatching{pending.get()}.getOrNull()
     if(c!=null && trusted()) {
      controller=c
      c.addListener(playerListener)
      refresh()
     } else {
      future=null
      MediaController.releaseFuture(pending)
      state=RadioState(verified=trusted())
      retryConnection()
     }
    }
   },ContextCompat.getMainExecutor(context))
  } catch (_:Exception) { future?.let{MediaController.releaseFuture(it)};future=null;state=RadioState(verified=trusted());retryConnection() }
 }
 fun close() {
  active=false
  handler.removeCallbacks(retry)
  controller?.removeListener(playerListener)
  controller=null
  future?.let{MediaController.releaseFuture(it)}
  future=null
  state=RadioState()
 }
 private var lastArtwork:ByteArray?=null
 private var lastBitmap:Bitmap?=null
 private fun refresh() {
  val c=controller ?: return
  val metadata=c.mediaMetadata
  val bytes=metadata.artworkData
  if(!java.util.Arrays.equals(lastArtwork,bytes)) {
   lastArtwork=bytes
   lastBitmap=if(bytes!=null && bytes.size<=2_000_000) runCatching {
    val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
    var sample=1
    while(maxOf(opts.outWidth,opts.outHeight)/sample>256) sample*=2
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample})
   }.getOrNull() else null
  }
  val title=(metadata.title ?: metadata.displayTitle)?.toString()?.takeIf{it.isNotBlank()}
  val subtitle=(metadata.artist ?: metadata.subtitle)?.toString()?.takeIf{it.isNotBlank() && it!=title}
  val hasItem=c.currentMediaItem!=null
  val playPause=c.isCommandAvailable(Player.COMMAND_PLAY_PAUSE) && hasItem
  state=RadioState(verified=true,connected=true,title=title,subtitle=subtitle,artwork=lastBitmap,
   playing=c.playWhenReady && c.playbackState!=Player.STATE_IDLE && c.playbackState!=Player.STATE_ENDED,
   canPlay=playPause && (c.playbackState!=Player.STATE_IDLE || c.isCommandAvailable(Player.COMMAND_PREPARE)),canPause=playPause,
   canStop=hasItem && c.isCommandAvailable(Player.COMMAND_STOP),
   canPrevious=c.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM) && c.hasPreviousMediaItem(),
   canNext=c.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM) && c.hasNextMediaItem(),audible=c.isPlaying)
 }
 fun toggle() {
  val c=controller ?: return
  if(state.playing && state.canPause) c.pause()
  else if(state.canPlay) { if(c.playbackState==Player.STATE_IDLE) c.prepare(); c.play() }
 }
 fun stop() { val c=controller ?: return; if(state.canStop) { if(state.canPause)c.pause();c.stop() } }
 fun previous() { refresh();if(state.canPrevious)controller?.seekToPreviousMediaItem() }
 fun next() { refresh();if(state.canNext)controller?.seekToNextMediaItem() }
}
