package io.github.landwarderer.futon.tracker.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import io.github.landwarderer.futon.core.util.ext.processLifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TrackerClockReceiver : BroadcastReceiver() {
	@Inject lateinit var scheduler: TrackWorker.Scheduler

	override fun onReceive(context: Context, intent: Intent) {
		if (intent.action != Intent.ACTION_TIME_CHANGED && intent.action != Intent.ACTION_TIMEZONE_CHANGED) return
		val pending = goAsync()
		processLifecycleScope.launch(Dispatchers.IO) {
			try {
				scheduler.onClockChanged()
			} finally {
				pending.finish()
			}
		}
	}
}
