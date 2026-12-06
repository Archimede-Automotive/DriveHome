package com.archimede.drivehome

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal object PublicAudioPolicy {
 const val MAX_APPS=4
 private val excluded=setOf("com.archimede.drivehome","com.archimede.drivewave","com.archimede.drivemusic","com.tamalut.radio")
 fun allowed(pkg:String)=pkg.isNotBlank()&&pkg !in excluded
 fun approval(pkg:String,signer:String):String?=if(allowed(pkg)&&signer.matches(Regex("[a-f0-9]{64}")))"$pkg|$signer" else null
 fun approvals(saved:Set<String>):Map<String,String> = saved.sorted().mapNotNull{entry->
  val fields=entry.split('|')
  if(fields.size==2&&approval(fields[0],fields[1])==entry)fields[0] to fields[1] else null
 }.distinctBy{it.first}.take(MAX_APPS).toMap()
 /** Explicit selection is retained unless a real playback start is observed.
  * A disconnect is not a pause; unobserved sources never fabricate playback. */
 fun choose(available:Set<String>,selected:String?,observed:Map<String,Boolean>,previous:Map<String,Boolean>):String? {
  val current=selected?.takeIf{it in available}
  val playing=observed.filter{it.key in available&&it.value}.keys
  val started=playing.filter{previous[it]==false}
  if(started.size==1)return started.first()
  if(started.size>1)return current?.takeIf{it in started}?:started.sorted().first()
  if(current!=null&&current !in observed)return current
  val newlySeen=playing.filter{it !in previous}
  if(newlySeen.size==1&&current !in playing)return newlySeen.first()
  if(current!=null)return current
  return playing.sorted().firstOrNull()?:available.sorted().firstOrNull()
 }
}

/** Only exported, documented media service actions on user-approved visible packages.
 * No global active-session enumeration and no notification access. */
internal fun publicMediaComponent(context:Context,pkg:String):ComponentName? {
 if(!PublicAudioPolicy.allowed(pkg))return null
 val actions=listOf("androidx.media3.session.MediaLibraryService","androidx.media3.session.MediaSessionService","android.media.browse.MediaBrowserService")
 for(action in actions){
  val services=runCatching{context.packageManager.queryIntentServices(Intent(action).setPackage(pkg),0)}.getOrDefault(emptyList())
  val match=services.mapNotNull{it.serviceInfo}.filter{it.packageName==pkg&&it.exported&&it.enabled}.sortedBy{it.name}.firstOrNull()
  if(match!=null)return ComponentName(pkg,match.name)
 }
 return null
}

@Composable internal fun rememberPublicAudioSessions(approved:Map<String,String>,installed:Set<String>):Map<String,DriveWaveSession>{
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 val sessions=remember(context,approved,installed){
  approved.mapNotNull{(pkg,signer)->
   if(pkg !in installed||!hasExactSigner(context,pkg,signer))null
   else publicMediaComponent(context,pkg)?.let{pkg to DriveWaveSession(context,peer=null,externalComponent=it,externalSigner=signer)}
  }.toMap()
 }
 DisposableEffect(lifecycle,sessions){
  val observer=LifecycleEventObserver{_,event->when(event){
   Lifecycle.Event.ON_START->sessions.values.forEach{it.start()}
   Lifecycle.Event.ON_STOP->sessions.values.forEach{it.close()}
   else->Unit
  }}
  lifecycle.addObserver(observer)
  if(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))sessions.values.forEach{it.start()}
  onDispose{lifecycle.removeObserver(observer);sessions.values.forEach{it.close()}}
 }
 return sessions
}
