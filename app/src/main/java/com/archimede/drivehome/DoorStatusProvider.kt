package com.archimede.drivehome

/** All unobserved, expired or unauthenticated signals are UNKNOWN, never CLOSED. */
internal enum class FiestaDoor(val label: String) {
    FRONT_LEFT("Porta ant. sx"), FRONT_RIGHT("Porta ant. dx"),
    REAR_LEFT("Porta post. sx"), REAR_RIGHT("Porta post. dx"), HATCH("Bagagliaio")
}
internal enum class DoorState { UNKNOWN, CLOSED, OPEN }
internal enum class DoorSource { NONE, SIMULATION, AUTHENTICATED_DRIVECAN }
internal data class DoorSnapshot(
    val states: Map<FiestaDoor, DoorState> = emptyMap(),
    val source: DoorSource = DoorSource.NONE,
    val elapsedMs: Long = 0L
) {
    val opened get() = FiestaDoor.entries.filter { states[it] == DoorState.OPEN }
    val allClosed get() = FiestaDoor.entries.all { states[it] == DoorState.CLOSED }
    fun current(now: Long): DoorSnapshot =
        if (source == DoorSource.SIMULATION) this
        else if (source == DoorSource.AUTHENTICATED_DRIVECAN && elapsedMs > 0L &&
            now >= elapsedMs && now - elapsedMs <= 3500L) this
        else DoorSnapshot()
}

/** Session-only bench source. No CAN traffic, receivers, permissions or persistence. */
internal class DoorStatusProvider {
    private var simulated: Set<FiestaDoor>? = null
    fun enableSimulation() { simulated = emptySet() }
    fun disableSimulation() { simulated = null }
    fun setOpen(door: FiestaDoor, open: Boolean) {
        val active = simulated ?: return
        simulated = if (open) active + door else active - door
    }
    fun read(): DoorSnapshot {
        val active = simulated ?: return DoorSnapshot()
        return DoorSnapshot(FiestaDoor.entries.associateWith {
            if (it in active) DoorState.OPEN else DoorState.CLOSED
        }, DoorSource.SIMULATION)
    }
}
