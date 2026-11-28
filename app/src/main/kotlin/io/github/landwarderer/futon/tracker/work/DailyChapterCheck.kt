package io.github.landwarderer.futon.tracker.work

import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException

internal fun nextChapterCheck(now: ZonedDateTime, time: String): Instant {
	val localTime = try {
		LocalTime.parse(time)
	} catch (_: DateTimeParseException) {
		LocalTime.of(20, 0)
	}
	val date = now.toLocalDate()
	val today = date.atTime(localTime).atZone(now.zone)
	return if (today.isAfter(now)) today.toInstant() else date.plusDays(1).atTime(localTime).atZone(now.zone).toInstant()
}
