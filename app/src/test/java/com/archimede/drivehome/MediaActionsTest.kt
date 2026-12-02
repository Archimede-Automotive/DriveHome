package com.archimede.drivehome
import org.junit.Test
import org.junit.Assert.*
class MediaActionsTest {
 @Test fun masks() { assertTrue(hasAction(5L,4L)); assertFalse(hasAction(5L,2L)); assertFalse(hasAction(0L,0L)); assertFalse(hasAction(1L,3L)) }
}
