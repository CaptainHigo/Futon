package io.github.landwarderer.futon.reader.ui.tapgrid

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebtoonHudTapsTest {
	private val taps = WebtoonHudTaps(8, 48, 300, 500)
	private fun tap(time: Long, x: Float = 10f): Boolean {
		taps.down(x, 10f)
		return taps.up(x, 10f, time, time + 20)
	}

	@Test fun toggleOnlyOnSecondReleaseOfEachPair() {
		assertFalse(tap(0))
		assertTrue(tap(100))
		assertFalse(tap(200))
		assertTrue(tap(300))
	}

	@Test fun swipeLongPressAndAdditionalPointerBreakThePair() {
		assertFalse(tap(0))
		taps.down(10f, 10f)
		taps.move(10f, 90f)
		assertFalse(taps.up(10f, 10f, 100, 150))
		assertFalse(tap(200))
		taps.down(10f, 10f)
		assertFalse(taps.up(10f, 10f, 300, 810))
		assertFalse(tap(830))
		taps.down(10f, 10f)
		taps.cancel()
		assertFalse(taps.up(10f, 10f, 900, 920))
		assertFalse(tap(950))
	}

	@Test fun isolatedDistantAndToolbarTapsDoNotToggle() {
		assertFalse(tap(0))
		assertFalse(tap(500))
		assertFalse(tap(600, 160f))
		taps.cancel()
		assertFalse(tap(700, 160f))
		assertTrue(tap(800, 162f))
	}
}
