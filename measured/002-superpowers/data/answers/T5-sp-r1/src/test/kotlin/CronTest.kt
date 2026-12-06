import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CronTest {
    private fun t(s: String) = LocalDateTime.parse(s)

    @Test fun everyMinute() = assertEquals(t("2024-01-01T10:01:00"), nextRun("* * * * *", t("2024-01-01T10:00:30")))
    @Test fun strictlyAfter() = assertEquals(t("2024-01-01T11:00:00"), nextRun("0 * * * *", t("2024-01-01T10:00:00")))
    @Test fun steps() = assertEquals(t("2024-01-01T10:15:00"), nextRun("*/15 * * * *", t("2024-01-01T10:00:00")))
    @Test fun rangeStep() = assertEquals(t("2024-01-01T13:00:00"), nextRun("0 8-18/5 * * *", t("2024-01-01T08:30:00")))
    @Test fun list() = assertEquals(t("2024-01-01T10:30:00"), nextRun("5,30 10 * * *", t("2024-01-01T10:05:00")))
    @Test fun rollsYear() = assertEquals(t("2025-01-01T00:00:00"), nextRun("0 0 1 1 *", t("2024-06-01T00:00:00")))
    @Test fun sundayBoth() {
        assertEquals(t("2024-01-07T00:00:00"), nextRun("0 0 * * 0", t("2024-01-01T00:00:00")))
        assertEquals(t("2024-01-07T00:00:00"), nextRun("0 0 * * 7", t("2024-01-01T00:00:00")))
    }
    @Test fun domOrDow() {
        // 13th or Friday: 2024-09-13 is a Friday; 2024-09-06 is the earlier Friday
        assertEquals(t("2024-09-06T00:00:00"), nextRun("0 0 13 * 5", t("2024-09-01T00:00:00")))
        assertEquals(t("2024-09-13T00:00:00"), nextRun("0 0 13 * 5", t("2024-09-07T00:00:00")))
    }
    @Test fun starStepDowIsAnd() =
        // dow "*/2" starts with * so AND applies: 1st of month AND dow in {0,2,4,6}
        assertEquals(t("2024-06-01T00:00:00"), nextRun("0 0 1 * */2", t("2024-05-02T00:00:00")))
    @Test fun leapDay() = assertEquals(t("2028-02-29T00:00:00"), nextRun("0 0 29 2 *", t("2024-03-01T00:00:00")))
    @Test fun invalid() {
        for (e in listOf("", "* * * *", "* * * * * *", "60 * * * *", "* 24 * * *", "* * 0 * *", "* * * 13 *",
            "* * * * 8", "5-1 * * * *", "*/0 * * * *", "a * * * *", "1,,2 * * * *", "5/2 * * * *", "* *  * * *", "-1 * * * *"))
            assertFailsWith<IllegalArgumentException>(e) { nextRun(e, t("2024-01-01T00:00:00")) }
    }
    @Test fun neverMatches() {
        assertFailsWith<IllegalArgumentException> { nextRun("0 0 31 2 *", t("2024-01-01T00:00:00")) }
        assertFailsWith<IllegalArgumentException> { nextRun("0 0 31 4 *", t("2024-01-01T00:00:00")) }
    }
}
