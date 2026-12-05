package io.github.landwarderer.futon.core.network

import okhttp3.Request
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource

// The bundled parser still builds its API, Origin and Referer URLs on the previous host.
internal object MangaBallAddress {
	private const val OLD_HOST = "mangaball.com"
	private const val NEW_HOST = "mangaball.net"
	private const val OLD_ORIGIN = "https://$OLD_HOST"
	private const val NEW_ORIGIN = "https://$NEW_HOST"

	fun appliesTo(source: MangaSource?) = source?.name?.startsWith("MANGABALL_") == true

	fun currentUrl(url: String): String = when {
		url == OLD_ORIGIN -> NEW_ORIGIN
		url.startsWith("$OLD_ORIGIN/") -> NEW_ORIGIN + url.removePrefix(OLD_ORIGIN)
		else -> url
	}

	fun updatePublicUrl(manga: Manga): Manga {
		val publicUrl = currentUrl(manga.publicUrl)
		return if (publicUrl == manga.publicUrl) manga else manga.copy(publicUrl = publicUrl)
	}

	fun updateRequest(request: Request): Request {
		val builder = request.newBuilder()
		val url = request.url
		if (url.isHttps && url.host == OLD_HOST && url.port == 443) {
			builder.url(url.newBuilder().host(NEW_HOST).username("").password("").build())
			builder.removeHeader("Host").removeHeader("Cookie").removeHeader("Authorization")
		}
		for (name in listOf("Origin", "Referer")) {
			request.header(name)?.let { builder.header(name, currentUrl(it)) }
		}
		return builder.build()
	}
}
