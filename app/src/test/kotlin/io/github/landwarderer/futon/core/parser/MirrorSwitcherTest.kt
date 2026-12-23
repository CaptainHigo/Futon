package io.github.landwarderer.futon.core.parser

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class MirrorSwitcherTest {

	@Test
	fun unreachableHostDoesNotBlockMirrors() = runBlocking {
		val visited = mutableListOf<String>()
		val result = tryMirrorHosts(
			"main", arrayOf("main", "backup"), { throw UnknownHostException() },
			{ visited.add(it) }, false,
		) { "ok" }
		assertEquals("ok", result)
		assertEquals(listOf("backup"), visited)
	}

	@Test
	fun cancellationRestoresTheOriginalHost() = runBlocking {
		var host = "main"
		try {
			tryMirrorHosts<String>(
				"main", arrayOf("main", "backup"), { "redirect" }, { host = it }, false,
			) { throw CancellationException("left reader") }
			throw AssertionError("Cancellation was swallowed")
		} catch (_: CancellationException) {
			assertEquals("main", host)
		}
	}

	@Test
	fun emptySearchIsValidButAnEmptyChapterStillRetries() = runBlocking {
		val empty = emptyList<String>()
		assertTrue(isUsableMirrorResult(empty, allowEmpty = true))
		assertFalse(isUsableMirrorResult(empty, allowEmpty = false))
		val visited = mutableListOf<String>()
		val result = tryMirrorHosts(
			"main", arrayOf("main", "a", "b"), { "a" }, { visited.add(it) }, false,
		) { empty }
		assertNull(result)
		assertEquals(listOf("a", "b", "main"), visited)
	}
}
