import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CronTest {
    private fun dt(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Int = 0, n: Int = 0) =
        LocalDateTime.of(y, mo, d, h, mi, s, n)

    private fun next(expr: String, after: LocalDateTime) = nextRun(expr, after)

    @Test fun everyMinuteIsStrictlyAfter() {
        assertEquals(dt(2024, 1, 1, 10, 1), next("* * * * *", dt(2024, 1, 1, 10, 0)))
    }

    @Test fun secondsAndNanosAreDropped() {
        assertEquals(dt(2024, 1, 1, 10, 1), next("* * * * *", dt(2024, 1, 1, 10, 0, 30, 5)))
        assertEquals(dt(2024, 1, 1, 10, 30), next("30 * * * *", dt(2024, 1, 1, 10, 29, 59, 999)))
    }

    @Test fun exactMatchIsNotReturned() {
        assertEquals(dt(2024, 1, 1, 11, 30), next("30 * * * *", dt(2024, 1, 1, 10, 30)))
        assertEquals(dt(2024, 1, 1, 11, 30), next("30 * * * *", dt(2024, 1, 1, 10, 30, 0, 1)))
    }

    @Test fun rollsOverYear() {
        assertEquals(dt(2025, 1, 1, 0, 0), next("0 0 1 1 *", dt(2024, 6, 1, 0, 0)))
        assertEquals(dt(2025, 12, 31, 23, 59), next("59 23 31 12 *", dt(2024, 12, 31, 23, 59)))
    }

    @Test fun stepsAndRanges() {
        assertEquals(dt(2024, 1, 1, 10, 15), next("*/15 * * * *", dt(2024, 1, 1, 10, 0)))
        assertEquals(dt(2024, 1, 1, 13, 0), next("0 8-18/5 * * *", dt(2024, 1, 1, 8, 0)))
        assertEquals(dt(2024, 1, 1, 18, 0), next("0 8-18/5 * * *", dt(2024, 1, 1, 13, 0)))
        assertEquals(dt(2024, 1, 2, 8, 0), next("0 8-18/5 * * *", dt(2024, 1, 1, 18, 0)))
    }

    @Test fun lists() {
        assertEquals(dt(2024, 1, 1, 10, 20), next("5,20,45 * * * *", dt(2024, 1, 1, 10, 5)))
        assertEquals(dt(2024, 1, 1, 10, 7), next("1-3,7,10-12/2 * * * *", dt(2024, 1, 1, 10, 3)))
        assertEquals(dt(2024, 1, 1, 10, 10), next("1-3,7,10-12/2 * * * *", dt(2024, 1, 1, 10, 7)))
        assertEquals(dt(2024, 1, 1, 10, 12), next("1-3,7,10-12/2 * * * *", dt(2024, 1, 1, 10, 10)))
    }

    @Test fun dayOfWeekSevenAndZeroAreSunday() {
        // 2024-01-07 is a Sunday
        assertEquals(dt(2024, 1, 7, 0, 0), next("0 0 * * 0", dt(2024, 1, 1, 0, 0)))
        assertEquals(dt(2024, 1, 7, 0, 0), next("0 0 * * 7", dt(2024, 1, 1, 0, 0)))
        assertEquals(dt(2024, 1, 6, 0, 0), next("0 0 * * 5-7", dt(2024, 1, 5, 0, 0)))
        assertEquals(dt(2024, 1, 7, 0, 0), next("0 0 * * 5-7", dt(2024, 1, 6, 0, 0)))
        assertEquals(dt(2024, 1, 2, 0, 0), next("0 0 * * 1-2", dt(2024, 1, 1, 0, 0)))
    }

    @Test fun dayOfWeekMonday() {
        assertEquals(dt(2024, 1, 8, 9, 0), next("0 9 * * 1", dt(2024, 1, 1, 9, 0)))
    }

    @Test fun domAndDowBothRestrictedMatchEither() {
        // 15th OR Monday. 2024-01-01 is a Monday.
        assertEquals(dt(2024, 1, 8, 0, 0), next("0 0 15 * 1", dt(2024, 1, 1, 0, 0)))
        assertEquals(dt(2024, 1, 15, 0, 0), next("0 0 15 * 1", dt(2024, 1, 14, 0, 0)))
        assertEquals(dt(2024, 1, 10, 0, 0), next("0 0 10 * 1", dt(2024, 1, 9, 0, 0)))
    }

    @Test fun domRestrictedDowStarUsesDomOnly() {
        assertEquals(dt(2024, 1, 15, 0, 0), next("0 0 15 * *", dt(2024, 1, 1, 0, 0)))
    }

    @Test fun dowRestrictedDomStarUsesDowOnly() {
        assertEquals(dt(2024, 1, 8, 0, 0), next("0 0 * * 1", dt(2024, 1, 1, 0, 0)))
    }

    @Test fun starWithStepCountsAsStarForDayCombining() {
        // Vixie: a field starting with '*' (even */2) means "unrestricted" for the OR rule -> AND.
        // */2 dom = odd days; Monday only -> days that are odd AND Monday.
        // 2024-01-01 Monday (odd). After it: Jan 8 even, Jan 15 odd Monday.
        assertEquals(dt(2024, 1, 15, 0, 0), next("0 0 */2 * 1", dt(2024, 1, 1, 0, 0)))
        assertEquals(dt(2024, 1, 15, 0, 0), next("0 0 15 * */1", dt(2024, 1, 1, 0, 0)))
    }

    @Test fun leapDay() {
        assertEquals(dt(2024, 2, 29, 0, 0), next("0 0 29 2 *", dt(2023, 3, 1, 0, 0)))
        assertEquals(dt(2028, 2, 29, 0, 0), next("0 0 29 2 *", dt(2024, 2, 29, 0, 0)))
        assertEquals(dt(2104, 2, 29, 0, 0), next("0 0 29 2 *", dt(2096, 2, 29, 0, 0)))
    }

    @Test fun monthSkipsShortMonths() {
        assertEquals(dt(2024, 3, 31, 0, 0), next("0 0 31 * *", dt(2024, 2, 1, 0, 0)))
        assertEquals(dt(2024, 5, 31, 0, 0), next("0 0 31 * *", dt(2024, 3, 31, 0, 0)))
    }

    @Test fun leapDayOnMonday() {
        // Feb 29 that is also a Monday (AND since both restricted? no: both restricted -> OR)
        // dom=29 month=2 dow=1 -> OR: any Feb 29 or any Monday in Feb.
        assertEquals(dt(2024, 2, 5, 0, 0), next("0 0 29 2 1", dt(2024, 2, 1, 0, 0)))
    }

    @Test fun starDomWithMonthAndDowAnd() {
        // "* dom" with restricted dow only: Feb Mondays
        assertEquals(dt(2024, 2, 5, 0, 0), next("0 0 * 2 1", dt(2024, 1, 20, 0, 0)))
    }

    @Test fun impossibleExpressionsThrow() {
        assertFailsWith<IllegalArgumentException> { next("0 0 31 2 *", dt(2024, 1, 1, 0, 0)) }
        assertFailsWith<IllegalArgumentException> { next("0 0 30 2 *", dt(2024, 1, 1, 0, 0)) }
        assertFailsWith<IllegalArgumentException> { next("0 0 31 4,6,9,11 *", dt(2024, 1, 1, 0, 0)) }
    }

    @Test fun invalidSyntaxThrows() {
        val bad = listOf(
            "", " ", "* * * *", "* * * * * *", "*  * * * *", " * * * * *", "* * * * * ",
            "60 * * * *", "* 24 * * *", "* * 0 * *", "* * 32 * *", "* * * 0 *", "* * * 13 *", "* * * * 8",
            "-1 * * * *", "a * * * *", "1- * * * *", "-5 * * * *", "5-1 * * * *", "*/0 * * * *", "1-5/0 * * * *",
            "*/ * * * *", ", * * * *", "1,,2 * * * *", "1, * * * *", "*/-1 * * * *", "1/5 * * * *",
            "*/2/3 * * * *", "1-2-3 * * * *", "1.5 * * * *", "+5 * * * *", "* * * JAN *", "* * * * MON", "@daily",
            "0-60 * * * *", "* 0-24 * * *", "* * * * 0-8", "99999999999999999999 * * * *",
            "\t* * * * *"
        )
        for (expr in bad) {
            assertFailsWith<IllegalArgumentException>("expected failure for '$expr'") { next(expr, dt(2024, 1, 1, 0, 0)) }
        }
    }

    @Test fun boundaryValuesAreAccepted() {
        assertEquals(dt(2024, 1, 1, 0, 59), next("59 0 1 1 1", dt(2024, 1, 1, 0, 0)))
        assertEquals(dt(2024, 1, 1, 23, 0), next("0 23 * * *", dt(2024, 1, 1, 0, 0)))
        assertEquals(dt(2024, 12, 31, 0, 0), next("0 0 31 12 *", dt(2024, 1, 1, 0, 0)))
    }

    @Test fun stepOnStarInHours() {
        assertEquals(dt(2024, 1, 1, 12, 0), next("0 */6 * * *", dt(2024, 1, 1, 6, 0)))
        assertEquals(dt(2024, 1, 2, 0, 0), next("0 */6 * * *", dt(2024, 1, 1, 18, 0)))
    }

    @Test fun rangeStepStartsAtRangeStart() {
        assertEquals(dt(2024, 1, 1, 10, 5), next("5-20/10 * * * *", dt(2024, 1, 1, 10, 0)))
        assertEquals(dt(2024, 1, 1, 10, 15), next("5-20/10 * * * *", dt(2024, 1, 1, 10, 5)))
        assertEquals(dt(2024, 1, 1, 11, 5), next("5-20/10 * * * *", dt(2024, 1, 1, 10, 15)))
    }

    @Test fun dowStarStep() {
        // */2 on dow = 0,2,4,6 (Sun, Tue, Thu, Sat); dom is * so AND
        assertEquals(dt(2024, 1, 2, 0, 0), next("0 0 * * */2", dt(2024, 1, 1, 0, 0)))
    }
}
