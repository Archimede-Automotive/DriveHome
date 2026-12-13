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
 val canStop:Boolean=false,val canPrevious:Boolean=false,val canNext:Boolean=false,val audible:Boolean=false,
 val serviceComponent:String?=null
)
internal class DriveWaveSession(
 private val context:Context,
 private val peer:AudioPeer?=AudioPeer.WAVE,
 private val externalComponent:ComponentName?=null,
 private val externalSigner:String?=null,
 private val externalComponents:List<ComponentName> = emptyList()
) {
 private val external=peer==null
 private val firstComponent=if(peer!=null)ComponentName(peer.pkg,peer.service) else requireNotNull(externalComponent)
 private val pkg=firstComponent.packageName
 private val candidates=if(external)(listOf(firstComponent)+externalComponents).filter{it.packageName==pkg}.distinct().take(4) else listOf(firstComponent)
 private var candidateIndex=0
 private val component get()=candidates[candidateIndex]
 private var timeout:Runnable?=null
 private fun cancelTimeout(){timeout?.let{handler.removeCallbacks(it)};timeout=null}
 private fun connectionFailed(){
  cancelTimeout()
  if(external&&candidateIndex+1<candidates.size&&active){
   candidateIndex++
   handler.removeCallbacks(retry)
   handler.post(retry)
  }else{
   candidateIndex=0
   retryConnection()
  }
 }
 private fun trusted()=(if(peer!=null)peer.signer else externalSigner)?.let{hasExactSigner(context,pkg,it)}==true
 private var future:ListenableFuture<MediaController>?=null
 private var controller:MediaController?=null
 private var active=false
 private val handler=android.os.Handler(android.os.Looper.getMainLooper())
 private val retry=Runnable { if(active && controller==null && future==null) connect() }
 private var failures=0
 private fun retryConnection(){handler.removeCallbacks(retry);failures++;if(active&&(!external||failures<=3))handler.postDelayed(retry,if(external)30_000L else 3000L)}
 var state by mutableStateOf(RadioState())
  private set
 private val playerListener=object:Player.Listener {
  override fun onEvents(player:Player,events:Player.Events) { refresh() }
 }
 fun start() {
  if(active) return
  active=true
  failures=0
  candidateIndex=0
  connect()
 }
 private fun connect() {
  val verified=trusted()
  state=RadioState(verified=verified,serviceComponent=if(external)component.flattenToShortString() else null)
  if(!verified || !active) return
  if(external&&component !in publicMediaComponents(context,pkg)){connectionFailed();return}
  try {
   val token=SessionToken(context,component)
   val pending=MediaController.Builder(context,token).setListener(object:MediaController.Listener {
    override fun onDisconnected(c:MediaController) {
     if(controller===c) {
      c.removeListener(playerListener)
      controller=null
      future?.let{MediaController.releaseFuture(it)}
      future=null
      cancelTimeout()
      state=RadioState(verified=trusted(),serviceComponent=if(external)component.flattenToShortString() else null)
      lastArtwork=null;lastBitmap=null
      if(external)connectionFailed()else retryConnection()
     }
    }
   }).buildAsync()
   future=pending
   if(external){
    val deadline=Runnable{
     if(active&&future===pending&&controller==null){
      future=null
      MediaController.releaseFuture(pending)
      state=RadioState(verified=trusted(),serviceComponent=component.flattenToShortString())
      connectionFailed()
     }
    }
    timeout=deadline
    handler.postDelayed(deadline,8_000L)
   }
   pending.addListener({
    if(active && future===pending) {
     cancelTimeout()
     val c=runCatching{pending.get()}.getOrNull()
     if(c!=null && trusted() && (!external||c.isConnected)) {
      controller=c
      failures=0
      c.addListener(playerListener)
      refresh()
     } else {
      future=null
      MediaController.releaseFuture(pending)
      state=RadioState(verified=trusted(),serviceComponent=if(external)component.flattenToShortString() else null)
      connectionFailed()
     }
    }
   },ContextCompat.getMainExecutor(context))
  } catch (_:Exception) { cancelTimeout();future?.let{MediaController.releaseFuture(it)};future=null;state=RadioState(verified=trusted(),serviceComponent=if(external)component.flattenToShortString() else null);connectionFailed() }
 }
 fun close() {
  active=false
  cancelTimeout()
  handler.removeCallbacks(retry)
  controller?.removeListener(playerListener)
  controller=null
  future?.let{MediaController.releaseFuture(it)}
  future=null
  state=RadioState()
  lastArtwork=null;lastBitmap=null
 }
 private var lastArtwork:ByteArray?=null
 private var lastBitmap:Bitmap?=null
 private fun refresh() {
  val c=controller ?: return
  if(!trusted()){close();return}
  val metadata=if(c.isCommandAvailable(Player.COMMAND_GET_METADATA))c.mediaMetadata else androidx.media3.common.MediaMetadata.EMPTY
  val item=if(c.isCommandAvailable(Player.COMMAND_GET_CURRENT_MEDIA_ITEM))c.currentMediaItem else null
  val itemMetadata=if(external)item?.mediaMetadata else null
  val bytes=metadata.artworkData?:itemMetadata?.artworkData
  if(!java.util.Arrays.equals(lastArtwork,bytes)) {
   lastArtwork=bytes?.takeIf{it.size<=2_000_000}
   lastBitmap=if(bytes!=null && bytes.size<=2_000_000) runCatching {
    val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,opts)
    require(opts.outWidth in 1..8192 && opts.outHeight in 1..8192)
    var sample=1
    while(maxOf(opts.outWidth,opts.outHeight)/sample>256) sample*=2
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply{inSampleSize=sample})
   }.getOrNull() else null
  }
  val title=(metadata.title ?: metadata.displayTitle ?: item?.mediaMetadata?.title ?: item?.mediaMetadata?.displayTitle)?.toString()?.filterNot{it.isISOControl()}?.take(160)?.takeIf{it.isNotBlank()}
  val subtitle=(metadata.artist ?: metadata.subtitle ?: itemMetadata?.artist ?: itemMetadata?.subtitle ?: itemMetadata?.albumTitle)?.toString()?.filterNot{it.isISOControl()}?.take(160)?.takeIf{it.isNotBlank() && it!=title}
  val hasItem=item!=null
  val playPause=ExternalTransportPolicy.playPause(external,hasItem,c.isCommandAvailable(Player.COMMAND_PLAY_PAUSE))
  val previous=c.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)&&(if(external) !c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)||c.hasPreviousMediaItem() else c.hasPreviousMediaItem())
  val next=c.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)&&(if(external) !c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)||c.hasNextMediaItem() else c.hasNextMediaItem())
  state=RadioState(verified=true,connected=true,title=title,subtitle=subtitle,artwork=lastBitmap,
   playing=c.playWhenReady && c.playbackState!=Player.STATE_IDLE && c.playbackState!=Player.STATE_ENDED,
   canPlay=playPause && (external||c.playbackState!=Player.STATE_IDLE || c.isCommandAvailable(Player.COMMAND_PREPARE)),canPause=playPause,
   canStop=ExternalTransportPolicy.stop(external,hasItem,c.isCommandAvailable(Player.COMMAND_STOP)),
   canPrevious=previous||(external&&c.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS)),
   canNext=next||(external&&c.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT)),audible=c.isPlaying,
   serviceComponent=if(external)component.flattenToShortString() else null)
 }
 fun toggle() {
  refresh()
  val c=controller ?: return
  if(state.playing && state.canPause) c.pause()
  else if(state.canPlay) { if(peer==AudioPeer.MUSIC&&c.playbackState==Player.STATE_IDLE&&c.isCommandAvailable(Player.COMMAND_PREPARE)) c.prepare(); c.play() }
 }
 fun stop() { refresh();val c=controller ?: return; if(state.canStop) { if(!external&&state.canPause)c.pause();c.stop() } }
 fun previous() { refresh();val c=controller?:return;if(state.canPrevious){if(c.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)&&(!c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)||c.hasPreviousMediaItem()))c.seekToPreviousMediaItem() else if(external&&c.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS))c.seekToPrevious()} }
 fun next() { refresh();val c=controller?:return;if(state.canNext){if(c.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)&&(!c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)||c.hasNextMediaItem()))c.seekToNextMediaItem() else if(external&&c.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT))c.seekToNext()} }
}
