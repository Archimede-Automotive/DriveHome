package com.archimede.drivehome

import org.junit.Assert.*
import org.junit.Test

class DoorStatusProviderTest {
    private fun observed(state: DoorState, time: Long = 1000L) =
        DoorObservation(DoorSupport.SUPPORTED, state, time)

    @Test fun noSourceNeverImpliesClosed() {
        val p = DoorStatusProvider()
        p.setOpen(FiestaDoor.HATCH, true)
        assertFalse(p.read().allClosed)
        assertTrue(p.read().hasUnknown)
        assertTrue(p.read().opened.isEmpty())
        assertEquals(DoorSource.NONE, p.read().source)
    }

    @Test fun simulationHandlesAllSixAndResets() {
        val p = DoorStatusProvider()
        p.enableSimulation()
        assertTrue(p.read().allClosed)
        FiestaDoor.entries.forEach { p.setOpen(it, true) }
        assertEquals(FiestaDoor.entries.toSet(), p.read().opened.toSet())
        p.setOpen(FiestaDoor.FRONT_LEFT, false)
        assertEquals(5, p.read().opened.size)
        p.disableSimulation()
        assertFalse(p.read().allClosed)
        assertTrue(p.read().opened.isEmpty())
    }

    @Test fun individualFreshnessAndMissingFields() {
        val p = DoorStatusProvider()
        val s = p.beginVerifiedSession()
        assertTrue(p.accept(s, 1, 0, mapOf(
            FiestaDoor.HATCH to observed(DoorState.OPEN),
            FiestaDoor.FRONT_LEFT to observed(DoorState.CLOSED, 4000L),
            FiestaDoor.REAR_LEFT to DoorObservation(DoorSupport.UNKNOWN, DoorState.CLOSED, 1000L)
        ), 1500L))
        assertEquals(listOf(FiestaDoor.HATCH), p.read(1500L).opened)
        assertEquals(DoorState.UNKNOWN,p.read(1500L).states[FiestaDoor.FRONT_LEFT])
        assertEquals(DoorState.UNKNOWN,p.read(1500L).states[FiestaDoor.REAR_LEFT])
        assertEquals(DoorState.UNKNOWN,p.read(4000L).states[FiestaDoor.FRONT_LEFT])
        assertTrue(p.read(4501L).opened.isEmpty())
        assertFalse(p.read(4501L).allClosed)
        assertTrue(p.accept(s, 1, 1, emptyMap(), 1500L))
        assertTrue(p.read(1500L).opened.isEmpty())
    }

    @Test fun unsupportedOptionalHoodIsNotAClosedReading() {
        val p = DoorStatusProvider()
        val s = p.beginVerifiedSession()
        val others = FiestaDoor.entries.filter { it != FiestaDoor.HOOD }
            .associateWith { observed(DoorState.CLOSED) }
        p.accept(s,1,0,others,1000L)
        assertFalse(p.read(1000L).allClosed)
        p.accept(s,1,1,others + (FiestaDoor.HOOD to DoorObservation(DoorSupport.UNSUPPORTED)),1000L)
        assertTrue(p.read(1000L).allClosed)
        assertEquals(DoorState.UNKNOWN,p.read(1000L).states[FiestaDoor.HOOD])
    }

    @Test fun reconnectRejectsOldSessionsAndOutOfOrderFrames() {
        val p = DoorStatusProvider()
        val s = p.beginVerifiedSession()
        val open = mapOf(FiestaDoor.HATCH to observed(DoorState.OPEN))
        assertTrue(p.accept(s,1,2,open,1000))
        assertFalse(p.accept(s,1,1,emptyMap(),1000))
        assertEquals(1,p.read(1000).opened.size)
        p.disconnect(s)
        assertEquals(DoorSource.NONE,p.read(1000).source)
        val next = p.beginVerifiedSession()
        assertFalse(p.accept(s,1,3,open,1000))
        assertTrue(p.accept(next,1,0,open,1000))
        p.disconnect(s)
        assertEquals(1,p.read(1000).opened.size)
        assertFalse(p.accept(next,2,1,open,1000))
        assertEquals(DoorSource.NONE,p.read(1000).source)
    }

    @Test fun simulationNeverMergesWithRealData() {
        val p = DoorStatusProvider()
        val s = p.beginVerifiedSession()
        p.accept(s,1,0,mapOf(FiestaDoor.HATCH to observed(DoorState.OPEN)),1000)
        p.enableSimulation()
        p.setOpen(FiestaDoor.HOOD,true)
        assertEquals(listOf(FiestaDoor.HOOD),p.read(1000).opened)
        p.disableSimulation()
        assertEquals(listOf(FiestaDoor.HATCH),p.read(1000).opened)
    }
}
