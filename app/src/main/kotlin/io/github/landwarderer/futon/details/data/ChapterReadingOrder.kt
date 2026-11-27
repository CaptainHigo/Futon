package io.github.landwarderer.futon.details.data

import org.koitharu.kotatsu.parsers.model.MangaChapter

private val labelledNumber = Regex(
	"""(?:\b(?:chapter|chapitre|chap|ch|episode|épisode|ep)\.?\s*[-:#]?\s*|#\s*)(\d+(?:[.,]\d+)?)\b""",
	RegexOption.IGNORE_CASE,
)
private val bareNumber = Regex("""\d+(?:[.,]\d+)?""")

/** Preserve the source's branch slots; each translation has its own reading sequence. */
internal fun List<MangaChapter>.inReadingOrder(): List<MangaChapter> {
	if (size < 2) return this
	val branches = groupBy { it.branch }
	if (branches.size == 1) return orderBranch(this)
	val ordered = branches.mapValues { (_, chapters) -> orderBranch(chapters).iterator() }
	return map { ordered.getValue(it.branch).next() }
}

private data class NumberedChapter(val chapter: MangaChapter, val number: Float)

private val byVolumeAndNumber = compareBy<NumberedChapter>({ it.chapter.volume }, { it.number })

private fun orderBranch(chapters: List<MangaChapter>): List<MangaChapter> {
	// Some sources assign 1, 2, 3… by row even when the titles say 181, 180, 179.
	val labels = chapters.map {
		val title = it.title.orEmpty().trim()
		(labelledNumber.find(title)?.groupValues?.get(1) ?: bareNumber.matchEntire(title)?.value)
			?.replace(',', '.')?.toFloatOrNull()
	}
	val useLabels = labels.count { it != null } >= 2
	val keys = chapters.mapIndexed { index, chapter ->
		val number = if (useLabels) labels[index] else chapter.number.takeIf { it.isFinite() && it > 0 }
		number?.let { NumberedChapter(chapter, it) }
	}
	val known = keys.filterNotNull()
	if (known.zipWithNext().none { (a, b) -> byVolumeAndNumber.compare(a, b) > 0 }) return chapters

	// On a newest-first feed, keep an unnumbered extra between the same two chapters.
	if (known.size < chapters.size &&
		known.zipWithNext().none { (a, b) -> byVolumeAndNumber.compare(a, b) < 0 }) return chapters.asReversed()
	val ordered = known.sortedWith(byVolumeAndNumber).iterator()
	return chapters.mapIndexed { index, chapter -> if (keys[index] == null) chapter else ordered.next().chapter }
}

/** Navigation and continuous loading both stay within the current translation. */
internal fun MangaDetails.chapterAtOffset(current: MangaChapter, delta: Int): MangaChapter? {
	val branch = chapters[current.branch] ?: return null
	val index = branch.indexOfFirst { it.id == current.id }
	return if (index < 0) null else branch.getOrNull(index + delta)
}
