import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AllocateTest {
    @Test fun evenSplit() = assertEquals(listOf(50L, 50L), allocate(100, listOf(1, 1)))
    @Test fun leftoverGoesToLowerIndexOnTie() = assertEquals(listOf(34L, 33L, 33L), allocate(100, listOf(1, 1, 1)))
    @Test fun exactProportions() = assertEquals(listOf(1L, 2L), allocate(3, listOf(1, 2)))
    @Test fun largestRemainderBeatsLowerIndex() = assertEquals(listOf(0L, 1L, 1L), allocate(2, listOf(1, 2, 2)))
    @Test fun zeroWeightGetsNothing() = assertEquals(listOf(0L, 100L, 0L), allocate(100, listOf(0, 5, 0)))
    @Test fun zeroWeightGetsNothingWithLeftover() = assertEquals(listOf(34L, 0L, 33L, 33L), allocate(100, listOf(1, 0, 1, 1)))
    @Test fun zeroTotal() = assertEquals(listOf(0L, 0L), allocate(0, listOf(3, 4)))
    @Test fun negativeMirrors() {
        assertEquals(listOf(-34L, -33L, -33L), allocate(-100, listOf(1, 1, 1)))
        assertEquals(allocate(7, listOf(3, 5, 9)).map { -it }, allocate(-7, listOf(3, 5, 9)))
    }
    @Test fun exactProportions2() = assertEquals(listOf(3L, 4L, 3L), allocate(10, listOf(3, 4, 3)))
    @Test fun distinctRemainders() {
        // 10 * [1,2,4]/7 = 1.428, 2.857, 5.714 -> floors 1,2,5 leftover 2 -> to .857 then .714
        assertEquals(listOf(1L, 3L, 6L), allocate(10, listOf(1, 2, 4)))
    }
    @Test fun hugeValuesNoOverflow() {
        val r = allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, r.sum())
        assertEquals(listOf(3074457345618258603L, 3074457345618258602L, 3074457345618258602L), r)
    }
    @Test fun hugeNegative() {
        val r = allocate(Long.MIN_VALUE + 1, listOf(Int.MAX_VALUE, 1, Int.MAX_VALUE))
        assertEquals(Long.MIN_VALUE + 1, r.sum())
    }
    @Test fun manyWeightsSumExceedsInt() {
        val r = allocate(1_000_000_007L, List(10) { Int.MAX_VALUE })
        assertEquals(1_000_000_007L, r.sum())
        assertEquals(10, r.size)
    }
    @Test fun invalid() {
        assertFailsWith<IllegalArgumentException> { allocate(10, emptyList()) }
        assertFailsWith<IllegalArgumentException> { allocate(10, listOf(1, -1)) }
        assertFailsWith<IllegalArgumentException> { allocate(10, listOf(0, 0)) }
    }
}
