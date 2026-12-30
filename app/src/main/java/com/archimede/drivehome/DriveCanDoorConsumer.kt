package com.archimede.drivehome

/** Canonical DriveCAN v2 full snapshot. This is not a Binder authentication token. */
internal data class DoorWireV2(
    val version: Int, val sessionId: String, val sequence: Long,
    val sourceConnection: String, val cadence: String, val continuity: String,
    val doorIds: List<String>, val support: List<String>, val lastState: List<String>,
    val source: List<String>, val observedElapsedMs: List<Long>
) {
    companion object {
        val fields = setOf("version","sessionId","sequence","sourceConnection","cadence",
            "continuity","doorIds","support","lastState","source","observedElapsedMs")
        /** Strict primitive wire parser. Android transport must decode only these types. */
        fun decode(values: Map<String, Any?>): DoorWireV2? {
            if (values.keys != fields) return null
            fun strings(key: String): List<String>? = (values[key] as? Array<*>)?.let {
                if (it.size != 6 || it.any { item -> item !is String }) null
                else it.map { item -> item as String }
            }
            return DoorWireV2(
                values["version"] as? Int ?: return null,
                values["sessionId"] as? String ?: return null,
                values["sequence"] as? Long ?: return null,
                values["sourceConnection"] as? String ?: return null,
                values["cadence"] as? String ?: return null,
                values["continuity"] as? String ?: return null,
                strings("doorIds") ?: return null, strings("support") ?: return null,
                strings("lastState") ?: return null, strings("source") ?: return null,
                (values["observedElapsedMs"] as? LongArray)?.takeIf { it.size == 6 }?.toList() ?: return null
            )
        }
    }
}

/** One instance per mutually authenticated binding; transport verifies producer before creation. No v1 fallback, no hardware reads. */
internal class DriveCanDoorConsumer(private val target: DoorStatusProvider) {
    private val handle = target.beginVerifiedSession()
    private var previous: DoorWireV2? = null
    private var lastResponse = 0L
    private val retired = mutableSetOf<String>()
    private var disconnected = false
    private var retiredSampleFloor = 0L
    private val sampleWatermark = LongArray(6)

    @Synchronized fun disconnect() {
        disconnected = true
        previous = null
        target.disconnect(handle)
    }

    @Synchronized fun receive(frame: DoorWireV2, now: Long): Boolean {
        if (disconnected) return false
        fun reject(): Boolean { disconnect(); return false }
        if (now <= 0L || (lastResponse > 0L && (now < lastResponse ||
                    now - lastResponse > DOOR_MAX_AGE_MS))) return reject()
        if (frame.version != 2 || frame.sequence < 0 ||
            frame.sourceConnection !in setOf("DISABLED","UNVERIFIED","CONNECTED","DISCONNECTED") ||
            frame.cadence !in setOf("UNKNOWN","PERIODIC","EVENT_ON_CHANGE") ||
            frame.continuity !in setOf("UNVERIFIED","VERIFIED") ||
            frame.doorIds != FiestaDoor.entries.map { it.name } ||
            listOf(frame.support,frame.lastState,frame.source,frame.observedElapsedMs).any { it.size != 6 })
            return reject()
        val connected = frame.sourceConnection == "CONNECTED"
        if (connected && (frame.sessionId.isBlank() || frame.sessionId.length > 128 ||
                    frame.sessionId in retired)) return reject()
        if (!connected && (frame.sessionId.isNotEmpty() || frame.sequence != 0L ||
                    frame.cadence != "UNKNOWN" || frame.continuity != "UNVERIFIED" ||
                    frame.support.any { it != "UNKNOWN" })) return reject()
        val continuous = connected && frame.cadence == "EVENT_ON_CHANGE" && frame.continuity == "VERIFIED"
        val observations = mutableMapOf<FiestaDoor, DoorObservation>()
        for ((i,door) in FiestaDoor.entries.withIndex()) {
            val support = DoorSupport.entries.firstOrNull { it.name == frame.support[i] } ?: return reject()
            val state = DoorState.entries.firstOrNull { it.name == frame.lastState[i] } ?: return reject()
            val source = frame.source[i]
            val stamp = frame.observedElapsedMs[i]
            if (source !in setOf("NONE","NWD_G5_OEM","EXTERNAL_ADAPTER")) return reject()
            if (state == DoorState.UNKNOWN) {
                if (source != "NONE" || stamp != 0L) return reject()
            } else if (!connected || support != DoorSupport.SUPPORTED || source == "NONE" ||
                stamp <= 0L || stamp > now) return reject()
            observations[door] = DoorObservation(support,state,stamp,continuous)
        }
        val prior = previous
        if (prior != null && prior.sessionId == frame.sessionId && frame.sessionId.isNotEmpty()) {
            if (frame.sequence < prior.sequence || (frame.sequence == prior.sequence && frame != prior))
                return reject()
            if (prior.continuity == "VERIFIED" && frame.continuity != "VERIFIED" &&
                frame.lastState.any { it != "UNKNOWN" }) return reject()
            // Never replace a newer real sample with an earlier observation.
            for (i in 0..5) if (frame.observedElapsedMs[i] != 0L &&
                (frame.observedElapsedMs[i] < prior.observedElapsedMs[i] ||
                    (frame.observedElapsedMs[i] == prior.observedElapsedMs[i] &&
                        (frame.lastState[i] != prior.lastState[i] || frame.source[i] != prior.source[i])))) return reject()
        }
        if (prior != null && prior.sessionId.isNotEmpty() && prior.sessionId != frame.sessionId) {
            if (retired.size >= 128) return reject()
            retired.add(prior.sessionId)
            retiredSampleFloor = maxOf(retiredSampleFloor, sampleWatermark.maxOrNull() ?: 0L)
            sampleWatermark.fill(0L)
        }
        for (i in 0..5) {
            val stamp = frame.observedElapsedMs[i]
            if (stamp > 0L) {
                if (stamp <= retiredSampleFloor || stamp < sampleWatermark[i] ||
                    (prior != null && prior.sessionId == frame.sessionId &&
                        prior.observedElapsedMs[i] == 0L && stamp <= sampleWatermark[i])) return reject()
                sampleWatermark[i] = stamp
            }
        }
        previous = frame.copy(doorIds=frame.doorIds.toList(),support=frame.support.toList(),
            lastState=frame.lastState.toList(),source=frame.source.toList(),observedElapsedMs=frame.observedElapsedMs.toList())
        lastResponse = now
        if (!target.accept(handle,observations,now)) return reject()
        return true
    }
}
