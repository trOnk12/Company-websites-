import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CronTest {
    private fun t(y: Int, mo: Int, d: Int, h: Int, mi: Int) = LocalDateTime.of(y, mo, d, h, mi)

    @Test fun everyMinuteIsStrictlyAfter() {
        assertEquals(t(2024, 1, 1, 10, 1), nextRun("* * * * *", t(2024, 1, 1, 10, 0)))
        assertEquals(t(2024, 1, 1, 10, 1), nextRun("* * * * *", LocalDateTime.of(2024, 1, 1, 10, 0, 59, 5)))
    }

    @Test fun secondsAreDropped() {
        assertEquals(t(2024, 1, 1, 10, 30), nextRun("30 10 * * *", LocalDateTime.of(2024, 1, 1, 10, 29, 45, 999)))
        assertEquals(t(2024, 1, 2, 10, 30), nextRun("30 10 * * *", LocalDateTime.of(2024, 1, 1, 10, 30, 0, 1)))
    }

    @Test fun stepsRangesLists() {
        assertEquals(t(2024, 1, 1, 10, 15), nextRun("*/15 * * * *", t(2024, 1, 1, 10, 0)))
        assertEquals(t(2024, 1, 1, 13, 0), nextRun("0 8-18/5 * * *", t(2024, 1, 1, 8, 0)))
        assertEquals(t(2024, 1, 1, 18, 0), nextRun("0 8-18/5 * * *", t(2024, 1, 1, 13, 0)))
        assertEquals(t(2024, 1, 1, 10, 20), nextRun("5,20,40-42 * * * *", t(2024, 1, 1, 10, 5)))
        assertEquals(t(2024, 1, 1, 10, 41), nextRun("5,20,40-42 * * * *", t(2024, 1, 1, 10, 40)))
    }

    @Test fun rollsOverYear() {
        assertEquals(t(2025, 1, 1, 0, 0), nextRun("0 0 1 1 *", t(2024, 6, 1, 0, 0)))
        assertEquals(t(2025, 1, 1, 0, 0), nextRun("0 0 * * *", t(2024, 12, 31, 23, 59)))
    }

    @Test fun leapDay() {
        assertEquals(t(2028, 2, 29, 12, 0), nextRun("0 12 29 2 *", t(2024, 2, 29, 12, 0)))
    }

    @Test fun dayOfWeekOnly() {
        // 2024-01-01 is a Monday
        assertEquals(t(2024, 1, 8, 9, 0), nextRun("0 9 * * 1", t(2024, 1, 1, 9, 0)))
        assertEquals(t(2024, 1, 7, 0, 0), nextRun("0 0 * * 0", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 7, 0, 0), nextRun("0 0 * * 7", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 5, 0, 0), nextRun("0 0 * * 5-7", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 7, 0, 0), nextRun("0 0 * * 6-7", t(2024, 1, 6, 0, 0)))
    }

    @Test fun domAndDowBothRestrictedIsOr() {
        // 13th OR Friday. 2024-01-01 Monday: first Friday is Jan 5, before the 13th.
        assertEquals(t(2024, 1, 5, 0, 0), nextRun("0 0 13 * 5", t(2024, 1, 1, 0, 0)))
        // after Jan 12 (Fri): Jan 13 (Sat) matches by day of month
        assertEquals(t(2024, 1, 13, 0, 0), nextRun("0 0 13 * 5", t(2024, 1, 12, 0, 0)))
    }

    @Test fun starInOneFieldMeansAnd() {
        // */2 starts with * so dow restriction ANDs: odd/even handled by dom, must also be Monday
        // days 1,3,5,... that are Monday: Jan 1 2024 is Monday; next Monday with odd day: Jan 15
        assertEquals(t(2024, 1, 15, 0, 0), nextRun("0 0 */2 * 1", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 3, 0, 0), nextRun("0 0 */2 * *", t(2024, 1, 1, 0, 0)))
    }

    @Test fun impossibleDatesThrow() {
        assertFailsWith<IllegalArgumentException> { nextRun("0 0 31 2 *", t(2024, 1, 1, 0, 0)) }
        assertFailsWith<IllegalArgumentException> { nextRun("0 0 31 4 *", t(2024, 1, 1, 0, 0)) }
        assertFailsWith<IllegalArgumentException> { nextRun("0 0 30 2 *", t(2024, 1, 1, 0, 0)) }
    }

    @Test fun invalidExpressionsThrow() {
        listOf(
            "", "* * * *", "* * * * * *", "*  * * * *", " * * * * *", "* * * * * ",
            "60 * * * *", "* 24 * * *", "* * 0 * *", "* * 32 * *", "* * * 0 *", "* * * 13 *", "* * * * 8",
            "5-1 * * * *", "*/0 * * * *", "*/-1 * * * *", "a * * * *", "1- * * * *", "-1 * * * *",
            ", * * * *", "1, * * * *", "1,,2 * * * *", "*/ * * * *", "1-2-3 * * * *", "*/2/3 * * * *",
            "JAN * * * *", "* * * JAN *", "* * * * MON", "@daily", "+5 * * * *", "1.5 * * * *",
            "1-70 * * * *",
        ).forEach { e ->
            assertFailsWith<IllegalArgumentException>("should reject '$e'") { nextRun(e, t(2024, 1, 1, 0, 0)) }
        }
    }
}
