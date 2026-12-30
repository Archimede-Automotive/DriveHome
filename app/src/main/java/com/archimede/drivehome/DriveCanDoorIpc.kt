package com.archimede.drivehome

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import com.archimede.vehicle.ipc.*
import java.util.concurrent.Executors

/** Main-thread lifecycle and watchdog, one off-main Binder read at a time.
 * No acquisition, OEM calls, writes, broadcast receiver or network. */
internal class DriveCanDoorIpc(
    context: Context, private val provider: DoorStatusProvider,
    private val changed: (DoorSnapshot) -> Unit
) {
    private val app = context.applicationContext
    private val component = ComponentName(CAN_PACKAGE,CAN_SERVICE)
    private val handler = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var active = false
    private var binding: Binding? = null
    private var inFlight = false
    private var nextBind = 0L
    private var nextRead = 0L
    private var lastResponse = 0L

    private fun endpointUid(): Int? = DriveCanPeerGate.verifiedEndpointUid(app)

    private inner class Binding(val uid: Int, val started: Long) : ServiceConnection {
        var registered = false
        var remote: IBinder? = null
        var consumer: DriveCanDoorConsumer? = null
        val death = IBinder.DeathRecipient { handler.post { if(binding === this) drop() } }
        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            if (binding !== this || !active) return
            if (name != component || endpointUid() != uid ||
                !runCatching { service.linkToDeath(death,0); true }.getOrDefault(false)) {
                drop(); return
            }
            remote = service
            consumer = DriveCanDoorConsumer(provider)
            nextRead = 0L
        }
        override fun onServiceDisconnected(name: ComponentName) { if(binding === this) drop() }
        override fun onBindingDied(name: ComponentName) { if(binding === this) drop() }
        override fun onNullBinding(name: ComponentName) { if(binding === this) drop() }
    }

    fun start() {
        if (active) return
        active = true
        nextBind = 0L
        handler.post(tick)
    }
    fun stop() {
        active = false
        handler.removeCallbacks(tick)
        drop()
    }
    fun close() { stop(); worker.shutdownNow() }

    private fun drop() {
        val old = binding
        binding = null
        lastResponse = 0L
        nextBind = SystemClock.elapsedRealtime() + 2000L
        old?.consumer?.disconnect()
        old?.let { retired -> retired.remote?.let { runCatching { it.unlinkToDeath(retired.death,0) } } }
        if (old?.registered == true) runCatching { app.unbindService(old) }
        changed(provider.read(SystemClock.elapsedRealtime()))
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!active) return
            val now = SystemClock.elapsedRealtime()
            val b = binding
            if (b == null && !inFlight && now >= nextBind) {
                val uid = endpointUid()
                if (uid == null) nextBind = now + 2000L
                else {
                    val candidate = Binding(uid,now)
                    binding = candidate
                    candidate.registered = runCatching {
                        app.bindService(Intent().setComponent(component),candidate,Context.BIND_AUTO_CREATE)
                    }.getOrDefault(false)
                    if (!candidate.registered) drop()
                }
            } else if (b != null) {
                val deadlineBase = if (lastResponse > 0) lastResponse else b.started
                if (now < deadlineBase || now - deadlineBase > DOOR_MAX_AGE_MS) drop()
                else if (b.remote != null && !inFlight && now >= nextRead) read(b,now)
            }
            changed(provider.read(now))
            handler.postDelayed(this,250L)
        }
    }

    private fun read(b: Binding, now: Long) {
        val binder = b.remote ?: return
        inFlight = true
        nextRead = now + 1000L
        worker.execute {
            val frame = runCatching {
                if (endpointUid() != b.uid || !binder.isBinderAlive) return@runCatching null
                val reply = IDoorStatus.Stub.asInterface(binder).readSnapshot(2)
                if (endpointUid() != b.uid || !binder.isBinderAlive) return@runCatching null
                DoorWireV2.decode(reply.keySet().associateWith { reply.get(it) })
            }.getOrNull()
            handler.post {
                inFlight = false
                if (!active || binding !== b) return@post
                val received = SystemClock.elapsedRealtime()
                val base = if (lastResponse > 0) lastResponse else b.started
                if (received < base || received - base > DOOR_MAX_AGE_MS || frame == null ||
                    endpointUid() != b.uid || b.consumer?.receive(frame,received) != true) drop()
                else {
                    lastResponse = received
                    changed(provider.read(received))
                }
            }
        }
    }
}
