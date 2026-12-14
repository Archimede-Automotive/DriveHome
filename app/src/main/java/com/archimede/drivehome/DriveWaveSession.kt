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
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

data class RadioState(
 val verified:Boolean=false,val connected:Boolean=false,
 val title:String?=null,val subtitle:String?=null,val artwork:Bitmap?=null,
 val playing:Boolean=false,val canPlay:Boolean=false,val canPause:Boolean=false,
 val canStop:Boolean=false,val canPrevious:Boolean=false,val canNext:Boolean=false,val audible:Boolean=false,
 val serviceComponent:String?=null,
 val connectionDiagnostic:String?=null,val navigationDiagnostic:String?=null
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
 private var lastConnectionFailure:String?=null
 private val reconcile=Runnable { if(active&&external&&controller!=null) refresh() }
 private fun cancelReconcile(){handler.removeCallbacks(reconcile)}
 private fun scheduleReconcile(){if(external&&active){cancelReconcile();handler.postDelayed(reconcile,350L)}}
 private fun diagnostic(status:String):String?=if(external) listOfNotNull(status,lastConnectionFailure).joinToString(" | ") else null
 private fun failedState(reason:String){
  if(external)lastConnectionFailure=reason
  state=RadioState(verified=trusted(),serviceComponent=if(external)component.flattenToShortString() else null,connectionDiagnostic=diagnostic("FAILED"))
 }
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
  override fun onAvailableCommandsChanged(availableCommands:Player.Commands) { if(external) scheduleReconcile() }
  override fun onTimelineChanged(timeline:Timeline,reason:Int) { if(external) scheduleReconcile() }
 }
 fun start() {
  if(active) return
  active=true
  failures=0
  candidateIndex=0
  lastConnectionFailure=null
  connect()
 }
 private fun connect() {
  val verified=trusted()
  state=RadioState(verified=verified,serviceComponent=if(external)component.flattenToShortString() else null,connectionDiagnostic=diagnostic(if(verified) "CONNECTING" else "TRUST_MISMATCH"))
  if(!verified || !active) return
  if(external&&component !in publicMediaComponents(context,pkg)){failedState("SERVICE_NOT_ELIGIBLE");connectionFailed();return}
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
      cancelReconcile()
      failedState("DISCONNECTED")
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
      failedState("TIMEOUT_8S")
      connectionFailed()
     }
    }
    timeout=deadline
    handler.postDelayed(deadline,8_000L)
   }
   pending.addListener({
    if(active && future===pending) {
     cancelTimeout()
     val result=runCatching{pending.get()}
     val c=result.getOrNull()
     if(c!=null && trusted() && (!external||c.isConnected)) {
      controller=c
      failures=0
      lastConnectionFailure=null
      c.addListener(playerListener)
      refresh()
      scheduleReconcile()
     } else {
      future=null
      MediaController.releaseFuture(pending)
      val reason=when {
       !trusted()->"TRUST_MISMATCH"
       result.isFailure->ConnectionDiagnostics.failure("FUTURE",result.exceptionOrNull())
       else->"CONTROLLER_NOT_CONNECTED"
      }
      failedState(reason)
      connectionFailed()
     }
    }
   },ContextCompat.getMainExecutor(context))
  } catch (e:Exception) { cancelTimeout();future?.let{MediaController.releaseFuture(it)};future=null;failedState(ConnectionDiagnostics.failure("BUILD",e));connectionFailed() }
 }
 fun close() {
  active=false
  cancelTimeout()
  cancelReconcile()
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
  val previous=if(external) navigation(c,false)!=NavigationAction.NONE else c.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)&&c.hasPreviousMediaItem()
  val next=if(external) navigation(c,true)!=NavigationAction.NONE else c.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)&&c.hasNextMediaItem()
  state=RadioState(verified=true,connected=true,title=title,subtitle=subtitle,artwork=lastBitmap,
   playing=c.playWhenReady && c.playbackState!=Player.STATE_IDLE && c.playbackState!=Player.STATE_ENDED,
   canPlay=playPause && (external||c.playbackState!=Player.STATE_IDLE || c.isCommandAvailable(Player.COMMAND_PREPARE)),canPause=playPause,
   canStop=ExternalTransportPolicy.stop(external,hasItem,c.isCommandAvailable(Player.COMMAND_STOP)),
   canPrevious=previous,
   canNext=next,audible=c.isPlaying,
   serviceComponent=if(external)component.flattenToShortString() else null,
   connectionDiagnostic=diagnostic("CONNECTED"),navigationDiagnostic=if(external) navigationDetails(c) else null)
 }
 /** Read-only presentation snapshot for the Media page, not a second player. */
 fun presentation():MediaPresentation {
  val c=controller?:return MediaPresentation()
  if(!trusted()||!state.connected)return MediaPresentation()
  val metadata=if(c.isCommandAvailable(Player.COMMAND_GET_METADATA))c.mediaMetadata else androidx.media3.common.MediaMetadata.EMPTY
  val item=if(c.isCommandAvailable(Player.COMMAND_GET_CURRENT_MEDIA_ITEM))c.currentMediaItem else null
  fun clean(value:CharSequence?)=value?.toString()?.filterNot{it.isISOControl()}?.take(160)?.takeIf{it.isNotBlank()}
  val duration=if(item!=null)c.duration.takeIf{it>0L} else null
  val position=if(duration!=null)c.currentPosition.takeIf{it>=0L}?.coerceAtMost(duration) else null
  return MediaPresentation(clean(metadata.artist?:item?.mediaMetadata?.artist),
   clean(metadata.albumTitle?:item?.mediaMetadata?.albumTitle),position,duration,
   if(item!=null&&c.isCommandAvailable(Player.COMMAND_SET_REPEAT_MODE))c.repeatMode else null,
   if(item!=null&&c.isCommandAvailable(Player.COMMAND_SET_SHUFFLE_MODE))c.shuffleModeEnabled else null)
 }
 fun cycleRepeat() {
  val c=controller?:return
  val mode=presentation().repeatMode?:return
  if(c.isCommandAvailable(Player.COMMAND_SET_REPEAT_MODE))c.repeatMode=when(mode){
   Player.REPEAT_MODE_OFF->Player.REPEAT_MODE_ALL
   Player.REPEAT_MODE_ALL->Player.REPEAT_MODE_ONE
   else->Player.REPEAT_MODE_OFF
  }
 }
 fun toggleShuffle() {
  val c=controller?:return
  val enabled=presentation().shuffleEnabled?:return
  if(c.isCommandAvailable(Player.COMMAND_SET_SHUFFLE_MODE))c.shuffleModeEnabled=!enabled
 }
 fun toggle() {
  refresh()
  val c=controller ?: return
  if(state.playing && state.canPause) c.pause()
  else if(state.canPlay) { if(peer==AudioPeer.MUSIC&&c.playbackState==Player.STATE_IDLE&&c.isCommandAvailable(Player.COMMAND_PREPARE)) c.prepare(); c.play() }
 }
 fun stop() { refresh();val c=controller ?: return; if(state.canStop) { if(!external&&state.canPause)c.pause();c.stop() } }
 private fun navigation(c:MediaController,next:Boolean):NavigationAction {
  val timeline=c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)
  return ExternalTransportPolicy.navigation(
   c.isCommandAvailable(if(next)Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM else Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM),
   c.isCommandAvailable(if(next)Player.COMMAND_SEEK_TO_NEXT else Player.COMMAND_SEEK_TO_PREVIOUS),
   timeline, timeline&&(if(next)c.hasNextMediaItem() else c.hasPreviousMediaItem()))
 }
 private fun navigationDetails(c:MediaController):String {
  val timeline=c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)
  val size=if(timeline)c.currentTimeline.windowCount.toString() else "UNAVAILABLE"
  return "Timeline=$size | Prev=${navigation(c,false)} | Next=${navigation(c,true)}"
 }
 fun previous() {
  refresh();val c=controller?:return
  if(!state.canPrevious)return
  if(!external){if(c.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)&&(!c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)||c.hasPreviousMediaItem()))c.seekToPreviousMediaItem();return}
  when(navigation(c,false)){NavigationAction.ITEM->c.seekToPreviousMediaItem();NavigationAction.GENERIC->c.seekToPrevious();NavigationAction.NONE->Unit}
 }
 fun next() {
  refresh();val c=controller?:return
  if(!state.canNext)return
  if(!external){if(c.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)&&(!c.isCommandAvailable(Player.COMMAND_GET_TIMELINE)||c.hasNextMediaItem()))c.seekToNextMediaItem();return}
  when(navigation(c,true)){NavigationAction.ITEM->c.seekToNextMediaItem();NavigationAction.GENERIC->c.seekToNext();NavigationAction.NONE->Unit}
 }
}
