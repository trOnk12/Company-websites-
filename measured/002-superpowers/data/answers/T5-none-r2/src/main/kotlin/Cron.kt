import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private class CronField(val values: Set<Int>, val startsWithStar: Boolean)

private fun parseNumber(text: String, min: Int, max: Int, expression: String): Int {
    require(text.isNotEmpty() && text.all { it in '0'..'9' } && text.length <= 4) {
        "Invalid number '$text' in cron expression '$expression'"
    }
    val n = text.toInt()
    require(n in min..max) { "Value $n out of range $min-$max in cron expression '$expression'" }
    return n
}

private fun parseField(text: String, min: Int, max: Int, expression: String): CronField {
    require(text.isNotEmpty()) { "Empty field in cron expression '$expression'" }
    val result = sortedSetOf<Int>()
    for (item in text.split(',')) {
        val slash = item.split('/')
        require(slash.size <= 2) { "Invalid item '$item' in cron expression '$expression'" }
        val rangePart = slash[0]
        val isStar = rangePart == "*"
        val lo: Int
        val hi: Int
        if (isStar) {
            lo = min; hi = max
        } else if (rangePart.contains('-')) {
            val ends = rangePart.split('-')
            require(ends.size == 2) { "Invalid range '$rangePart' in cron expression '$expression'" }
            lo = parseNumber(ends[0], min, max, expression)
            hi = parseNumber(ends[1], min, max, expression)
            require(lo <= hi) { "Reversed range '$rangePart' in cron expression '$expression'" }
        } else {
            // A step is only allowed after '*' or a range.
            require(slash.size == 1) { "Step not allowed after a single number in '$expression'" }
            lo = parseNumber(rangePart, min, max, expression)
            hi = lo
        }
        var step = 1
        if (slash.size == 2) {
            step = parseNumber(slash[1], 1, Int.MAX_VALUE, expression)
        }
        var v = lo
        while (v <= hi) {
            result.add(v)
            v += step
        }
    }
    return CronField(result, text.startsWith("*"))
}

/**
 * Returns the first minute strictly after [after] that matches the crontab [expression]
 * (minute hour day-of-month month day-of-week), following Vixie cron semantics.
 * Throws IllegalArgumentException for invalid expressions and ones that can never match.
 */
fun nextRun(expression: String, after: LocalDateTime): LocalDateTime {
    val parts = expression.split(' ')
    require(parts.size == 5) { "Cron expression must have 5 fields: '$expression'" }
    val minutes = parseField(parts[0], 0, 59, expression).values
    val hours = parseField(parts[1], 0, 23, expression).values
    val dom = parseField(parts[2], 1, 31, expression)
    val month = parseField(parts[3], 1, 12, expression).values
    val dowRaw = parseField(parts[4], 0, 7, expression)
    val dowValues = dowRaw.values.map { it % 7 }.toSet() // 7 means Sunday, same as 0

    fun dayMatches(d: LocalDate): Boolean {
        if (d.monthValue !in month) return false
        val domOk = d.dayOfMonth in dom.values
        val dowOk = (d.dayOfWeek.value % 7) in dowValues
        // Vixie cron: if either day field starts with '*', both must match; otherwise either may.
        return if (dom.startsWithStar || dowRaw.startsWithStar) domOk && dowOk else domOk || dowOk
    }

    val start = after.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
    var date = start.toLocalDate()
    // The Gregorian calendar repeats every 400 years, so if nothing matches in that span, nothing ever will.
    val limit = date.plusYears(401)
    while (date.isBefore(limit)) {
        if (!dayMatches(date)) {
            date = date.plusDays(1)
            continue
        }
        val from = if (date == start.toLocalDate()) start.toLocalTime() else LocalTime.MIN
        for (h in hours) {
            if (h < from.hour) continue
            for (m in minutes) {
                if (h == from.hour && m < from.minute) continue
                return LocalDateTime.of(date, LocalTime.of(h, m))
            }
        }
        date = date.plusDays(1)
    }
    throw IllegalArgumentException("Cron expression can never match: '$expression'")
}
