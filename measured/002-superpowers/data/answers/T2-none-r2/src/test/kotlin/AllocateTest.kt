import kotlin.test.*

class AllocateTest {
    @Test fun basic() = assertEquals(listOf(34L, 33L, 33L), allocate(100, listOf(1, 1, 1)))
    @Test fun weighted() = assertEquals(listOf(50L, 30L, 20L), allocate(100, listOf(5, 3, 2)))
    @Test fun zeroWeight() = assertEquals(listOf(0L, 10L), allocate(10, listOf(0, 1)))
    @Test fun tieGoesToLowerIndex() = assertEquals(listOf(1L, 1L, 0L), allocate(2, listOf(1, 1, 1)))
    @Test fun negativeMirror() = assertEquals(allocate(101, listOf(1, 2, 3)).map { -it }, allocate(-101, listOf(1, 2, 3)))
    @Test fun extremes() {
        val r = allocate(Long.MAX_VALUE, listOf(Int.MAX_VALUE, Int.MAX_VALUE, 1))
        assertEquals(Long.MAX_VALUE, r.sum())
        val m = allocate(Long.MIN_VALUE + 1, listOf(Int.MAX_VALUE, 7))
        assertEquals(Long.MIN_VALUE + 1, m.sum())
    }
    @Test fun errors() {
        assertFailsWith<IllegalArgumentException> { allocate(1, emptyList()) }
        assertFailsWith<IllegalArgumentException> { allocate(1, listOf(1, -1)) }
        assertFailsWith<IllegalArgumentException> { allocate(1, listOf(0, 0)) }
    }
}
