package com.archimede.drivehome

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.SystemClock
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

internal object NavPreviewPolicy {
    const val PACKAGE = "com.archimede.drivenav"
    const val SERVICE = "com.archimede.drivenav.HomeLinkService"
    const val SIGNER = "fbdf6057fdf2f55bab8a8664bf565e2354168b7be6285c09512dc6b60c4adcc2"
    const val STALE_MS = 3000L
    fun fresh(stamp: Long, now: Long) = stamp > 0L && now >= stamp && now-stamp <= STALE_MS
    fun accepts(seq:Long,stamp:Long,lastSeq:Long,now:Long) = seq >= 0L && seq > lastSeq && fresh(stamp,now)
    fun surfaceAllowed(w: Int,h: Int,dpi: Int) = w in 100..2048 && h in 100..2048 &&
        w.toLong()*h <= 2_500_000L && dpi in 80..640
    fun trusted(uid:Int, actualUid:Int, packages:List<String>, signer:String?) =
        uid >= 0 && uid == actualUid && packages == listOf(PACKAGE) && signer == SIGNER
}
internal data class NavPreviewState(val map:String,val nav:String,
    val instruction:String?,val manoeuvreM:Int?,val remainingS:Int?,val maneuver:String?=null)

/** Only the released DriveNav 0.3.36 peer owns the map; Home receives no stored coordinates. */
private class NavPreviewClient(private val context:Context) {
    var state by mutableStateOf<NavPreviewState?>(null); private set
    var status by mutableStateOf("DriveNav non collegato"); private set
    private val handler=Handler(Looper.getMainLooper())
    private var service:Messenger?=null
    private var connection:ServiceConnection?=null
    private var incoming:Messenger?=null
    private var welcome=false
    private var visible=false
    private var peerUid=-1
    private var epoch=0L
    private var retry=0
    private var lastSeq=-1L
    private var lastStamp=-1L
    private val expiry=Runnable{expire(SystemClock.elapsedRealtime())}
    private var surface:Surface?=null
    private var width=0
    private var height=0
    private var density=160
    private var theme="night"

