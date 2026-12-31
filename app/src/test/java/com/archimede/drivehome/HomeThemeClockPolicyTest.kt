package com.archimede.drivehome

import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

class HomeThemeClockPolicyTest{
 @Test fun noOneSecondRootClockAndExactSolarTransition(){
  val now=ZonedDateTime.parse("2026-12-31T12:00:10+01:00[Europe/Rome]")
  assertEquals(50_000L,HomeThemeClockPolicy.nextDelay(now,null))
  val transition=SolarDay(now.toLocalDate(),now.zone,true,listOf(SolarTransition(now.toInstant().plusSeconds(5),false)))
  assertEquals(5000L,HomeThemeClockPolicy.nextDelay(now,transition))
  assertEquals(45_000L,HomeThemeClockPolicy.nextDelay(now.plusSeconds(5),transition))
 }
}
