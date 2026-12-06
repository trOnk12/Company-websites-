import java.time.LocalDate
import java.time.LocalDateTime

private class CronSpec(
    val minutes: BooleanArray,
    val hours: BooleanArray,
    val daysOfMonth: BooleanArray,
    val months: BooleanArray,
    val daysOfWeek: BooleanArray, // index 0..6, Sunday = 0
    val domStar: Boolean,
    val dowStar: Boolean,
) {
    fun dayMatches(date: LocalDate): Boolean {
        val dom = daysOfMonth[date.dayOfMonth]
        val dow = daysOfWeek[date.dayOfWeek.value % 7]
        // Vixie cron: if either field starts with '*', both must match; otherwise either may match.
        return if (domStar || dowStar) dom && dow else dom || dow
    }
}

private fun parseField(text: String, min: Int, max: Int, name: String): BooleanArray {
    val set = BooleanArray(max + 1)
    if (text.isEmpty()) throw IllegalArgumentException("Empty $name field")
    for (item in text.split(",")) {
        if (item.isEmpty()) throw IllegalArgumentException("Empty list item in $name field")
        val parts = item.split("/")
        if (parts.size > 2) throw IllegalArgumentException("Bad $name item '$item'")
        val step = if (parts.size == 2) parseNumber(parts[1], name) else 1
        if (step < 1) throw IllegalArgumentException("Step must be positive in $name field")
        val range = parts[0]
        val lo: Int
        val hi: Int
        if (range == "*") {
            lo = min; hi = max
        } else {
            val bounds = range.split("-")
            if (bounds.size > 2) throw IllegalArgumentException("Bad $name item '$item'")
            lo = parseNumber(bounds[0], name)
            hi = if (bounds.size == 2) parseNumber(bounds[1], name) else lo
            if (parts.size == 2 && bounds.size == 1) {
                throw IllegalArgumentException("Step needs * or a range in $name field")
            }
            if (lo < min || hi > max || lo > hi) throw IllegalArgumentException("Out of range $name item '$item'")
        }
        var v = lo
        while (v <= hi) { set[v] = true; v += step }
    }
    return set
}

private fun parseNumber(s: String, name: String): Int {
    if (s.isEmpty() || s.length > 4 || !s.all { it in '0'..'9' }) {
        throw IllegalArgumentException("Bad number '$s' in $name field")
    }
    return s.toInt()
}

private fun parseCron(expression: String): CronSpec {
    val f = expression.split(" ")
    if (f.size != 5) throw IllegalArgumentException("Expected 5 fields: '$expression'")
    val dowRaw = parseField(f[4], 0, 7, "day of week")
    val dow = BooleanArray(7) { dowRaw[it] }
    if (dowRaw[7]) dow[0] = true
    return CronSpec(
        minutes = parseField(f[0], 0, 59, "minute"),
        hours = parseField(f[1], 0, 23, "hour"),
        daysOfMonth = parseField(f[2], 1, 31, "day of month"),
        months = parseField(f[3], 1, 12, "month"),
        daysOfWeek = dow,
        domStar = f[2].startsWith("*"),
        dowStar = f[4].startsWith("*"),
    )
}

fun nextRun(expression: String, after: LocalDateTime): LocalDateTime {
    val spec = parseCron(expression)
    val start = after.withSecond(0).withNano(0).plusMinutes(1)
    var date = start.toLocalDate()
    // The longest gap between matching dates is Feb 29 across a skipped leap year (8 years).
    val lastDate = date.plusYears(9)
    var first = true
    while (!date.isAfter(lastDate)) {
        if (spec.months[date.monthValue] && spec.dayMatches(date)) {
            val fromHour = if (first) start.hour else 0
            for (h in fromHour..23) {
                if (!spec.hours[h]) continue
                val fromMinute = if (first && h == start.hour) start.minute else 0
                for (m in fromMinute..59) {
                    if (spec.minutes[m]) return date.atTime(h, m)
                }
            }
        }
        date = date.plusDays(1)
        first = false
    }
    throw IllegalArgumentException("Expression can never match: '$expression'")
}
