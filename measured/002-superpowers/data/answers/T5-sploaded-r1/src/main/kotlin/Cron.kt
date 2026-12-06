import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

private class CronField(val values: BooleanArray, val startsWithStar: Boolean)

private fun parseField(text: String, min: Int, max: Int, name: String): CronField {
    require(text.isNotEmpty()) { "Empty $name field" }
    val values = BooleanArray(max + 1)
    for (item in text.split(',')) {
        require(item.isNotEmpty()) { "Empty list item in $name field" }
        val slash = item.indexOf('/')
        val rangePart = if (slash >= 0) item.substring(0, slash) else item
        var step = 1
        if (slash >= 0) {
            val stepText = item.substring(slash + 1)
            step = parseNumber(stepText, name)
            require(step >= 1) { "Step must be at least 1 in $name field" }
        }
        val lo: Int
        val hi: Int
        if (rangePart == "*") {
            lo = min; hi = max
        } else {
            val dash = rangePart.indexOf('-')
            if (dash >= 0) {
                lo = parseNumber(rangePart.substring(0, dash), name)
                hi = parseNumber(rangePart.substring(dash + 1), name)
                require(lo <= hi) { "Range start is greater than end in $name field" }
            } else {
                require(slash < 0) { "Step needs * or a range in $name field" }
                lo = parseNumber(rangePart, name)
                hi = lo
            }
            require(lo >= min && hi <= max) { "Value out of range in $name field" }
        }
        var v = lo
        while (v <= hi) {
            values[v] = true
            v += step
        }
    }
    return CronField(values, text.startsWith("*"))
}

private fun parseNumber(s: String, name: String): Int {
    require(s.isNotEmpty() && s.length <= 4 && s.all { it in '0'..'9' }) { "Invalid number '$s' in $name field" }
    return s.toInt()
}

fun nextRun(expression: String, after: LocalDateTime): LocalDateTime {
    val parts = expression.split(' ')
    require(parts.size == 5) { "Expected 5 fields separated by single spaces" }
    val minutes = parseField(parts[0], 0, 59, "minute")
    val hours = parseField(parts[1], 0, 23, "hour")
    val dom = parseField(parts[2], 1, 31, "day of month")
    val months = parseField(parts[3], 1, 12, "month")
    val dowRaw = parseField(parts[4], 0, 7, "day of week")
    val dow = dowRaw.values
    if (dow[7]) dow[0] = true

    val minuteList = (0..59).filter { minutes.values[it] }
    val hourList = (0..23).filter { hours.values[it] }

    // Vixie cron: if either day field starts with '*', both must match; otherwise either may match.
    val both = dom.startsWithStar || dowRaw.startsWithStar
    fun dayMatches(d: LocalDate): Boolean {
        val domOk = dom.values[d.dayOfMonth]
        val dowOk = dow[d.dayOfWeek.value % 7]
        return if (both) domOk && dowOk else domOk || dowOk
    }

    val start = after.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
    var date = start.toLocalDate()
    // The Gregorian calendar repeats every 400 years, so anything unmatched by then never matches.
    val last = date.plusYears(400)
    while (date <= last) {
        if (!months.values[date.monthValue]) {
            date = date.withDayOfMonth(1).plusMonths(1)
            continue
        }
        if (dayMatches(date)) {
            val first = date == start.toLocalDate()
            for (h in hourList) {
                if (first && h < start.hour) continue
                for (m in minuteList) {
                    if (first && h == start.hour && m < start.minute) continue
                    return date.atTime(h, m)
                }
            }
        }
        date = date.plusDays(1)
    }
    throw IllegalArgumentException("Expression can never match: $expression")
}
