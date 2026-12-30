package com.archimede.drivehome

/** Absence of a sample is never evidence of CLOSED. */
internal enum class FiestaDoor(val label: String) {
    FRONT_LEFT("Porta ant. sx"), FRONT_RIGHT("Porta ant. dx"),
    REAR_LEFT("Porta post. sx"), REAR_RIGHT("Porta post. dx"),
    HATCH("Bagagliaio"), HOOD("Cofano")
}
internal enum class DoorState { UNKNOWN, CLOSED, OPEN }
internal enum class DoorSupport { UNKNOWN, SUPPORTED, UNSUPPORTED }
internal enum class DoorSource { NONE, SIMULATION, AUTHENTICATED_DRIVECAN }
internal const val DOOR_MAX_AGE_MS = 3500L

internal data class DoorObservation(
    val support: DoorSupport = DoorSupport.UNKNOWN,
    val state: DoorState = DoorState.UNKNOWN,
    val observedElapsedMs: Long = 0L
) {
    fun stateAt(now: Long): DoorState =
        if (support == DoorSupport.SUPPORTED && observedElapsedMs > 0L &&
            now >= observedElapsedMs && now - observedElapsedMs <= DOOR_MAX_AGE_MS) state
        else DoorState.UNKNOWN
}

internal data class DoorSnapshot(
    val states: Map<FiestaDoor, DoorState> = emptyMap(),
    val source: DoorSource = DoorSource.NONE,
    val support: Map<FiestaDoor, DoorSupport> = emptyMap()
) {
    val opened get() = FiestaDoor.entries.filter { states[it] == DoorState.OPEN }
    // A confirmed unsupported optional hood does not make the five actual closures unknown.
    val hasUnknown get() = FiestaDoor.entries.any {
        !(it == FiestaDoor.HOOD && support[it] == DoorSupport.UNSUPPORTED) &&
            states[it] != DoorState.OPEN && states[it] != DoorState.CLOSED
    }
    val allClosed get() = !hasUnknown && opened.isEmpty()
}

/**
 * Transport-neutral in-memory consumer. No exported entry point, OEM IPC or CAN traffic.
 * Future adapter must verify the installed DriveCAN signer and endpoint BEFORE creating
 * a session; a Session is an in-process handle, not a credential or proof of authenticity.
 */
internal class DoorStatusProvider {
    internal class Session internal constructor()
    private var session: Session? = null
    private var sequence = -1L
    private var real: Map<FiestaDoor, DoorObservation> = emptyMap()
    private var simulated: Set<FiestaDoor>? = null

    @Synchronized fun beginVerifiedSession(): Session {
        val next = Session()
        session = next
        sequence = -1L
        real = emptyMap()
        simulated = null
        return next
    }

    /** Full snapshot only: omitted fields invalidate previous observations. */
    @Synchronized fun accept(handle: Session, version: Int, nextSequence: Long,
        observations: Map<FiestaDoor, DoorObservation>, now: Long): Boolean {
        if (handle !== session) return false
        if (version != 1 || now <= 0L) {
            disconnect(handle)
            return false
        }
        if (nextSequence < 0 || nextSequence <= sequence) return false
        sequence = nextSequence
        real = observations.mapValues { (_, observation) ->
            if (observation.observedElapsedMs > now) observation.copy(state = DoorState.UNKNOWN)
            else observation
        }
        // Future or stale samples are unknown, even when the frame claims CLOSED.
        return true
    }

    @Synchronized fun disconnect(handle: Session) {
        if (handle !== session) return
        session = null
        sequence = -1L
        real = emptyMap()
    }

    @Synchronized fun enableSimulation() { simulated = emptySet() }
    @Synchronized fun disableSimulation() { simulated = null }
    @Synchronized fun setOpen(door: FiestaDoor, open: Boolean) {
        val active = simulated ?: return
        simulated = if (open) active + door else active - door
    }
    @Synchronized fun read(now: Long = 0L): DoorSnapshot {
        val active = simulated
        if (active != null) return DoorSnapshot(FiestaDoor.entries.associateWith {
            if (it in active) DoorState.OPEN else DoorState.CLOSED
        }, DoorSource.SIMULATION, FiestaDoor.entries.associateWith { DoorSupport.SUPPORTED })
        if (session == null) return DoorSnapshot()
        return DoorSnapshot(FiestaDoor.entries.associateWith {
            real[it]?.stateAt(now) ?: DoorState.UNKNOWN
        }, DoorSource.AUTHENTICATED_DRIVECAN, real.mapValues { it.value.support })
    }
}
