import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CronTest {
    private fun dt(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int = 0, n: Int = 0) =
        LocalDateTime.of(y, mo, d, h, mi, s, n)

    @Test fun everyMinute() = assertEquals(dt(2024, 1, 1, 0, 1), nextRun("* * * * *", dt(2024, 1, 1, 0, 0)))
    @Test fun strictlyAfterDropsSeconds() =
        assertEquals(dt(2024, 1, 1, 0, 1), nextRun("* * * * *", dt(2024, 1, 1, 0, 0, 30, 5)))
    @Test fun exactMatchIsExcluded() = assertEquals(dt(2024, 1, 2, 5, 30), nextRun("30 5 * * *", dt(2024, 1, 1, 5, 30)))
    @Test fun sameDayLater() = assertEquals(dt(2024, 1, 1, 5, 30), nextRun("30 5 * * *", dt(2024, 1, 1, 5, 29, 59)))
    @Test fun stepStar() = assertEquals(dt(2024, 1, 1, 10, 15), nextRun("*/15 * * * *", dt(2024, 1, 1, 10, 1)))
    @Test fun stepRange() = assertEquals(dt(2024, 1, 1, 13, 0), nextRun("0 8-18/5 * * *", dt(2024, 1, 1, 9, 0)))
    @Test fun list() = assertEquals(dt(2024, 1, 1, 0, 20), nextRun("5,20,40 * * * *", dt(2024, 1, 1, 0, 5)))
    @Test fun listWithRanges() = assertEquals(dt(2024, 1, 1, 7, 0), nextRun("0 1-3,7,9-10 * * *", dt(2024, 1, 1, 3, 0)))
    @Test fun rollsOverYear() = assertEquals(dt(2025, 1, 1, 0, 0), nextRun("0 0 1 1 *", dt(2024, 6, 1, 0, 0)))
    @Test fun rollsOverMonthEnd() = assertEquals(dt(2024, 3, 1, 0, 0), nextRun("0 0 * * *", dt(2024, 2, 29, 12, 0)))
    @Test fun leapDay() = assertEquals(dt(2028, 2, 29, 0, 0), nextRun("0 0 29 2 *", dt(2024, 3, 1, 0, 0)))
    @Test fun dayOfMonth31SkipsShortMonths() = assertEquals(dt(2024, 3, 31, 0, 0), nextRun("0 0 31 * *", dt(2024, 2, 1, 0, 0)))

    // 2024-01-01 is a Monday
    @Test fun dowMonday() = assertEquals(dt(2024, 1, 8, 9, 0), nextRun("0 9 * * 1", dt(2024, 1, 1, 9, 0)))
    @Test fun dowZeroAndSevenAreSunday() {
        assertEquals(dt(2024, 1, 7, 0, 0), nextRun("0 0 * * 0", dt(2024, 1, 1, 0, 0)))
        assertEquals(dt(2024, 1, 7, 0, 0), nextRun("0 0 * * 7", dt(2024, 1, 1, 0, 0)))
    }
    @Test fun dowRangeIncludingSeven() {
        assertEquals(dt(2024, 1, 6, 0, 0), nextRun("0 0 * * 5-7", dt(2024, 1, 5, 0, 0)))
        assertEquals(dt(2024, 1, 7, 0, 0), nextRun("0 0 * * 5-7", dt(2024, 1, 6, 0, 0)))
        assertEquals(dt(2024, 1, 12, 0, 0), nextRun("0 0 * * 5-7", dt(2024, 1, 7, 0, 0)))
    }
    @Test fun dowZeroToSeven() = assertEquals(dt(2024, 1, 2, 0, 0), nextRun("0 0 * * 0-7", dt(2024, 1, 1, 0, 0)))
    @Test fun dowStep() = assertEquals(dt(2024, 1, 3, 0, 0), nextRun("0 0 * * 1-5/2", dt(2024, 1, 1, 0, 0)))

    @Test fun domAndDowBothRestrictedIsOr() {
        // 15th OR Monday
        assertEquals(dt(2024, 1, 8, 0, 0), nextRun("0 0 15 * 1", dt(2024, 1, 1, 0, 0)))
        assertEquals(dt(2024, 1, 15, 0, 0), nextRun("0 0 15 * 1", dt(2024, 1, 14, 0, 0)))
        assertEquals(dt(2024, 1, 15, 0, 0), nextRun("0 0 15 * 3", dt(2024, 1, 11, 0, 0)))
        assertEquals(dt(2024, 1, 10, 0, 0), nextRun("0 0 15 * 3", dt(2024, 1, 9, 0, 0)))
    }
    @Test fun starDomWithRestrictedDowIsAnd() =
        assertEquals(dt(2024, 1, 8, 0, 0), nextRun("0 0 * * 1", dt(2024, 1, 1, 0, 0)))
    @Test fun starStepDomCountsAsStarSoAnd() {
        // dom */2 (odd days) AND Monday: Jan 1 2024 is Monday and odd; next is Jan 15 (Mon, odd)
        assertEquals(dt(2024, 1, 15, 0, 0), nextRun("0 0 */2 * 1", dt(2024, 1, 1, 0, 0)))
    }
    @Test fun feb31ViaDowOrIsValid() =
        assertEquals(dt(2024, 2, 5, 0, 0), nextRun("0 0 31 2 1", dt(2024, 2, 1, 0, 0)))

    @Test fun feb29AndDowAreOr() = assertEquals(dt(2025, 2, 3, 0, 0), nextRun("0 0 29 2 1", dt(2024, 3, 1, 0, 0)))
    @Test fun feb29StarDowOnlyLeapYears() = assertEquals(dt(2096, 2, 29, 0, 0), nextRun("0 0 29 2 *", dt(2092, 3, 1, 0, 0)))
    @Test fun feb29GapOverCenturyNonLeap() = assertEquals(dt(2104, 2, 29, 0, 0), nextRun("0 0 29 2 *", dt(2096, 3, 1, 0, 0)))
    @Test fun invalidExpressions() {
        val bad = listOf(
            "", "* * * *", "* * * * * *", "60 * * * *", "* 24 * * *", "* * 0 * *", "* * 32 * *",
            "* * * 0 *", "* * * 13 *", "* * * * 8", "a * * * *", "5-1 * * * *", "*/0 * * * *", "*/ * * * *",
            "1,,2 * * * *", ",1 * * * *", "1- * * * *", "-1 * * * *", "*  * * * *", " * * * * *", "* * * * * ",
            "1/5 * * * *", "*/5/2 * * * *", "-5 * * * *", "1-2-3 * * * *", "0 0 31 2 *", "0 0 30 2 *",
            "0 0 31 4 *", "0 0 31 4,6,9,11 *", "*/-1 * * * *", "+5 * * * *", "1.5 * * * *", "@daily", "* * * JAN *",
        )
        for (e in bad) assertFailsWith<IllegalArgumentException>("should reject '$e'") { nextRun(e, dt(2024, 1, 1, 0, 0)) }
    }
    @Test fun neverMatchingAfterRolloverOfStar() {
        assertFailsWith<IllegalArgumentException> { nextRun("0 0 30 2 *", dt(2024, 1, 1, 0, 0)) }
    }
}
