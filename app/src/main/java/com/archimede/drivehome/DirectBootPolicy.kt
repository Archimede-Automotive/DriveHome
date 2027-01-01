package com.archimede.drivehome

/** No access to credential-encrypted application state until UserManager confirms unlock. */
internal object DirectBootPolicy {
    fun canPromote(unlocked:Boolean,ready:Boolean,finishing:Boolean):Boolean=
        unlocked&&!ready&&!finishing
    fun canStartSessions(ready:Boolean,started:Boolean,alreadyStarted:Boolean):Boolean=
        ready&&started&&!alreadyStarted
}
