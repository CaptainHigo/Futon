package io.github.landwarderer.futon.tracker.work

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class DailyChapterCheckTest {
	private val toronto = ZoneId.of("America/Toronto")

	private fun check(now: String, time: String, expected: String) {
		assertEquals(Instant.parse(expected), nextChapterCheck(Instant.parse(now).atZone(toronto), time))
	}

	@Test fun runsTodayOrTomorrowAtTheChosenMinute() {
		check("2026-11-27T22:10:00Z", "20:30", "2026-11-28T01:30:00Z")
		check("2026-11-28T01:30:00Z", "20:30", "2026-11-29T01:30:00Z")
		check("2026-11-28T04:59:00Z", "00:00", "2026-11-28T05:00:00Z")
	}

	@Test fun recoversLocalTimeAfterADelayedRunOrClockChange() {
		check("2026-07-01T08:00:00Z", "20:00", "2026-07-02T00:00:00Z")
		check("2026-03-08T05:00:00Z", "02:30", "2026-03-08T07:30:00Z")
		check("2026-03-08T07:32:00Z", "02:30", "2026-03-09T06:30:00Z")
		check("2026-11-01T06:00:00Z", "01:30", "2026-11-02T06:30:00Z")
	}
}
