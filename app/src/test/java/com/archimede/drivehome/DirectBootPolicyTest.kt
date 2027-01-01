package com.archimede.drivehome
import org.junit.Assert.*
import org.junit.Test

class DirectBootPolicyTest {
    @Test fun neverPromotesWhileLockedOrAfterFinish(){
        assertFalse(DirectBootPolicy.canPromote(false,false,false))
        assertFalse(DirectBootPolicy.canPromote(true,false,true))
        assertTrue(DirectBootPolicy.canPromote(true,false,false))
        assertFalse(DirectBootPolicy.canPromote(true,true,false))
    }
    @Test fun sessionsStartOnlyAfterUnlockAndWhileStarted(){
        assertFalse(DirectBootPolicy.canStartSessions(false,true,false))
        assertFalse(DirectBootPolicy.canStartSessions(true,false,false))
        assertTrue(DirectBootPolicy.canStartSessions(true,true,false))
        assertFalse(DirectBootPolicy.canStartSessions(true,true,true))
    }
}
