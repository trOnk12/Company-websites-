import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CronTest {
    private fun t(s: String) = LocalDateTime.parse(s)
    private fun next(e: String, a: String) = nextRun(e, t(a))

    @Test fun everyMinute() = assertEquals(t("2024-01-01T10:01:00"), next("* * * * *", "2024-01-01T10:00:30"))
    @Test fun strictlyAfter() = assertEquals(t("2024-01-02T00:00:00"), next("0 0 * * *", "2024-01-01T00:00:00"))
    @Test fun step() = assertEquals(t("2024-01-01T10:15:00"), next("*/15 * * * *", "2024-01-01T10:00:00"))
    @Test fun rangeStep() = assertEquals(t("2024-01-01T13:00:00"), next("0 8-18/5 * * *", "2024-01-01T10:00:00"))
    @Test fun list() = assertEquals(t("2024-01-01T10:30:00"), next("5,30 10 * * *", "2024-01-01T10:05:00"))
    @Test fun yearRollover() = assertEquals(t("2025-01-01T00:00:00"), next("0 0 1 1 *", "2024-06-01T00:00:00"))
    @Test fun sundayZeroAndSeven() {
        assertEquals(t("2024-01-07T00:00:00"), next("0 0 * * 0", "2024-01-01T00:00:00"))
        assertEquals(t("2024-01-07T00:00:00"), next("0 0 * * 7", "2024-01-01T00:00:00"))
    }
    @Test fun domOrDowWhenBothRestricted() {
        // 2024-01-01 is Monday. "15th or Friday": first Friday is Jan 5.
        assertEquals(t("2024-01-05T00:00:00"), next("0 0 15 * 5", "2024-01-01T00:00:00"))
        assertEquals(t("2024-01-15T00:00:00"), next("0 0 15 * 5", "2024-01-14T00:00:00"))
    }
    @Test fun starStepCountsAsStar() =
        // dom "*/2" starts with '*', so it is ANDed with Friday
        assertEquals(t("2024-01-05T00:00:00"), next("0 0 */2 * 5", "2024-01-01T00:00:00"))
    @Test fun leapDay() = assertEquals(t("2028-02-29T00:00:00"), next("0 0 29 2 *", "2024-02-29T00:00:00"))
    @Test fun dropsSeconds() = assertEquals(t("2024-01-01T10:01:00"), nextRun("* * * * *", t("2024-01-01T10:00:59.5")))
    @Test fun invalid() {
        for (e in listOf("", "* * * *", "* * * * * *", "60 * * * *", "* 24 * * *", "* * 0 * *", "* * 32 * *",
            "* * * 13 *", "* * * * 8", "5-1 * * * *", "*/0 * * * *", "5/2 * * * *", "a * * * *", "*  * * * *",
            "1,,2 * * * *", "-1 * * * *", "1- * * * *", "JAN * * * *", "@daily"))
            assertFailsWith<IllegalArgumentException>(e) { next(e, "2024-01-01T00:00:00") }
    }
    @Test fun neverMatches() {
        assertFailsWith<IllegalArgumentException> { next("0 0 31 2 *", "2024-01-01T00:00:00") }
        assertFailsWith<IllegalArgumentException> { next("0 0 31 4 *", "2024-01-01T00:00:00") }
    }
}
