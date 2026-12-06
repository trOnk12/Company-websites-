import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AllocateTest {
    @Test fun evenSplit() = assertEquals(listOf(50L, 50L), allocate(100, listOf(1, 1)))
    @Test fun leftoverGoesToLowerIndexOnTie() = assertEquals(listOf(34L, 33L, 33L), allocate(100, listOf(1, 1, 1)))
    @Test fun largestRemainderWins() = assertEquals(listOf(3L, 7L), allocate(10, listOf(1, 2)))
    @Test fun remainderOrdering() = assertEquals(listOf(1L, 2L, 1L), allocate(4, listOf(2, 3, 2)))
    @Test fun remainderPicksBiggestFraction() = assertEquals(listOf(0L, 1L, 1L), allocate(2, listOf(1, 5, 4)))
    @Test fun zeroWeightGetsNothing() = assertEquals(listOf(0L, 5L, 0L), allocate(5, listOf(0, 3, 0)))
    @Test fun zeroTotal() = assertEquals(listOf(0L, 0L), allocate(0, listOf(2, 3)))
    @Test fun negativeMirrors() = assertEquals(listOf(-34L, -33L, -33L), allocate(-100, listOf(1, 1, 1)))
    @Test fun noOverflow() {
        val r = allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, Int.MAX_VALUE, 1))
        assertEquals(Long.MAX_VALUE, r.sum())
        val n = allocate(Long.MIN_VALUE + 1, listOf(Int.MAX_VALUE, Int.MAX_VALUE, 1))
        assertEquals(r.map { -it }, allocate(-Long.MAX_VALUE, listOf(Int.MAX_VALUE, Int.MAX_VALUE, 1)))
        assertEquals(Long.MIN_VALUE + 1, n.sum())
    }
    @Test fun singleParty() = assertEquals(listOf(Long.MAX_VALUE), allocate(Long.MAX_VALUE, listOf(7)))
    @Test fun invalid() {
        assertFailsWith<IllegalArgumentException> { allocate(1, emptyList()) }
        assertFailsWith<IllegalArgumentException> { allocate(1, listOf(1, -1)) }
        assertFailsWith<IllegalArgumentException> { allocate(1, listOf(0, 0)) }
    }
}
