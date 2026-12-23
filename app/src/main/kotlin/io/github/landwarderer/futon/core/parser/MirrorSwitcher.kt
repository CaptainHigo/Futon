package io.github.landwarderer.futon.core.parser

import android.util.Log
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import io.github.landwarderer.futon.BuildConfig
import io.github.landwarderer.futon.core.network.MangaHttpClient
import io.github.landwarderer.futon.core.prefs.AppSettings
import org.koitharu.kotatsu.parsers.model.MangaParserSource
import org.koitharu.kotatsu.parsers.util.await
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import java.io.IOException
import java.util.EnumSet
import javax.inject.Inject

class MirrorSwitcher @Inject constructor(
	private val settings: AppSettings,
	@MangaHttpClient private val okHttpClient: OkHttpClient,
) {

	private val blacklist = EnumSet.noneOf(MangaParserSource::class.java)
	private val mutex: Mutex = Mutex()

	val isEnabled: Boolean
		get() = settings.isMirrorSwitchingEnabled

	suspend fun <T : Any> trySwitchMirror(
		repository: ParserMangaRepository,
		allowEmpty: Boolean = false,
		loader: suspend () -> T?,
	): T? = mutex.withLock {
		val source = repository.source
		if (!isEnabled || source in blacklist) {
			return@withLock null
		}
		val availableMirrors = repository.domains
		val currentHost = repository.domain
		if (availableMirrors.size <= 1 || currentHost !in availableMirrors) {
			return@withLock null
		}
		val result = tryMirrorHosts(
			currentHost = currentHost,
			mirrors = availableMirrors,
			redirect = { findRedirect(repository) },
			setHost = { repository.domain = it },
			allowEmpty = allowEmpty,
			loader = { runCatchingCancellable { loader() }.getOrNull() },
		)
		if (result == null) {
			blacklist.add(source)
			logd { "$source blacklisted" }
		} else {
			logd { "Found mirror for $source: ${repository.domain}" }
		}
		result
	}

	suspend fun findRedirect(repository: ParserMangaRepository): String? {
		if (!isEnabled) {
			return null
		}
		val currentHost = repository.domain
		val newHost = okHttpClient.newCall(
			Request.Builder()
				.url("https://$currentHost")
				.head()
				.build(),
		).await().use {
			if (it.isSuccessful) {
				it.request.url.host
			} else {
				null
			}
		}
		return if (newHost != currentHost) {
			newHost
		} else {
			null
		}
	}

	private companion object {

		const val TAG = "MirrorSwitcher"

		inline fun logd(message: () -> String) {
			if (BuildConfig.DEBUG) {
				Log.d(TAG, message())
			}
		}
	}
}

internal fun isUsableMirrorResult(value: Any, allowEmpty: Boolean): Boolean =
	allowEmpty || value !is Collection<*> || value.isNotEmpty()

internal suspend fun <T : Any> tryMirrorHosts(
	currentHost: String,
	mirrors: Array<out String>,
	redirect: suspend () -> String?,
	setHost: (String) -> Unit,
	allowEmpty: Boolean,
	loader: suspend () -> T?,
): T? {
	val redirected = try {
		redirect()
	} catch (_: IOException) {
		// A failed HEAD request must not prevent trying the configured mirrors.
		currentCoroutineContext().ensureActive()
		null
	}
	val candidates = linkedSetOf<String>()
	redirected?.let { candidates.add(it) }
	candidates.addAll(mirrors)
	candidates.remove(currentHost)
	var accepted = false
	try {
		for (host in candidates) {
			currentCoroutineContext().ensureActive()
			setHost(host)
			val result = loader()
			currentCoroutineContext().ensureActive()
			if (result != null && isUsableMirrorResult(result, allowEmpty)) {
				accepted = true
				return result
			}
		}
		return null
	} finally {
		if (!accepted) setHost(currentHost)
	}
}
