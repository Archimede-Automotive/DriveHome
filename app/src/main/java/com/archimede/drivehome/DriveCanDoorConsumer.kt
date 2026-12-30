package com.archimede.drivehome

/** Exact names shared with DriveCAN 0.2.4; not an exported Binder endpoint. */
internal data class DriveCanDoorReading(
    val door: String, val support: String, val state: String,
    val source: String, val observedElapsedMs: Long
)
internal data class DriveCanDoorFrame(
    val version: Int, val sessionId: String?, val sequence: Long,
    val availability: String, val readings: List<DriveCanDoorReading>
)

/**
 * In-process consumer adapter for a FUTURE mutually authenticated transport.
 * Owner creates a new instance only after peer signature and endpoint verification.
 * No runtime service is registered or contacted by this class.
 */
internal class DriveCanDoorConsumer(private val target: DoorStatusProvider) {
    private val handle = target.beginVerifiedSession()
    private var producerSession: String? = null
    private var sequence = -1L
    private var disconnected = false

    @Synchronized fun disconnect() {
        disconnected = true
        target.disconnect(handle)
    }

    @Synchronized fun receive(frame: DriveCanDoorFrame, now: Long): Boolean {
        if (disconnected) return false
        if (frame.version != 1 || now <= 0L || frame.sequence < 0 ||
            frame.availability !in setOf("DISABLED","AWAITING_SAMPLE","AVAILABLE","STALE","DISCONNECTED","UNVERIFIED")) {
            disconnect(); return false
        }
        // Disabled provider/restart/disconnect cannot leave previous real data visible.
        if (frame.sessionId == null || frame.availability in setOf("DISABLED","DISCONNECTED","UNVERIFIED")) {
            disconnect(); return false
        }
        if (frame.sessionId.isBlank() || frame.sessionId.length > 128 ||
            (producerSession != null && producerSession != frame.sessionId)) {
            disconnect(); return false
        }
        if (frame.sequence < sequence) return false
        if (frame.sequence == sequence) {
            // Same-sequence STALE may be produced solely by expiry. Revoke values,
            // but never let a duplicate renew a timestamp.
            if (frame.availability == "STALE") disconnect()
            return false
        }
        if (frame.readings.size > FiestaDoor.entries.size) { disconnect(); return false }
        val mapped = mutableMapOf<FiestaDoor,DoorObservation>()
        for (r in frame.readings) {
            val door = FiestaDoor.entries.firstOrNull { it.name == r.door }
            val support = DoorSupport.entries.firstOrNull { it.name == r.support }
            val state = DoorState.entries.firstOrNull { it.name == r.state }
            if (door == null || support == null || state == null || door in mapped ||
                r.source !in setOf("NONE","NWD_G5_OEM","EXTERNAL_ADAPTER")) {
                disconnect(); return false
            }
            val valid = frame.availability == "AVAILABLE" && support == DoorSupport.SUPPORTED &&
                r.source != "NONE" && r.observedElapsedMs > 0 && now >= r.observedElapsedMs &&
                now - r.observedElapsedMs <= DOOR_MAX_AGE_MS
            mapped[door] = DoorObservation(support, if(valid) state else DoorState.UNKNOWN,
                if(valid) r.observedElapsedMs else 0L)
        }
        producerSession = frame.sessionId
        sequence = frame.sequence
        return target.accept(handle,frame.version,frame.sequence,mapped,now)
    }
}
