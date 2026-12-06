import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CronTest {
    private fun t(y: Int, mo: Int, d: Int, h: Int, mi: Int) = LocalDateTime.of(y, mo, d, h, mi)
    private fun next(e: String, after: LocalDateTime) = nextRun(e, after)

    @Test fun everyMinuteIsStrictlyAfter() {
        assertEquals(t(2024, 1, 1, 10, 31), next("* * * * *", t(2024, 1, 1, 10, 30)))
        assertEquals(t(2024, 1, 1, 10, 31), next("* * * * *", LocalDateTime.of(2024, 1, 1, 10, 30, 45, 123)))
    }
    @Test fun rollsOverYear() {
        assertEquals(t(2025, 1, 1, 0, 0), next("0 0 1 1 *", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2025, 1, 1, 23, 59), next("59 23 * * *", t(2024, 12, 31, 23, 59)))
        assertEquals(t(2025, 1, 1, 0, 59), next("59 * * * *", t(2024, 12, 31, 23, 59)))
    }
    @Test fun steps() {
        assertEquals(t(2024, 1, 1, 10, 45), next("*/15 * * * *", t(2024, 1, 1, 10, 30)))
        assertEquals(t(2024, 1, 1, 13, 0), next("0 8-18/5 * * *", t(2024, 1, 1, 8, 0)))
        assertEquals(t(2024, 1, 1, 13, 0), next("0 8-18/5 * * *", t(2024, 1, 1, 8, 30)))
        assertEquals(t(2024, 1, 1, 18, 0), next("0 8-18/5 * * *", t(2024, 1, 1, 13, 0)))
        assertEquals(t(2024, 1, 2, 8, 0), next("0 8-18/5 * * *", t(2024, 1, 1, 18, 0)))
    }
    @Test fun listsAndRanges() {
        assertEquals(t(2024, 1, 1, 10, 20), next("5,20,40-42 10 * * *", t(2024, 1, 1, 10, 5)))
        assertEquals(t(2024, 1, 1, 10, 41), next("5,20,40-42 10 * * *", t(2024, 1, 1, 10, 40)))
    }
    @Test fun dowSundayZeroAndSeven() {
        // 2024-01-07 is a Sunday
        assertEquals(t(2024, 1, 7, 0, 0), next("0 0 * * 0", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 7, 0, 0), next("0 0 * * 7", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 5, 0, 0), next("0 0 * * 5-7", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 7, 0, 0), next("0 0 * * 5-7", t(2024, 1, 6, 0, 0)))
        assertEquals(t(2024, 1, 3, 0, 0), next("0 0 * * 1-7/2", t(2024, 1, 1, 0, 0)))
    }
    @Test fun domAndDowBothRestrictedIsOr() {
        // 15th OR Monday. 2024-01-01 is Monday.
        assertEquals(t(2024, 1, 8, 0, 0), next("0 0 15 * 1", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 15, 0, 0), next("0 0 15 * 1", t(2024, 1, 14, 0, 0)))
        assertEquals(t(2024, 1, 15, 0, 0), next("0 0 15 * 1", t(2024, 1, 14, 5, 0)))
    }
    @Test fun domRestrictedDowStarIsAnd() {
        assertEquals(t(2024, 1, 15, 0, 0), next("0 0 15 * *", t(2024, 1, 1, 0, 0)))
        assertEquals(t(2024, 1, 8, 0, 0), next("0 0 * * 1", t(2024, 1, 1, 0, 0)))
    }
    @Test fun starWithStepCountsAsStarForDayRule() {
        // Vixie: a field starting with '*' (even */2) makes the day rule AND
        // dom */2 (odd days) AND Monday: Mondays on odd days
        assertEquals(t(2024, 1, 15, 0, 0), next("0 0 */2 * 1", t(2024, 1, 1, 0, 0)))
        // dom 1, dow */2 (Sun,Tue,Thu,Sat): Jan 1 2024 is Monday -> no; Feb 1 2024 is Thursday -> yes
        assertEquals(t(2024, 2, 1, 0, 0), next("0 0 1 * */2", t(2024, 1, 1, 0, 0)))
    }
    @Test fun leapDay() {
        assertEquals(t(2024, 2, 29, 12, 0), next("0 12 29 2 *", t(2023, 3, 1, 0, 0)))
        assertEquals(t(2028, 2, 29, 12, 0), next("0 12 29 2 *", t(2024, 2, 29, 12, 0)))
        assertEquals(t(2104, 2, 29, 12, 0), next("0 12 29 2 *", t(2096, 2, 29, 12, 0)))
    }
    @Test fun day31SkipsShortMonths() {
        assertEquals(t(2024, 3, 31, 0, 0), next("0 0 31 * *", t(2024, 1, 31, 0, 0)))
        assertEquals(t(2024, 5, 31, 0, 0), next("0 0 31 4-5 *", t(2024, 1, 1, 0, 0)))
    }
    @Test fun invalidExpressions() {
        val bad = listOf(
            "", "* * * *", "* * * * * *", "*  * * * *", " * * * * *", "* * * * * ",
            "60 * * * *", "* 24 * * *", "* * 0 * *", "* * 32 * *", "* * * 0 *", "* * * 13 *", "* * * * 8",
            "-1 * * * *", "a * * * *", "1- * * * *", "-5 * * * *", "5-1 * * * *", "*/0 * * * *", "*/ * * * *",
            "1,,2 * * * *", ",1 * * * *", "1, * * * *", "5/2 * * * *", "*/2/3 * * * *", "1-2-3 * * * *",
            "+1 * * * *", "1.5 * * * *", "** * * * *", "*/-1 * * * *", "JAN * * * *", "* * * JAN *", "* * * * MON", "@daily",
            "0 0 31 2 *", "0 0 30 2 *", "0 0 31 4 *", "0 0 31 2,4,6,9,11 *"
        )
        for (e in bad) {
            assertFailsWith<IllegalArgumentException>("expected failure for '$e'") { next(e, t(2024, 1, 1, 0, 0)) }
        }
    }
    @Test fun dayThirtyOneFebWithDowRestrictedIsOrAndStillMatches() {
        // Vixie ORs dom and dow when both restricted, so this matches Mondays in February
        assertEquals(t(2024, 2, 5, 0, 0), next("0 0 31 2 1", t(2024, 1, 1, 0, 0)))
    }
}
