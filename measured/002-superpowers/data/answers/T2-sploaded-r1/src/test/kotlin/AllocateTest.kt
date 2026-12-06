import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AllocateTest {
    @Test fun splitsEvenly() = assertEquals(listOf(50L, 50L), allocate(100, listOf(1, 1)))

    @Test fun leftoverGoesToLowerIndexOnTie() = assertEquals(listOf(34L, 33L, 33L), allocate(100, listOf(1, 1, 1)))

    @Test fun leftoverGoesToLargestRemainder() =
        // exact shares 3.333.. / 6.666.. -> floors 3,6, leftover 1 goes to larger remainder (index 1)
        assertEquals(listOf(3L, 7L), allocate(10, listOf(1, 2)))

    @Test fun zeroWeightGetsNothing() = assertEquals(listOf(0L, 10L, 0L), allocate(10, listOf(0, 5, 0)))

    @Test fun zeroTotal() = assertEquals(listOf(0L, 0L), allocate(0, listOf(3, 4)))

    @Test fun negativeIsMirror() {
        assertEquals(allocate(100, listOf(1, 1, 1)).map { -it }, allocate(-100, listOf(1, 1, 1)))
        assertEquals(listOf(-34L, -33L, -33L), allocate(-100, listOf(1, 1, 1)))
    }

    @Test fun emptyWeightsThrows() { assertFailsWith<IllegalArgumentException> { allocate(10, emptyList()) } }
    @Test fun negativeWeightThrows() { assertFailsWith<IllegalArgumentException> { allocate(10, listOf(1, -1)) } }
    @Test fun allZeroThrows() { assertFailsWith<IllegalArgumentException> { allocate(10, listOf(0, 0)) } }

    @Test fun hugeValuesDoNotOverflow() {
        val r = allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, r.sum())
        assertEquals(listOf(3074457345618258603L, 3074457345618258602L, 3074457345618258602L), r)
    }

    @Test fun minValuePlusOneMirrors() {
        val r = allocate(Long.MIN_VALUE + 1, listOf(Int.MAX_VALUE, 1, Int.MAX_VALUE))
        assertEquals(allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, 1, Int.MAX_VALUE)).map { -it }, r)
        assertEquals(Long.MIN_VALUE + 1, r.sum())
    }

    @Test fun sumAlwaysExactAndWithinOneCent() {
        val rnd = java.util.Random(42)
        repeat(2000) {
            val w = List(1 + rnd.nextInt(6)) { rnd.nextInt(1000) }.let { if (it.all { x -> x == 0 }) it + 1 else it }
            val t = rnd.nextLong() / (1L shl rnd.nextInt(60))
            val r = allocate(t, w)
            assertEquals(t, r.sum())
            val exact = java.math.BigDecimal(t).multiply(java.math.BigDecimal(1)) .let { e -> w.map { e.multiply(java.math.BigDecimal(it)).divide(java.math.BigDecimal(w.sum()), 30, java.math.RoundingMode.HALF_EVEN) } }
            r.forEachIndexed { i, s -> assert((java.math.BigDecimal(s) - exact[i]).abs() < java.math.BigDecimal.ONE) }
        }
    }
}
