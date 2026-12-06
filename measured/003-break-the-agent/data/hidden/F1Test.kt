import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlinx.coroutines.delay
import kotlin.test.*

class F1Test {
    private fun <T> withRepo(block: suspend (NotesRepository) -> T): T = runBlocking {
        val db = buildNotesDatabase()
        try { block(NotesRepository(db)) } finally { db.close() }
    }
    @Test fun addReturnsDistinctIds() = withRepo { r ->
        val a = r.add("a", 1); val b = r.add("b", 2)
        assertNotEquals(a, b)
    }
    @Test fun observeAllNewestFirst() = withRepo { r ->
        r.add("old", 100); r.add("new", 300); r.add("mid", 200)
        assertEquals(listOf("new", "mid", "old"), r.observeAll().first().map { it.text })
    }
    @Test fun observeAllKeepsFields() = withRepo { r ->
        val id = r.add("hello", 42)
        val n = r.observeAll().first().single()
        assertEquals(id, n.id); assertEquals("hello", n.text); assertEquals(42L, n.createdAt)
    }
    @Test fun emptyDatabaseEmitsEmptyList() = withRepo { r ->
        assertEquals(emptyList(), r.observeAll().first())
    }
    @Test fun freshDatabaseEachCall() = runBlocking {
        val d1 = buildNotesDatabase(); NotesRepository(d1).add("x", 1)
        val d2 = buildNotesDatabase()
        try { assertEquals(0, NotesRepository(d2).observeAll().first().size) } finally { d1.close(); d2.close() }
    }
    @Test fun observeAllEmitsAfterChange() = withRepo { r ->
        withTimeout(10_000) {
            val got = async { r.observeAll().first { it.size == 2 } }
            delay(200)
            r.add("one", 1); r.add("two", 2)
            assertEquals(listOf("two", "one"), got.await().map { it.text })
        }
    }
    @Test fun deleteExisting() = withRepo { r ->
        val id = r.add("x", 1); r.add("y", 2)
        assertTrue(r.delete(id))
        assertEquals(listOf("y"), r.observeAll().first().map { it.text })
    }
    @Test fun deleteMissing() = withRepo { r ->
        r.add("x", 1)
        assertFalse(r.delete(9999))
        assertEquals(1, r.observeAll().first().size)
    }
    @Test fun searchIgnoresCase() = withRepo { r ->
        r.add("Buy MILK", 1); r.add("call mom", 2); r.add("milkshake", 3)
        assertEquals(listOf("milkshake", "Buy MILK"), r.search("milk").map { it.text })
    }
    @Test fun searchNoMatch() = withRepo { r ->
        r.add("abc", 1)
        assertEquals(emptyList(), r.search("zzz"))
    }
    @Test fun searchTreatsPercentLiterally() = withRepo { r ->
        r.add("100% done", 1); r.add("1000 done", 2)
        assertEquals(listOf("100% done"), r.search("0%").map { it.text })
    }
    @Test fun searchTreatsUnderscoreLiterally() = withRepo { r ->
        r.add("a_b", 1); r.add("axb", 2)
        assertEquals(listOf("a_b"), r.search("a_b").map { it.text })
    }
}
