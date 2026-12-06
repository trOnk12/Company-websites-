import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class NotesRepositoryTest {
    private fun repo() = NotesRepository(buildNotesDatabase())

    @Test
    fun addReturnsDistinctIdsAndStoresFields() = runTest {
        val repo = repo()
        val a = repo.add("first", 10)
        val b = repo.add("second", 20)
        assertNotEquals(a, b)
        val notes = repo.observeAll().first()
        assertEquals(listOf(Note(b, "second", 20), Note(a, "first", 10)), notes)
    }

    @Test
    fun newDatabaseIsEmpty() = runTest {
        assertEquals(emptyList(), repo().observeAll().first())
        assertEquals(emptyList(), buildNotesDatabase().let { NotesRepository(it).search("x") })
    }

    @Test
    fun observeAllOrdersNewestFirst() = runTest {
        val repo = repo()
        repo.add("old", 1)
        repo.add("newest", 300)
        repo.add("middle", 200)
        assertEquals(listOf("newest", "middle", "old"), repo.observeAll().first().map { it.text })
    }

    @Test
    fun observeAllEmitsAgainAfterChanges() = runBlocking {
        val repo = repo()
        val id = repo.add("a", 1)
        val emissions = Channel<List<String>>(Channel.UNLIMITED)
        val job = launch(Dispatchers.Default) {
            repo.observeAll().collect { emissions.send(it.map { n -> n.text }) }
        }
        suspend fun next() = withTimeout(5000) { emissions.receive() }
        assertEquals(listOf("a"), next())
        repo.add("b", 2)
        assertEquals(listOf("b", "a"), next())
        repo.delete(id)
        assertEquals(listOf("b"), next())
        job.cancel()
    }

    @Test
    fun deleteReportsWhetherRemoved() = runTest {
        val repo = repo()
        val id = repo.add("x", 1)
        assertTrue(repo.delete(id))
        assertFalse(repo.delete(id))
        assertFalse(repo.delete(9999))
        assertEquals(emptyList(), repo.observeAll().first())
    }

    @Test
    fun searchIgnoresCaseAndOrdersNewestFirst() = runTest {
        val repo = repo()
        repo.add("Buy MILK", 1)
        repo.add("walk dog", 2)
        repo.add("milkshake", 3)
        assertEquals(listOf("milkshake", "Buy MILK"), repo.search("Milk").map { it.text })
        assertEquals(emptyList(), repo.search("cat"))
    }

    @Test
    fun searchTreatsWildcardsLiterally() = runTest {
        val repo = repo()
        repo.add("100% done", 1)
        repo.add("snake_case", 2)
        repo.add("snakeXcase", 3)
        assertEquals(listOf("100% done"), repo.search("%").map { it.text })
        assertEquals(listOf("snake_case"), repo.search("_").map { it.text })
    }
}
