import java.math.BigInteger
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AllocateTest {
    @Test fun splitsEvenly() = assertEquals(listOf(50L, 50L), allocate(100, listOf(1, 1)))

    @Test fun leftoverCentGoesToLowerIndexOnTie() =
        assertEquals(listOf(34L, 33L, 33L), allocate(100, listOf(1, 1, 1)))

    @Test fun largestRemainderGetsTheCent() =
        // exact shares 3.33.., 3.33.., 3.33.. -> tie; use unequal: 10 * [1,2,3,4] / 10 exact
        assertEquals(listOf(1L, 2L, 3L, 4L), allocate(10, listOf(1, 2, 3, 4)))

    @Test fun largestRemainderBeatsLowerIndex() {
        // 8 * [3,1,1] / 5 = 4.8, 1.6, 1.6 -> floors 4,1,1, two cents left, remainders .8 .6 .6
        assertEquals(listOf(5L, 2L, 1L), allocate(8, listOf(3, 1, 1)))
        // 7 * [1,1,3] / 5 = 1.4, 1.4, 4.2 -> floors 1,1,4, one cent left, tie on .4 -> index 0
        assertEquals(listOf(2L, 1L, 4L), allocate(7, listOf(1, 1, 3)))
        // 10 * [5,3,2] ... 5 * [1,3] / 4 = 1.25, 3.75 -> floors 1,3, leftover 1 goes to .75 (index 1)
        assertEquals(listOf(1L, 4L), allocate(5, listOf(1, 3)))
    }

    @Test fun zeroWeightGetsNothing() {
        assertEquals(listOf(0L, 100L, 0L), allocate(100, listOf(0, 5, 0)))
        assertEquals(listOf(34L, 0L, 33L, 33L), allocate(100, listOf(1, 0, 1, 1)))
    }

    @Test fun zeroTotal() = assertEquals(listOf(0L, 0L), allocate(0, listOf(3, 4)))

    @Test fun singleParty() = assertEquals(listOf(-7L), allocate(-7, listOf(9)))

    @Test fun negativeIsMirror() {
        assertEquals(listOf(-34L, -33L, -33L), allocate(-100, listOf(1, 1, 1)))
        assertEquals(allocate(8, listOf(3, 1, 1)).map { -it }, allocate(-8, listOf(3, 1, 1)))
    }

    @Test fun rejectsEmpty() { assertFailsWith<IllegalArgumentException> { allocate(10, emptyList()) } }
    @Test fun rejectsNegativeWeight() { assertFailsWith<IllegalArgumentException> { allocate(10, listOf(1, -1)) } }
    @Test fun rejectsAllZero() { assertFailsWith<IllegalArgumentException> { allocate(10, listOf(0, 0)) } }

    @Test fun noOverflowWithHugeValues() {
        val r = allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, r.sum())
        assertEquals(listOf(3074457345618258603L, 3074457345618258602L, 3074457345618258602L), r)
        val m = allocate(Long.MIN_VALUE + 1, listOf(Int.MAX_VALUE, 1))
        assertEquals(Long.MIN_VALUE + 1, m.sum())
    }

    @Test fun manyHugeWeightsDoNotOverflowSum() {
        val w = List(10) { Int.MAX_VALUE }
        val r = allocate(Long.MAX_VALUE, w)
        assertEquals(Long.MAX_VALUE, r.sum())
        assertEquals(10, r.size)
    }

    @Test fun randomisedProperties() {
        val rnd = Random(42)
        repeat(2000) {
            val n = rnd.nextInt(1, 8)
            val w = List(n) { if (rnd.nextInt(4) == 0) 0 else rnd.nextInt(0, 1000) }
            if (w.all { it == 0 }) return@repeat
            val total = rnd.nextLong(-100000, 100000)
            val r = allocate(total, w)
            assertEquals(n, r.size)
            assertEquals(total, r.sum())
            val s = w.sumOf { it.toLong() }
            for (i in 0 until n) {
                val num = BigInteger.valueOf(total) * BigInteger.valueOf(w[i].toLong())
                val exact = num.toBigDecimal().divide(BigInteger.valueOf(s).toBigDecimal(), 20, java.math.RoundingMode.HALF_EVEN)
                val diff = (exact - r[i].toBigDecimal()).abs()
                assert(diff < java.math.BigDecimal.ONE) { "share $i of $total/$w = ${r[i]} too far from $exact" }
            }
            assertEquals(allocate(-total, w), r.map { -it })
        }
    }
}
