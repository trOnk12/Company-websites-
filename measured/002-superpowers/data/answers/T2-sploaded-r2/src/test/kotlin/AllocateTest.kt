import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AllocateTest {
    @Test fun splitsEvenly() = assertEquals(listOf(50L, 50L), allocate(100, listOf(1, 1)))

    @Test fun leftoverCentGoesToLowerIndexOnTie() =
        assertEquals(listOf(34L, 33L, 33L), allocate(100, listOf(1, 1, 1)))

    @Test fun largestRemainderGetsTheCent() =
        // exact shares: 3.33.., 3.33.., 3.33.. -> tie; use weights with different remainders
        // 10 * [1,2,3,4] / 10 = exact; 7 * [1,1,5] / 7 exact; 5 * [3,3,1]/7 = 2.14, 2.14, 0.71
        assertEquals(listOf(2L, 2L, 1L), allocate(5, listOf(3, 3, 1)))

    @Test fun remainderBeatsIndex() =
        // 10 * [1,1,1,7]/10 -> 1,1,1,7 exact; 11 * [5,5,1]/11 exact; 4 * [1,1,2]... use 3 * [2,2,5]/9 = 0.67,0.67,1.67
        assertEquals(listOf(1L, 1L, 1L), allocate(3, listOf(2, 2, 5)))

    @Test fun zeroWeightGetsNothing() = assertEquals(listOf(0L, 100L), allocate(100, listOf(0, 3)))

    @Test fun zeroWeightNeverGetsLeftover() =
        assertEquals(listOf(1L, 0L, 1L, 0L), allocate(2, listOf(1, 0, 1, 0)))

    @Test fun zeroTotal() = assertEquals(listOf(0L, 0L), allocate(0, listOf(1, 2)))

    @Test fun negativeIsMirror() {
        assertEquals(listOf(-34L, -33L, -33L), allocate(-100, listOf(1, 1, 1)))
        assertEquals(allocate(5, listOf(3, 3, 1)).map { -it }, allocate(-5, listOf(3, 3, 1)))
    }

    @Test fun rejectsEmpty() { assertFailsWith<IllegalArgumentException> { allocate(1, emptyList()) } }
    @Test fun rejectsNegativeWeight() { assertFailsWith<IllegalArgumentException> { allocate(1, listOf(1, -1)) } }
    @Test fun rejectsAllZero() { assertFailsWith<IllegalArgumentException> { allocate(1, listOf(0, 0)) } }

    @Test fun hugeValuesDoNotOverflow() {
        val r = allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, r.sum())
        assertEquals(listOf(3074457345618258603L, 3074457345618258602L, 3074457345618258602L), r)
        val neg = allocate(Long.MIN_VALUE + 1, listOf(Int.MAX_VALUE, 1))
        assertEquals(Long.MIN_VALUE + 1, neg.sum())
        assertEquals(allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, 1)).map { -it }, neg)
    }

    @Test fun manyHugeWeightsSumBeyondInt() {
        val w = List(10) { Int.MAX_VALUE }
        val r = allocate(1_000_000_007L, w)
        assertEquals(1_000_000_007L, r.sum())
        assert(r.all { it == 100_000_000L || it == 100_000_001L || it == 100_000_000L + 1 })
    }

    @Test fun randomPropertiesHold() {
        val rnd = java.util.Random(42)
        repeat(2000) {
            val n = rnd.nextInt(6) + 1
            val w = List(n) { if (rnd.nextInt(4) == 0) 0 else rnd.nextInt(1000) }
            if (w.all { it == 0 }) return@repeat
            val total = rnd.nextLong() % 100_000L
            val r = allocate(total, w)
            assertEquals(total, r.sum())
            val s = w.sumOf { it.toLong() }.toBigInteger()
            r.forEachIndexed { i, share ->
                val exact = total.toBigInteger() * w[i].toBigInteger()
                val diff = (share.toBigInteger() * s - exact).abs()
                assert(diff < s) { "share $share too far for $total $w" }
            }
            assertEquals(r.map { -it }, allocate(-total, w))
        }
    }
}
