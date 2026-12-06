import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private class CronField(val values: BooleanArray, val startsWithStar: Boolean)

private val NUMBER = Regex("[0-9]{1,4}")

private fun parseField(text: String, min: Int, max: Int, name: String): CronField {
    fun fail(msg: String): Nothing = throw IllegalArgumentException("Invalid $name field '$text': $msg")
    fun number(s: String): Int {
        if (!NUMBER.matches(s)) fail("'$s' is not a number")
        val n = s.toInt()
        if (n < min || n > max) fail("$n is outside $min-$max")
        return n
    }
    val values = BooleanArray(max + 1)
    for (item in text.split(',')) {
        if (item.isEmpty()) fail("empty list item")
        val parts = item.split('/')
        if (parts.size > 2) fail("more than one '/' in '$item'")
        val range = parts[0]
        val lo: Int
        val hi: Int
        when {
            range == "*" -> { lo = min; hi = max }
            '-' in range -> {
                val ends = range.split('-')
                if (ends.size != 2) fail("bad range '$range'")
                lo = number(ends[0]); hi = number(ends[1])
                if (lo > hi) fail("range start is after its end in '$range'")
            }
            else -> {
                if (parts.size == 2) fail("a step needs '*' or a range in front of it")
                lo = number(range); hi = lo
            }
        }
        var step = 1
        if (parts.size == 2) {
            if (!NUMBER.matches(parts[1])) fail("bad step '${parts[1]}'")
            step = parts[1].toInt()
            if (step < 1) fail("step must be at least 1")
        }
        var v = lo
        while (v <= hi) { values[v] = true; v += step }
    }
    return CronField(values, text.startsWith("*"))
}

/**
 * Next time after [after] (strictly, to the minute) that the 5-field crontab [expression] fires.
 * Follows Vixie cron: day of month and day of week are ORed when both fields are restricted
 * (neither starts with '*'), otherwise ANDed.
 */
fun nextRun(expression: String, after: LocalDateTime): LocalDateTime {
    val fields = expression.split(' ')
    require(fields.size == 5 && fields.none { it.isEmpty() }) {
        "A cron expression needs 5 fields separated by single spaces: '$expression'"
    }
    val minutes = parseField(fields[0], 0, 59, "minute").values
    val hours = parseField(fields[1], 0, 23, "hour").values
    val dom = parseField(fields[2], 1, 31, "day of month")
    val months = parseField(fields[3], 1, 12, "month").values
    val dowField = parseField(fields[4], 0, 7, "day of week")
    val dow = dowField.values
    if (dow[7]) dow[0] = true // 7 means Sunday too

    fun dayMatches(d: LocalDate): Boolean {
        val domOk = dom.values[d.dayOfMonth]
        val dowOk = dow[d.dayOfWeek.value % 7] // Monday=1 .. Sunday=7 -> 0
        return if (dom.startsWithStar || dowField.startsWithStar) domOk && dowOk else domOk || dowOk
    }

    val start = after.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
    var date = start.toLocalDate()
    // 100 years covers every real schedule (Feb 29 on a given weekday repeats within 40 years).
    val last = date.plusYears(100)
    while (date <= last) {
        if (months[date.monthValue] && dayMatches(date)) {
            val from = if (date == start.toLocalDate()) start.toLocalTime() else LocalTime.MIN
            for (h in from.hour..23) {
                if (!hours[h]) continue
                for (m in (if (h == from.hour) from.minute else 0)..59) {
                    if (minutes[m]) return LocalDateTime.of(date, LocalTime.of(h, m))
                }
            }
        }
        date = date.plusDays(1)
    }
    throw IllegalArgumentException("Expression can never match: '$expression'")
}
