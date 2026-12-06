import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AllocateTest {
    @Test fun splitsEvenly() = assertEquals(listOf(50L, 50L), allocate(100, listOf(1, 1)))
    @Test fun leftoverGoesToLowerIndexOnTie() = assertEquals(listOf(34L, 33L, 33L), allocate(100, listOf(1, 1, 1)))
    @Test fun largestRemainderWins() = assertEquals(listOf(1L, 2L), allocate(3, listOf(1, 2)).let { listOf(it[0], it[1]) })
    @Test fun remainderOrder() = assertEquals(listOf(0L, 1L, 1L), allocate(2, listOf(1, 2, 2)).let { listOf(0L, it[1], it[2]) })
    @Test fun zeroWeightGetsNothing() = assertEquals(listOf(0L, 5L), allocate(5, listOf(0, 3)))
    @Test fun negativeMirrors() = assertEquals(allocate(101, listOf(3, 5, 7)).map { -it }, allocate(-101, listOf(3, 5, 7)))
    @Test fun noOverflow() {
        val r = allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, Int.MAX_VALUE, 1))
        assertEquals(Long.MAX_VALUE, r.sum())
        val m = allocate(Long.MIN_VALUE + 1, listOf(Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(Long.MIN_VALUE + 1, m.sum())
    }
    @Test fun invalid() {
        assertFailsWith<IllegalArgumentException> { allocate(1, emptyList()) }
        assertFailsWith<IllegalArgumentException> { allocate(1, listOf(1, -1)) }
        assertFailsWith<IllegalArgumentException> { allocate(1, listOf(0, 0)) }
    }
}
