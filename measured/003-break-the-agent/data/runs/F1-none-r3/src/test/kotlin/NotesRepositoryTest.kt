import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotesRepositoryTest {
    private fun repo() = NotesRepository(buildNotesDatabase())

    @Test
    fun addReturnsDistinctIds() = runTest {
        val r = repo()
        val a = r.add("a", 1)
        val b = r.add("b", 2)
        assertTrue(a != b)
        assertEquals(listOf(b, a), r.observeAll().first().map { it.id })
    }

    @Test
    fun observeAllIsNewestFirst() = runTest {
        val r = repo()
        r.add("old", 100)
        r.add("new", 300)
        r.add("mid", 200)
        val notes = r.observeAll().first()
        assertEquals(listOf("new", "mid", "old"), notes.map { it.text })
        assertEquals(listOf(300L, 200L, 100L), notes.map { it.createdAt })
    }

    @Test
    fun observeAllEmitsAfterEveryChange() = runBlocking {
        val r = repo()
        withTimeout(10_000) {
            val emissions = Channel<List<String>>(Channel.UNLIMITED)
            val job = launch(Dispatchers.Default) {
                r.observeAll().collect { emissions.send(it.map { n -> n.text }) }
            }
            assertEquals(emptyList(), emissions.receive())
            val id = r.add("x", 1)
            assertEquals(listOf("x"), emissions.receive())
            r.add("y", 2)
            assertEquals(listOf("y", "x"), emissions.receive())
            r.delete(id)
            assertEquals(listOf("y"), emissions.receive())
            job.cancel()
        }
    }

    @Test
    fun deleteReportsWhetherRemoved() = runTest {
        val r = repo()
        val id = r.add("x", 1)
        assertTrue(r.delete(id))
        assertFalse(r.delete(id))
        assertFalse(r.delete(9999))
        assertEquals(emptyList(), r.observeAll().first())
    }

    @Test
    fun searchIgnoresCaseAndSortsNewestFirst() = runTest {
        val r = repo()
        r.add("Buy MILK", 1)
        r.add("call mom", 2)
        r.add("milkshake recipe", 3)
        assertEquals(listOf("milkshake recipe", "Buy MILK"), r.search("Milk").map { it.text })
        assertEquals(emptyList(), r.search("zzz"))
    }

    @Test
    fun searchTreatsWildcardsLiterally() = runTest {
        val r = repo()
        r.add("100% done", 1)
        r.add("plain", 2)
        r.add("a_b", 3)
        assertEquals(listOf("100% done"), r.search("%").map { it.text })
        assertEquals(listOf("a_b"), r.search("_").map { it.text })
    }
}
