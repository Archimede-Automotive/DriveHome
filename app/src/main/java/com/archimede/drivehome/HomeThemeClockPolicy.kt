package com.archimede.drivehome

import java.time.Duration
import java.time.ZonedDateTime

/** Wake at the next minute or exact solar transition, not every second. */
internal object HomeThemeClockPolicy {
 fun nextDelay(now:ZonedDateTime,schedule:SolarDay?):Long{
  val untilMinute=60_000L-now.second*1000L-now.nano/1_000_000L
  val transition=schedule?.takeIf{it.matches(now)}?.transitions?.firstOrNull{it.at.isAfter(now.toInstant())}
  val untilTransition=transition?.let{Duration.between(now.toInstant(),it.at).toMillis()}
  return minOf(untilMinute,untilTransition?:untilMinute).coerceIn(1L,60_000L)
 }
}
