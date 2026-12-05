package com.archimede.drivehome
import org.junit.Test
import org.junit.Assert.*
class AudioSourcePolicyTest {
 private val wave=AudioPeer.WAVE
 private val music=AudioPeer.MUSIC
 private val both=setOf(wave,music)
 @Test fun noPeer(){assertNull(AudioSourcePolicy.choose(emptySet(),both,wave));assertFalse(AudioSourcePolicy.selector(emptySet()))}
 @Test fun singlePeer(){assertEquals(wave,AudioSourcePolicy.choose(setOf(wave),setOf(music),music));assertEquals(music,AudioSourcePolicy.choose(setOf(music),emptySet(),wave));assertFalse(AudioSourcePolicy.selector(setOf(wave)))}
 @Test fun activePlaybackWins(){assertEquals(music,AudioSourcePolicy.choose(both,setOf(music),wave));assertEquals(wave,AudioSourcePolicy.choose(both,setOf(wave),music))}
 @Test fun pausedRetainsLast(){assertEquals(music,AudioSourcePolicy.choose(both,emptySet(),music));assertTrue(AudioSourcePolicy.selector(both))}
 @Test fun simultaneousPlaybackRetainsKnownPeer(){assertEquals(music,AudioSourcePolicy.choose(both,both,music))}
 @Test fun musicFailsClosedUntilSigned(){assertNull(music.signer)}
}
