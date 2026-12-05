package io.github.landwarderer.futon.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.parsers.model.MangaParserSource

class MangaBallAddressTest {
	@Test
	fun chapterListingKeepsThePostBodyAndUsesTheCurrentOrigin() {
		val path = "/api/v1/chapter/chapter-listing-by-title-id"
		val body = """{"title_id":"68526faf6908629fc2c822ed"}""".toRequestBody("application/json".toMediaType())
		val request = Request.Builder().url("https://mangaball.com$path")
			.post(body)
			.header("Origin", "https://mangaball.com")
			.header("Referer", "https://mangaball.com/")
			.header("Cookie", "session=old")
			.header("Authorization", "old")
			.build()

		val updated = MangaBallAddress.updateRequest(request)
		assertEquals("https://mangaball.net$path", updated.url.toString())
		assertEquals("POST", updated.method)
		assertSame(body, updated.body)
		assertEquals("https://mangaball.net", updated.header("Origin"))
		assertEquals("https://mangaball.net/", updated.header("Referer"))
		assertNull(updated.header("Cookie"))
		assertNull(updated.header("Authorization"))
	}

	@Test
	fun detailsReaderAndSavedLinksKeepTheirIdentifiers() {
		for (path in listOf("/title-detail/68526faf6908629fc2c822ed", "/api/v1/chapter-detail?chapter_id=abc%2F123")) {
			val url = "https://mangaball.com$path"
			val expected = "https://mangaball.net$path"
			assertEquals(expected, MangaBallAddress.currentUrl(url))
			assertEquals(expected, MangaBallAddress.updateRequest(Request.Builder().url(url).build()).url.toString())
			assertEquals(expected, MangaBallAddress.currentUrl(expected))
		}
	}

	@Test
	fun imageHostsAndOtherSourcesKeepTheirOwnAddress() {
		val image = "https://cdn.example/panel.jpg"
		val updated = MangaBallAddress.updateRequest(
			Request.Builder().url(image).header("Referer", "https://mangaball.com/").build(),
		)
		assertEquals(image, updated.url.toString())
		assertEquals("https://mangaball.net/", updated.header("Referer"))
		val otherHost = "https://mangaball.com.example/panel.jpg"
		assertEquals(otherHost, MangaBallAddress.currentUrl(otherHost))
		assertTrue(MangaBallAddress.appliesTo(MangaParserSource.MANGABALL_EN))
		assertFalse(MangaBallAddress.appliesTo(MangaParserSource.entries.first { !it.name.startsWith("MANGABALL_") }))
	}
}
