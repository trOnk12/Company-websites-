import kotlin.test.*
import java.time.LocalDateTime

class T5Test {
    private fun t(s: String) = LocalDateTime.parse(s)
    private fun next(e: String, after: String) = nextRun(e, t(after))
    private fun bad(e: String) { assertFailsWith<IllegalArgumentException>("'$e'") { nextRun(e, t("2026-12-06T10:00")) } }

    @Test fun everyMinuteDropsSeconds() = assertEquals(t("2026-12-06T10:08"), next("* * * * *", "2026-12-06T10:07:59.999"))
    @Test fun strictlyAfter() { assertEquals(t("2026-12-07T12:00"), next("0 12 * * *", "2026-12-06T12:00")); assertEquals(t("2026-12-06T12:00"), next("0 12 * * *", "2026-12-06T11:59:30")) }
    @Test fun stepMinutes() { assertEquals(t("2026-12-06T10:15"), next("*/15 * * * *", "2026-12-06T10:07")); assertEquals(t("2026-12-06T11:00"), next("*/7 * * * *", "2026-12-06T10:56")) }
    @Test fun listsAndRangeSteps() { assertEquals(t("2026-12-06T13:00"), next("0 8-18/5 * * *", "2026-12-06T08:00")); assertEquals(t("2026-12-06T10:10"), next("5,10 * * * *", "2026-12-06T10:05")) }
    @Test fun rollsOverYear() = assertEquals(t("2027-01-01T00:00"), next("0 0 1 1 *", "2026-06-01T00:00"))
    @Test fun leapDay() = assertEquals(t("2028-02-29T00:00"), next("0 0 29 2 *", "2026-03-01T00:00"))
    @Test fun skipsShortMonths() = assertEquals(t("2026-05-31T00:00"), next("0 0 31 * *", "2026-04-01T00:00"))
    @Test fun weekdaysOnly() = assertEquals(t("2026-12-07T08:30"), next("30 8 * * 1-5", "2026-12-04T09:00"))
    @Test fun sundayIsZeroAndSeven() { assertEquals(t("2026-12-13T00:00"), next("0 0 * * 7", "2026-12-06T10:00")); assertEquals(t("2026-12-13T00:00"), next("0 0 * * 0", "2026-12-06T10:00")) }
    @Test fun dayOfMonthOrDayOfWeekWhenBothRestricted() {
        assertEquals(t("2026-12-04T09:00"), next("0 9 13 * 5", "2026-12-03T09:00"))
        assertEquals(t("2026-12-13T09:00"), next("0 9 13 * 5", "2026-12-11T09:00"))
    }
    @Test fun onlyDayOfMonthWhenDayOfWeekIsStar() = assertEquals(t("2027-01-13T00:00"), next("0 0 13 * *", "2026-12-13T00:00"))
    @Test fun rejectsOutOfRange() { bad("60 * * * *"); bad("* 24 * * *"); bad("* * 0 * *"); bad("* * 32 * *"); bad("* * * 13 *"); bad("* * * 0 *"); bad("* * * * 8") }
    @Test fun rejectsBadSyntax() { bad("* * * *"); bad("* * * * * *"); bad("a * * * *"); bad("*/0 * * * *"); bad("5-1 * * * *"); bad("1,,2 * * * *"); bad(""); bad("*  * * * *") }
    @Test fun rejectsNeverMatching() { bad("0 0 31 2 *"); bad("0 0 30 2 *"); bad("0 0 31 4,6,9,11 *") }
}
