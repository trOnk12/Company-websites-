import java.time.LocalDate
import java.time.LocalDateTime

private class CronField(val values: BooleanArray, val startsWithStar: Boolean)

private fun parseNumber(s: String, name: String): Int {
    require(s.isNotEmpty() && s.all { it in '0'..'9' } && s.length <= 4) { "Invalid number '$s' in $name field" }
    return s.toInt()
}

private fun parseField(text: String, min: Int, max: Int, name: String): CronField {
    val values = BooleanArray(max + 1)
    for (part in text.split(',')) {
        val slash = part.split('/')
        require(slash.size <= 2) { "Invalid $name field '$text'" }
        val rangeText = slash[0]
        val hasStep = slash.size == 2
        val step = if (hasStep) parseNumber(slash[1], name) else 1
        require(step >= 1) { "Step must be at least 1 in $name field" }
        val lo: Int
        val hi: Int
        if (rangeText == "*") {
            lo = min; hi = max
        } else {
            val bounds = rangeText.split('-')
            require(bounds.size <= 2) { "Invalid $name field '$text'" }
            lo = parseNumber(bounds[0], name)
            hi = if (bounds.size == 2) parseNumber(bounds[1], name) else lo
            require(bounds.size == 2 || !hasStep) { "Step needs * or a range in $name field" }
        }
        require(lo in min..max && hi in min..max && lo <= hi) { "Value out of range in $name field '$text'" }
        var v = lo
        while (v <= hi) { values[v] = true; v += step }
    }
    return CronField(values, text.startsWith("*"))
}

fun nextRun(expression: String, after: LocalDateTime): LocalDateTime {
    val parts = expression.split(' ')
    require(parts.size == 5) { "Expected 5 fields separated by single spaces: '$expression'" }
    val minute = parseField(parts[0], 0, 59, "minute")
    val hour = parseField(parts[1], 0, 23, "hour")
    val dom = parseField(parts[2], 1, 31, "day of month")
    val month = parseField(parts[3], 1, 12, "month")
    val dowRaw = parseField(parts[4], 0, 7, "day of week")
    // 7 is Sunday, same as 0
    val dow = BooleanArray(7) { dowRaw.values[it] }
    if (dowRaw.values[7]) dow[0] = true

    fun dayMatches(d: LocalDate): Boolean {
        if (!month.values[d.monthValue]) return false
        val domOk = dom.values[d.dayOfMonth]
        val dowOk = dow[d.dayOfWeek.value % 7]
        // Vixie cron: if either field starts with '*', both must match; otherwise either may match.
        return if (dom.startsWithStar || dowRaw.startsWithStar) domOk && dowOk else domOk || dowOk
    }

    val start = after.withSecond(0).withNano(0).plusMinutes(1)
    var day = start.toLocalDate()
    // The Gregorian calendar repeats weekday/date pairs every 28 years at most within 400-year cycle;
    // any satisfiable expression matches within 8 years (leap-day gaps across century years).
    val lastDay = day.plusYears(9)
    while (day.isBefore(lastDay)) {
        if (dayMatches(day)) {
            val first = day == start.toLocalDate()
            for (h in (if (first) start.hour else 0)..23) {
                if (!hour.values[h]) continue
                for (m in (if (first && h == start.hour) start.minute else 0)..59) {
                    if (minute.values[m]) return day.atTime(h, m)
                }
            }
        }
        day = day.plusDays(1)
    }
    throw IllegalArgumentException("Expression can never match: '$expression'")
}
