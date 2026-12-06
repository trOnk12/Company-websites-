import java.time.LocalDateTime
import kotlin.test.*

class CronTest {
    private fun t(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int = 0) = LocalDateTime.of(y, mo, d, h, mi, s, 5)
    private fun run(e: String, a: LocalDateTime) = nextRun(e, a)

    @Test fun basics() {
        assertEquals(t(2024, 1, 1, 0, 1).withNano(0), run("* * * * *", t(2024, 1, 1, 0, 0, 30)))
        assertEquals(t(2024, 1, 1, 0, 15).withNano(0), run("*/15 * * * *", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 1, 8, 0).withNano(0), run("0 8-18/5 * * *", t(2023, 12, 31, 23, 59)))
        assertEquals(t(2024, 1, 1, 13, 0).withNano(0), run("0 8-18/5 * * *", t(2024, 1, 1, 8, 30)))
    }
    @Test fun dayFieldsOr() {
        // 2024-01-01 is Monday. "13th or Friday": next is Friday Jan 5.
        assertEquals(t(2024, 1, 5, 0, 0).withNano(0), run("0 0 13 * 5", t(2024, 1, 1, 0, 0)))
        // dom * and dow restricted -> only dow
        assertEquals(t(2024, 1, 7, 0, 0).withNano(0), run("0 0 * * 0", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 7, 0, 0).withNano(0), run("0 0 * * 7", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 7, 0, 0).withNano(0), run("0 0 * * 5-7", t(2024, 1, 6, 0, 0)))
    }
    @Test fun leap() {
        assertEquals(t(2028, 2, 29, 0, 0).withNano(0), run("0 0 29 2 *", t(2024, 3, 1, 0, 0)))
    }
    @Test fun invalid() {
        for (e in listOf("0 0 31 2 *", "* * * *", "* * * * * *", "60 * * * *", "* 24 * * *", "* * 0 * *",
            "* * * 13 *", "* * * * 8", "5-1 * * * *", "*/0 * * * *", "5/10 * * * *", "a * * * *", "1,,2 * * * *",
            "  * * * * *", "* * * * *  ", "0 0 31 4,6,9,11 *", "-1 * * * *"))
            assertFailsWith<IllegalArgumentException>(e) { run(e, t(2024, 1, 1, 0, 0)) }
    }
}
