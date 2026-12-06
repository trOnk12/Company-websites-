import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CronTest {
    private fun dt(s: String) = LocalDateTime.parse(s)
    private fun check(expr: String, after: String, expected: String) =
        assertEquals(dt(expected), nextRun(expr, dt(after)), "$expr after $after")

    @Test fun everyMinuteIsStrictlyAfter() = check("* * * * *", "2024-03-10T10:15:00", "2024-03-10T10:16:00")
    @Test fun secondsAndNanosAreDropped() =
        assertEquals(dt("2024-03-10T10:16:00"), nextRun("* * * * *", dt("2024-03-10T10:15:59.999999999")))
    @Test fun exactMatchIsNotReturned() = check("15 10 * * *", "2024-03-10T10:15:00", "2024-03-11T10:15:00")
    @Test fun matchLaterSameHour() = check("30 10 * * *", "2024-03-10T10:15:20", "2024-03-10T10:30:00")
    @Test fun stepStar() = check("*/15 * * * *", "2024-03-10T10:15:00", "2024-03-10T10:30:00")
    @Test fun rangeWithStep() = check("0 8-18/5 * * *", "2024-03-10T09:00:00", "2024-03-10T13:00:00")
    @Test fun list() = check("5,10-12,50 * * * *", "2024-03-10T10:12:00", "2024-03-10T10:50:00")
    @Test fun rollsOverYear() = check("0 0 1 1 *", "2024-03-10T10:15:00", "2025-01-01T00:00:00")
    @Test fun rollsOverMonthEnd() = check("0 0 * * *", "2024-12-31T23:59:30", "2025-01-01T00:00:00")
    @Test fun leapDay() = check("0 0 29 2 *", "2024-03-10T00:00:00", "2028-02-29T00:00:00")
    @Test fun leapDayAcrossCenturyGap() = check("0 0 29 2 *", "2096-03-01T00:00:00", "2104-02-29T00:00:00")
    @Test fun dayOfMonth31SkipsShortMonths() = check("0 0 31 * *", "2024-04-01T00:00:00", "2024-05-31T00:00:00")

    @Test fun dowSundayZeroAndSeven() {
        check("0 0 * * 0", "2024-03-10T00:00:00", "2024-03-17T00:00:00") // 2024-03-10 is a Sunday
        check("0 0 * * 7", "2024-03-10T00:00:00", "2024-03-17T00:00:00")
    }
    @Test fun dowRangeEndingAtSeven() = check("0 0 * * 5-7", "2024-03-11T00:00:00", "2024-03-15T00:00:00")
    @Test fun dowRangeWithSevenIncludesSunday() = check("0 0 * * 6-7", "2024-03-08T00:00:00", "2024-03-09T00:00:00")
    @Test fun dowStepStar() = check("0 0 * * */2", "2024-03-10T00:00:00", "2024-03-12T00:00:00") // 0,2,4,6
    @Test fun dowMonday() = check("0 9 * * 1", "2024-03-10T10:00:00", "2024-03-11T09:00:00")

    @Test fun domAndDowBothRestrictedIsOr() {
        // 13th of the month OR any Friday
        check("0 0 13 * 5", "2024-03-01T00:00:00", "2024-03-08T00:00:00")
        check("0 0 13 * 5", "2024-03-08T00:00:00", "2024-03-13T00:00:00")
        check("0 0 13 * 5", "2024-03-13T00:00:00", "2024-03-15T00:00:00")
    }
    @Test fun domStarDowRestrictedUsesOnlyDow() = check("0 0 * * 1", "2024-03-01T00:00:00", "2024-03-04T00:00:00")
    @Test fun domRestrictedDowStarUsesOnlyDom() = check("0 0 15 * *", "2024-03-01T00:00:00", "2024-03-15T00:00:00")
    @Test fun starStepDomCountsAsStarSoAnd() {
        // dom "*/2" starts with '*', so it is ANDed with dow: odd days (1,3,...) that are Mondays
        check("0 0 */2 * 1", "2024-03-01T00:00:00", "2024-03-11T00:00:00")
    }
    @Test fun starStepDowCountsAsStarSoAnd() {
        // dow "*/2" = Sun,Tue,Thu,Sat ANDed with dom 15 -> 2024-03-15 is Friday, so skip; 2024-06-15 is Saturday
        check("0 0 15 * */2", "2024-03-01T00:00:00", "2024-06-15T00:00:00")
    }
    @Test fun domDowOrWorksForFeb30ViaDow() = check("0 0 30 2 1", "2024-02-01T00:00:00", "2024-02-05T00:00:00")

    @Test fun invalidExpressions() {
        listOf(
            "", "* * * *", "* * * * * *", "*  * * * *", " * * * * *", "* * * * * ", "60 * * * *", "* 24 * * *", "* * 0 * *",
            "* * 32 * *", "* * * 0 *", "* * * 13 *", "* * * * 8", "-1 * * * *", "a * * * *", "5-3 * * * *", "*/0 * * * *",
            "*/ * * * *", "1- * * * *", "-5 * * * *", ",5 * * * *", "5, * * * *", "1,,2 * * * *", "5/2 * * * *",
            "1-5/ * * * *", "*/-1 * * * *", "+5 * * * *", "1-2-3 * * * *", "* * * JAN *", "* * * * MON", "@daily",
            "0 0 31 2 *", "0 0 30 2 *", "0 0 31 4,6,9,11 *", "99999999999 * * * *", "*/2/3 * * * *", "* * * * 0-8",
        ).forEach { e ->
            assertFailsWith<IllegalArgumentException>("should reject '$e'") { nextRun(e, dt("2024-01-01T00:00:00")) }
        }
    }
    @Test fun feb29IsValid() = check("0 0 29 2 *", "2023-01-01T00:00:00", "2024-02-29T00:00:00")
}
