package com.archimede.drivehome

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
 // Inspection is read-only, including the historical exclusion; never grants control.
 fun inspectable(pkg:String)=allowed(pkg)||pkg=="com.tamalut.radio"
 fun confirmedFm(pkg:String,savedSigner:String?,actualSigner:String?):Boolean=
  allowed(pkg)&&savedSigner!=null&&savedSigner.matches(Regex("[a-f0-9]{64}"))&&savedSigner==actualSigner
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

/** Local facts, not permission to connect. No package enumeration beyond the launchable app chosen by the user. */
internal data class PublicMediaService(val component:ComponentName,val action:String,val exported:Boolean,val enabled:Boolean,val permission:String?,val permitted:Boolean){
 val connectable get()=exported&&enabled&&permitted
}
internal data class PublicMediaInspection(val pkg:String,val version:String?,val signer:String?,val services:List<PublicMediaService>)
private val mediaActions=listOf("androidx.media3.session.MediaLibraryService","androidx.media3.session.MediaSessionService","android.media.browse.MediaBrowserService")

@Suppress("DEPRECATION")
internal fun inspectPublicMedia(context:Context,pkg:String):PublicMediaInspection{
 val pm=context.packageManager
 val version=runCatching{pm.getPackageInfo(pkg,0).versionName}.getOrNull()
 val services=mediaActions.flatMap{action->
  val matches=runCatching{pm.queryIntentServices(Intent(action).setPackage(pkg),PackageManager.MATCH_DISABLED_COMPONENTS)}.getOrDefault(emptyList())
  matches.mapNotNull{it.serviceInfo}.filter{it.packageName==pkg}.sortedBy{it.name}.map{info->
   val permission=info.permission
   PublicMediaService(ComponentName(pkg,info.name),action,info.exported,info.enabled&&info.applicationInfo.enabled,permission,
    permission.isNullOrEmpty()||context.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED)
  }
 }
 return PublicMediaInspection(pkg,version,installedSigner(context,pkg),services)
}

/** Deterministic bounded fallback among eligible services of the SAME approved package.
 * Media3 SessionToken supports both native Media3 and legacy MediaBrowserService.
 */
internal fun publicMediaComponents(context:Context,pkg:String):List<ComponentName>{
 if(!PublicAudioPolicy.allowed(pkg))return emptyList()
 return inspectPublicMedia(context,pkg).services.filter{it.connectable}.map{it.component}.distinct().take(4)
}

@Composable internal fun rememberPublicAudioSessions(approved:Map<String,String>,installed:Set<String>,revision:Int):Map<String,DriveWaveSession>{
 val context=LocalContext.current
 val lifecycle=LocalLifecycleOwner.current.lifecycle
 val sessions=remember(context,approved,installed,revision){
  approved.mapNotNull{(pkg,signer)->
   if(pkg !in installed||!hasExactSigner(context,pkg,signer))null
   else publicMediaComponents(context,pkg).takeIf{it.isNotEmpty()}?.let{pkg to DriveWaveSession(context,peer=null,externalComponent=it.first(),externalSigner=signer,externalComponents=it)}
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
