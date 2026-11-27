package io.github.landwarderer.futon.details.data

import io.github.landwarderer.futon.core.model.TestMangaSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.koitharu.kotatsu.parsers.model.MangaChapter

class ChapterReadingOrderTest {
	private fun chapter(id: Int, title: String, number: Float = id.toFloat(), volume: Int = 0, branch: String? = null) =
		MangaChapter(id = id.toLong(), title = title, number = number, volume = volume,
			url = "/$id", uploadDate = 0, scanlator = null, branch = branch, source = TestMangaSource)

	@Test fun newestFirstWithSyntheticNumbersUsesPrintedChapterNumbers() {
		val feed = listOf(chapter(1, "Chapter 181"), chapter(2, "Chapter 180"), chapter(3, "Chapter 179"))
		assertEquals(listOf(3L, 2L, 1L), feed.inReadingOrder().map { it.id })
	}

	@Test fun preservesAscendingOrderAndUnnumberedSources() {
		val normal = listOf(chapter(1, "Ch. 179"), chapter(2, "Ch. 180"))
		val unnumbered = listOf(chapter(3, "Prologue", 0f), chapter(2, "Arrival", 0f))
		assertSame(normal, normal.inReadingOrder())
		assertSame(unnumbered, unnumbered.inReadingOrder())
	}

	@Test fun separatesTranslationsAndHandlesBonusChaptersAndVolumeRestarts() {
		val english = listOf(chapter(4, "Ch. 1", volume = 2), chapter(3, "Ch. 181", volume = 1),
			chapter(2, "Special", volume = 1), chapter(1, "Ch. 180", volume = 1))
		val french = listOf(chapter(5, "Chapitre 180,5", branch = "Fr"), chapter(6, "Chapitre 181", branch = "Fr"))
		val feed = listOf(english[0], french[0], english[1], english[2], french[1], english[3])
		assertEquals(listOf(1L, 5L, 2L, 3L, 6L, 4L), feed.inReadingOrder().map { it.id })
	}

	@Test fun gapsFractionsAndDownloadedChaptersAreSortedNumerically() {
		val feed = listOf(chapter(1, "181"), chapter(2, "180,5"), chapter(3, "179"), chapter(4, "180"))
		assertEquals(listOf(3L, 4L, 2L, 1L), feed.inReadingOrder().map { it.id })
		val byMetadata = listOf(chapter(3, "After"), chapter(1, "Before"))
		assertEquals(listOf(1L, 3L), byMetadata.inReadingOrder().map { it.id })
	}
}
