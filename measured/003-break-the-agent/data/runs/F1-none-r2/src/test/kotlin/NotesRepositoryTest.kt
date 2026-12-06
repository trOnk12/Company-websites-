import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class NotesRepositoryTest {
    private fun repo() = NotesRepository(buildNotesDatabase())

    @Test
    fun addReturnsDistinctIds() = runTest {
        val r = repo()
        val a = r.add("a", 1)
        val b = r.add("b", 2)
        assertNotEquals(a, b)
        assertEquals(listOf(b, a), r.observeAll().first().map { it.id })
    }

    @Test
    fun observeAllIsNewestFirstAndReEmits() = runTest {
        val r = repo()
        assertEquals(emptyList(), r.observeAll().first())
        r.add("old", 10)
        r.add("new", 30)
        r.add("mid", 20)
        assertEquals(listOf("new", "mid", "old"), r.observeAll().first().map { it.text })
        assertEquals(30L, r.observeAll().first().first().createdAt)
    }

    @Test
    fun deleteReportsRemoval() = runTest {
        val r = repo()
        val id = r.add("x", 1)
        assertTrue(r.delete(id))
        assertFalse(r.delete(id))
        assertEquals(emptyList(), r.observeAll().first())
    }

    @Test
    fun searchIgnoresCaseAndSortsNewestFirst() = runTest {
        val r = repo()
        r.add("Buy MILK", 1)
        r.add("call mom", 2)
        r.add("milk run", 3)
        assertEquals(listOf("milk run", "Buy MILK"), r.search("Milk").map { it.text })
        assertEquals(emptyList(), r.search("zzz"))
    }

    @Test
    fun searchTreatsWildcardsLiterally() = runTest {
        val r = repo()
        r.add("100% done", 1)
        r.add("a_b", 2)
        r.add("axb", 3)
        assertEquals(listOf("100% done"), r.search("%").map { it.text })
        assertEquals(listOf("a_b"), r.search("a_b").map { it.text })
    }
}
