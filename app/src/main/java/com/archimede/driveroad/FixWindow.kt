package com.archimede.driveroad

/** Single-owner volatile history. Invalid or stale input clears evidence. Never persist or log. */
class FixWindow {
    private val fixes = ArrayList<GpsFix>(8)
    fun accept(fix: GpsFix, nowElapsedMs: Long): Boolean {
        if (!fix.isValid() || nowElapsedMs < fix.elapsedMs || nowElapsedMs - fix.elapsedMs > 3500L) {
            reset()
            return false
        }
        val last = fixes.lastOrNull()
        if (last != null && fix.elapsedMs <= last.elapsedMs) return false
        if (last != null && fix.elapsedMs - last.elapsedMs > 3500L) reset()
        while (fixes.isNotEmpty() && (fixes.size >= 8 || nowElapsedMs - fixes.first().elapsedMs > 15000L))
            fixes.removeAt(0)
        fixes.add(fix)
        return true
    }
    fun snapshot(nowElapsedMs: Long): List<GpsFix> {
        val last = fixes.lastOrNull() ?: return emptyList()
        if (nowElapsedMs < last.elapsedMs || nowElapsedMs - last.elapsedMs > 3500L) {
            reset()
            return emptyList()
        }
        while (fixes.isNotEmpty() && nowElapsedMs - fixes.first().elapsedMs > 15000L) fixes.removeAt(0)
        return fixes.toList()
    }
    fun reset() = fixes.clear()
}
