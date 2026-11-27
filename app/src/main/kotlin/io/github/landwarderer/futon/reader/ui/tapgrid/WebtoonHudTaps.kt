package io.github.landwarderer.futon.reader.ui.tapgrid

/** Observes taps without taking the pointer stream away from the scrolling view. */
internal class WebtoonHudTaps(
	touchSlop: Int,
	doubleTapSlop: Int,
	private val doubleTapTimeout: Int,
	private val longPressTimeout: Int,
) {
	private val touchSlopSquared = touchSlop.toFloat() * touchSlop
	private val doubleTapSlopSquared = doubleTapSlop.toFloat() * doubleTapSlop
	private var tracking = false
	private var downX = 0f
	private var downY = 0f
	private var lastX = 0f
	private var lastY = 0f
	private var lastUp: Long? = null

	fun down(x: Float, y: Float) {
		tracking = true
		downX = x
		downY = y
	}

	fun move(x: Float, y: Float) {
		if (tracking && distanceSquared(x - downX, y - downY) > touchSlopSquared) cancel()
	}

	fun up(x: Float, y: Float, downTime: Long, time: Long): Boolean {
		move(x, y)
		if (!tracking || time - downTime >= longPressTimeout) {
			cancel()
			return false
		}
		tracking = false
		val previous = lastUp
		if (previous != null && downTime - previous in 0L..doubleTapTimeout.toLong() &&
			distanceSquared(downX - lastX, downY - lastY) <= doubleTapSlopSquared) {
			lastUp = null
			return true
		}
		lastX = downX
		lastY = downY
		lastUp = time
		return false
	}

	fun cancel() {
		tracking = false
		lastUp = null
	}

	private fun distanceSquared(dx: Float, dy: Float) = dx * dx + dy * dy
}