    private fun peer(uid:Int):Boolean=runCatching {
        val pm=context.packageManager
        val app=pm.getApplicationInfo(NavPreviewPolicy.PACKAGE,0)
        val info=pm.getServiceInfo(ComponentName(NavPreviewPolicy.PACKAGE,NavPreviewPolicy.SERVICE),0)
        info.exported && info.enabled && app.enabled && info.applicationInfo.uid==app.uid &&
            info.packageName==NavPreviewPolicy.PACKAGE && info.name==NavPreviewPolicy.SERVICE &&
            NavPreviewPolicy.trusted(uid,app.uid,pm.getPackagesForUid(uid)?.toList().orEmpty(),
                installedSigner(context,NavPreviewPolicy.PACKAGE))
    }.getOrDefault(false)
    private fun send(what:Int,data:Bundle=Bundle()) {
        val target=service ?: return
        val receiver=incoming ?: return
        if(!peer(peerUid)){close();return}
        if(runCatching { target.send(Message.obtain(null,what).apply{this.data=data;replyTo=receiver}) }.isFailure) close()
    }
    fun setTheme(dark:Boolean) {
        val next=if(dark)"night" else "day"
        if(next==theme)return
        theme=next
        if(welcome)send(4,Bundle().apply{putString("theme",theme)})
    }
    fun start() {
        if(visible)return
        visible=true;retry=0;connect()
    }
    private fun connect() {
        if(!visible||connection!=null)return
        val uid=runCatching{context.packageManager.getApplicationInfo(NavPreviewPolicy.PACKAGE,0).uid}.getOrDefault(-1)
        if(!peer(uid)){status="DriveNav non disponibile o firma non verificata";return}
        // Signed Home is required by DriveNav; debug builds never bypass the peer gate.
        if(installedSigner(context,context.packageName)!="a75e87839f49a5def15ae0b6ead62c6c631bba1b4be4d084d48e4422f887ab24"){
            status="Anteprima disponibile nella build firmata";return
        }
        peerUid=uid;val generation=++epoch
        incoming=Messenger(object:Handler(Looper.getMainLooper()){
            override fun handleMessage(msg:Message) {
                if(generation!=epoch||!visible||!peer(msg.sendingUid)||msg.sendingUid!=peerUid)return
                val b=msg.data
                if(b.getInt("protocol",0)!=1){close();return}
                when(msg.what){
                    101 -> {welcome=true;status="Caricamento mappa";send(5,Bundle().apply{putBoolean("visible",true)});attach()}
                    103 -> {close();status="DriveNav: collegamento non disponibile"}
                    102 -> if(welcome){
                        val stamp=b.getLong("atElapsedMs",-1);val seq=b.getLong("seq",-1)
                        if(!NavPreviewPolicy.accepts(seq,stamp,lastSeq,SystemClock.elapsedRealtime()))return
                        val map=b.getString("map").orEmpty()
                        val nav=b.getString("nav").orEmpty()
                        if(map !in setOf("NO_SURFACE","LOADING","READY","NO_MAP","ERROR")||
                           nav !in setOf("IDLE","NAVIGATING","REROUTING","OFF_ROUTE","VERIFYING","WAITING_GPS","ARRIVED")){
                            close();return
                        }
                        val active=nav=="NAVIGATING"
                        lastSeq=seq;lastStamp=stamp
                        state=NavPreviewState(map,nav,
                            b.getString("instruction")?.take(160)?.takeIf{active},
                            b.getInt("maneuverM",-1).takeIf{active&&it>=0},
                            b.getInt("remainingS",-1).takeIf{active&&it>=0},b.getString("maneuver")?.takeIf{active})
                        scheduleExpiry()
                    }
                }
            }
        })
        val c=object:ServiceConnection{
            override fun onServiceConnected(name:ComponentName,binder:IBinder){
                if(generation!=epoch||!visible)return
                if(name.packageName!=NavPreviewPolicy.PACKAGE||name.className!=NavPreviewPolicy.SERVICE||!peer(peerUid)){close();return}
                service=Messenger(binder)
                send(1,Bundle().apply{putInt("protocol",1);putString("theme",theme)})
            }
            override fun onServiceDisconnected(name:ComponentName){if(generation==epoch) lost()}
            override fun onBindingDied(name:ComponentName){if(generation==epoch) lost()}
            override fun onNullBinding(name:ComponentName){if(generation==epoch)close()}
        }
        connection=c;status="Collegamento DriveNav"
        var flags=Context.BIND_AUTO_CREATE
        if(Build.VERSION.SDK_INT>=29)flags=flags or Context.BIND_INCLUDE_CAPABILITIES
        if(!runCatching{context.bindService(Intent("com.archimede.drivenav.HOME_LINK")
                .setClassName(NavPreviewPolicy.PACKAGE,NavPreviewPolicy.SERVICE),c,flags)}.getOrDefault(false)){
            connection=null;close()
        }else handler.postDelayed({if(visible&&generation==epoch&&state==null)lost()},5000)
    }
    private fun lost(){
        close()
        if(visible&&retry++<1){
            val generation=epoch
            handler.postDelayed({if(visible&&epoch==generation)connect()},2000)
        }
    }
    private fun close(){
        handler.removeCallbacksAndMessages(null)
        lastSeq=-1L;lastStamp=-1L
        epoch++;val old=connection;connection=null
        service=null;incoming=null;welcome=false;state=null;peerUid=-1;status="DriveNav non collegato"
        if(old!=null)runCatching{context.unbindService(old)}
    }
    fun stop(){
        visible=false
        if(welcome){send(5,Bundle().apply{putBoolean("visible",false)});send(3);send(7)}
        handler.removeCallbacksAndMessages(null);close()
    }
    private fun scheduleExpiry(){
        handler.removeCallbacks(expiry)
        if(visible && lastStamp>0L)handler.postDelayed(expiry,(NavPreviewPolicy.STALE_MS+1L-(SystemClock.elapsedRealtime()-lastStamp)).coerceAtLeast(1L))
    }
    private fun expire(now:Long){
        if(!visible||lastStamp<=0L)return
        if(!NavPreviewPolicy.fresh(lastStamp,now))lost() else scheduleExpiry()
    }
    fun setSurface(value:Surface?,w:Int=0,h:Int=0,dpi:Int=160) {
        surface=value;width=w;height=h;density=dpi
        if(value==null){if(welcome)send(3)}else if(welcome)attach()
    }
    private fun attach(){
        val s=surface?.takeIf{it.isValid} ?: return
        if(!NavPreviewPolicy.surfaceAllowed(width,height,density))return
        send(2,Bundle().apply{putParcelable("surface",s);putInt("width",width);putInt("height",height);putInt("densityDpi",density);putString("theme",theme)})
    }
    fun openActiveJourney(){
        // Idle map is not an app-launch shortcut. Explicit favorites and Apps stay unchanged.
        if(state?.nav !in setOf("NAVIGATING","REROUTING","OFF_ROUTE","VERIFYING","WAITING_GPS")||
           !NavPreviewPolicy.fresh(lastStamp,SystemClock.elapsedRealtime()))return
        if(!peer(runCatching{context.packageManager.getApplicationInfo(NavPreviewPolicy.PACKAGE,0).uid}.getOrDefault(-1)))return
        context.packageManager.getLaunchIntentForPackage(NavPreviewPolicy.PACKAGE)?.let{runCatching{context.launchExternalActivity(it)}}
    }
}
@Composable internal fun NavPreview(dark:Boolean,modifier:Modifier=Modifier,idleControls:(@Composable ()->Unit)?=null,course:(@Composable ()->Unit)?=null,courseAtStart:Boolean=false){
    val context=LocalContext.current
    val owner=LocalLifecycleOwner.current
    val client=remember(context){NavPreviewClient(context)}
    DisposableEffect(client,owner){
        val obs=LifecycleEventObserver{_,event->when(event){
            Lifecycle.Event.ON_START->client.start()
            Lifecycle.Event.ON_STOP,Lifecycle.Event.ON_DESTROY->client.stop()
            else->Unit
        }}
        owner.lifecycle.addObserver(obs)
        if(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))client.start()
        onDispose{owner.lifecycle.removeObserver(obs);client.stop()}
    }
    SideEffect{client.setTheme(dark)}
    val state=client.state
    Box(modifier.testTag("v6_nav_preview"),contentAlignment=Alignment.Center){
        AndroidView(factory={ctx->SurfaceView(ctx).apply{
            setZOrderOnTop(false)
            holder.addCallback(object:SurfaceHolder.Callback{
                override fun surfaceCreated(holder:SurfaceHolder)=Unit
                override fun surfaceChanged(holder:SurfaceHolder,format:Int,width:Int,height:Int){
                    client.setSurface(holder.surface,width,height,resources.displayMetrics.densityDpi)
                }
                override fun surfaceDestroyed(holder:SurfaceHolder){client.setSurface(null)}
            })
            setOnClickListener{client.openActiveJourney()}
        }},modifier=Modifier.fillMaxSize())
        if(state?.map!="READY"){
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),contentAlignment=if(idleControls!=null)Alignment.CenterEnd else Alignment.Center){
                Text(if(state?.map=="NO_MAP")"Cartografia DriveNav non installata" else client.status,modifier=if(idleControls!=null)Modifier.fillMaxWidth(.50f).padding(10.dp) else Modifier.padding(6.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }else if(state!=null&&state.instruction!=null){
            Column(Modifier.align(Alignment.TopStart).background(MaterialTheme.colorScheme.surface.copy(alpha=.92f)).padding(6.dp)){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    val arrow=when(state.maneuver){"LEFT","SLIGHT_LEFT","SHARP_LEFT","KEEP_LEFT","EXIT_LEFT"->"↰";"RIGHT","SLIGHT_RIGHT","SHARP_RIGHT","KEEP_RIGHT","EXIT_RIGHT"->"↱";"STRAIGHT"->"↑";"UTURN"->"↶";"ROUNDABOUT"->"⟳";else->null}
                    if(arrow!=null)Text(arrow,style=MaterialTheme.typography.headlineMedium)
                    Column{Text(state.instruction,style=MaterialTheme.typography.titleMedium);state.manoeuvreM?.let{Text("$it m",style=MaterialTheme.typography.titleMedium)}}
                }
                state.remainingS?.let{Text("Arrivo tra ${(it+59)/60} min")}
            }
        }
        if((state?.map!="READY" || state?.instruction==null) && idleControls!=null) {
            Column(Modifier.align(Alignment.TopStart).fillMaxWidth(.46f).padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) { idleControls() }
        }
        if(course!=null) Box(Modifier.align(if(courseAtStart)Alignment.BottomStart else Alignment.BottomEnd).padding(4.dp)) { course() }
    }
}
