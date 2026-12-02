package com.archimede.drivehome

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// No notification content is read or retained. The enabled listener grants access to media sessions.
class MediaAccessService : NotificationListenerService()

data class RadioState(
 val authorized:Boolean=false,val connected:Boolean=false,
 val title:String?=null,val subtitle:String?=null,val artwork:Bitmap?=null,
 val playing:Boolean=false,val canPlay:Boolean=false,val canPause:Boolean=false,
 val canStop:Boolean=false,val canPrevious:Boolean=false,val canNext:Boolean=false
)
class DriveWaveSession(private val context:Context) {
 private val manager=context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
 private val component=ComponentName(context,MediaAccessService::class.java)
 private val handler=Handler(Looper.getMainLooper())
 private var controller:MediaController?=null
 private var listening=false
 private var active=false
 var state by mutableStateOf(RadioState())
  private set
 private val callback=object:MediaController.Callback() {
  override fun onMetadataChanged(metadata:MediaMetadata?) { refresh() }
  override fun onPlaybackStateChanged(playbackState:PlaybackState?) { refresh() }
  override fun onSessionDestroyed() { attach(null); if(active) scan() }
 }
 private val listener=MediaSessionManager.OnActiveSessionsChangedListener { if(active) scan() }
 private val retry=object:Runnable {
  override fun run() {
   if(!active) return
   scan()
   handler.postDelayed(this,2000)
  }
 }
 fun start() {
  if(active) return
  active=true
  retry.run()
 }
 fun close() {
  active=false
  handler.removeCallbacks(retry)
  if(listening) runCatching { manager.removeOnActiveSessionsChangedListener(listener) }
  listening=false
  attach(null)
  state=RadioState(authorized=state.authorized)
 }
 private fun scan() {
  try {
   val sessions=manager.getActiveSessions(component)
   if(!listening) {
    manager.addOnActiveSessionsChangedListener(listener,component,handler)
    listening=true
   }
   state=state.copy(authorized=true)
   attach(sessions.firstOrNull{it.packageName=="com.archimede.drivewave"})
   refresh()
  } catch (_:SecurityException) {
   if(listening) runCatching { manager.removeOnActiveSessionsChangedListener(listener) }
   listening=false
   attach(null)
   state=RadioState()
  }
 }
 private fun attach(next:MediaController?) {
  if(controller?.sessionToken==next?.sessionToken) return
  controller?.unregisterCallback(callback)
  controller=next
  next?.registerCallback(callback,handler)
  refresh()
 }
 private fun refresh() {
  val c=controller
  if(c==null) { state=RadioState(authorized=state.authorized); return }
  val m=c.metadata
  val p=c.playbackState
  val actions=p?.actions ?: 0L
  fun text(key:String)=m?.getText(key)?.toString()?.takeIf{it.isNotBlank()}
  val title=text(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: text(MediaMetadata.METADATA_KEY_TITLE)
  val subtitle=(text(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: text(MediaMetadata.METADATA_KEY_ARTIST))?.takeIf{it!=title}
  state=RadioState(authorized=true,connected=true,title=title,subtitle=subtitle,
   artwork=m?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ART) ?: m?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART),
   playing=p?.state in listOf(PlaybackState.STATE_PLAYING,PlaybackState.STATE_BUFFERING,PlaybackState.STATE_CONNECTING),
   canPlay=hasAction(actions,PlaybackState.ACTION_PLAY) || hasAction(actions,PlaybackState.ACTION_PLAY_PAUSE),
   canPause=hasAction(actions,PlaybackState.ACTION_PAUSE) || hasAction(actions,PlaybackState.ACTION_PLAY_PAUSE),
   canStop=hasAction(actions,PlaybackState.ACTION_STOP),
   canPrevious=hasAction(actions,PlaybackState.ACTION_SKIP_TO_PREVIOUS),
   canNext=hasAction(actions,PlaybackState.ACTION_SKIP_TO_NEXT))
 }
 fun toggle() { val c=controller ?: return; if(state.playing && state.canPause) c.transportControls.pause() else if(!state.playing && state.canPlay) c.transportControls.play() }
 fun stop() { val c=controller ?: return; if(state.canStop) { if(state.canPause) c.transportControls.pause(); c.transportControls.stop() } }
 fun previous() { if(state.canPrevious) controller?.transportControls?.skipToPrevious() }
 fun next() { if(state.canNext) controller?.transportControls?.skipToNext() }
}
fun hasAction(actions:Long,action:Long):Boolean = action!=0L && actions and action == action
