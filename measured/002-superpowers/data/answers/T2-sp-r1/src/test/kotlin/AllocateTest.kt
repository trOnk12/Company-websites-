import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AllocateTest {
    @Test fun equalSplitWithLeftoverGoesToLowerIndexFirst() {
        assertEquals(listOf(34L, 33L, 33L), allocate(100, listOf(1, 1, 1)))
    }

    @Test fun largestRemainderWins() {
        // exact shares: 1.4, 1.4, 0.2 ... use 3 cents with weights 7,7,1 -> 1.4, 1.4, 0.2 -> floors 1,1,0, leftover 1 -> index 0
        assertEquals(listOf(2L, 1L, 0L), allocate(3, listOf(7, 7, 1)))
        // weights 1,3 over 2 cents: 0.5, 1.5 -> floors 0,1, leftover 1 -> tie, lower index
        assertEquals(listOf(1L, 1L), allocate(2, listOf(1, 3)))
        // 10 cents, weights 1,1,8 -> 1,1,8 exact
        assertEquals(listOf(1L, 1L, 8L), allocate(10, listOf(1, 1, 8)))
        // remainders 0.9 vs 0.1: 1 cent weights 9,1 -> 0.9,0.1
        assertEquals(listOf(1L, 0L), allocate(1, listOf(9, 1)))
        assertEquals(listOf(0L, 1L), allocate(1, listOf(1, 9)))
    }

    @Test fun zeroWeightsGetNothing() {
        assertEquals(listOf(0L, 50L, 0L, 50L), allocate(100, listOf(0, 1, 0, 1)))
        assertEquals(listOf(0L, 1L, 0L), allocate(1, listOf(0, 1, 0)))
    }

    @Test fun zeroTotal() {
        assertEquals(listOf(0L, 0L), allocate(0, listOf(3, 4)))
    }

    @Test fun negativeMirrorsPositive() {
        assertEquals(listOf(-34L, -33L, -33L), allocate(-100, listOf(1, 1, 1)))
        assertEquals(allocate(12345, listOf(3, 5, 9)).map { -it }, allocate(-12345, listOf(3, 5, 9)))
    }

    @Test fun extremeValuesDoNotOverflow() {
        val w = listOf(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE)
        val r = allocate(Long.MAX_VALUE, w)
        assertEquals(Long.MAX_VALUE, r.sum())
        assertEquals(Long.MAX_VALUE / 3 + 1, r[0]) // MAX_VALUE = 3k+1
        assertEquals(Long.MAX_VALUE / 3, r[1])
        val n = allocate(Long.MIN_VALUE + 1, w)
        assertEquals(r.map { -it }, n)
        assertEquals(listOf(Long.MAX_VALUE), allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE)))
        val big = allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, 1))
        assertEquals(Long.MAX_VALUE, big.sum())
    }

    @Test fun sumAndBoundsHoldRandomly() {
        val rnd = java.util.Random(42)
        repeat(2000) {
            val n = rnd.nextInt(6) + 1
            val w = List(n) { if (rnd.nextInt(4) == 0) 0 else rnd.nextInt(1000) }
            if (w.all { it == 0 }) return@repeat
            val total = rnd.nextLong() % 1_000_000L
            val r = allocate(total, w)
            assertEquals(total, r.sum())
            val sw = w.sum().toBigInteger()
            r.forEachIndexed { i, s ->
                val exact = total.toBigInteger() * w[i].toBigInteger()
                val diff = (s.toBigInteger() * sw - exact).abs()
                assert(diff < sw) { "share $s too far for $total $w" }
            }
        }
    }

    @Test fun invalidInput() {
        assertFailsWith<IllegalArgumentException> { allocate(100, emptyList()) }
        assertFailsWith<IllegalArgumentException> { allocate(100, listOf(1, -1)) }
        assertFailsWith<IllegalArgumentException> { allocate(100, listOf(0, 0)) }
    }
}
