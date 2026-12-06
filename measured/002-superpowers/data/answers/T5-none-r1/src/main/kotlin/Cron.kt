import java.time.LocalDate
import java.time.LocalDateTime

private class CronField(val bits: BooleanArray, val startsWithStar: Boolean)

private fun parseNumber(s: String, min: Int, max: Int): Int {
    require(s.isNotEmpty() && s.all { it in '0'..'9' } && s.length <= 4) { "Invalid number '$s'" }
    val n = s.toInt()
    require(n in min..max) { "Value $n out of range $min-$max" }
    return n
}

private fun parseField(text: String, min: Int, max: Int): CronField {
    val bits = BooleanArray(max + 1)
    require(text.isNotEmpty()) { "Empty field" }
    for (item in text.split(",")) {
        require(item.isNotEmpty()) { "Empty list item in '$text'" }
        val parts = item.split("/")
        require(parts.size <= 2) { "Invalid item '$item'" }
        val range = parts[0]
        val lo: Int
        val hi: Int
        if (range == "*") {
            lo = min; hi = max
        } else if (range.contains("-")) {
            val ends = range.split("-")
            require(ends.size == 2) { "Invalid range '$range'" }
            lo = parseNumber(ends[0], min, max)
            hi = parseNumber(ends[1], min, max)
            require(lo <= hi) { "Reversed range '$range'" }
        } else {
            require(parts.size == 1) { "Step is only allowed after * or a range: '$item'" }
            lo = parseNumber(range, min, max); hi = lo
        }
        var step = 1
        if (parts.size == 2) {
            step = parseNumber(parts[1], 1, max)
        }
        var v = lo
        while (v <= hi) { bits[v] = true; v += step }
    }
    return CronField(bits, text.startsWith("*"))
}

fun nextRun(expression: String, after: LocalDateTime): LocalDateTime {
    val fields = expression.split(" ")
    require(fields.size == 5) { "Expected 5 fields, got ${fields.size}" }
    val minute = parseField(fields[0], 0, 59)
    val hour = parseField(fields[1], 0, 23)
    val dom = parseField(fields[2], 1, 31)
    val month = parseField(fields[3], 1, 12)
    val dow = parseField(fields[4], 0, 7)
    if (dow.bits[7]) dow.bits[0] = true

    fun dayMatches(d: LocalDate): Boolean {
        if (!month.bits[d.monthValue]) return false
        val domOk = dom.bits[d.dayOfMonth]
        val dowOk = dow.bits[d.dayOfWeek.value % 7]
        // Vixie cron: if both day fields are restricted, either may match; otherwise both must.
        return if (!dom.startsWithStar && !dow.startsWithStar) domOk || dowOk else domOk && dowOk
    }

    val start = after.withSecond(0).withNano(0).plusMinutes(1)
    var day = start.toLocalDate()
    val limit = day.plusYears(401)
    var first = true
    while (day.isBefore(limit)) {
        if (dayMatches(day)) {
            val fromHour = if (first) start.hour else 0
            for (h in fromHour..23) {
                if (!hour.bits[h]) continue
                val fromMin = if (first && h == start.hour) start.minute else 0
                for (m in fromMin..59) {
                    if (minute.bits[m]) return day.atTime(h, m)
                }
            }
        }
        first = false
        day = day.plusDays(1)
    }
    throw IllegalArgumentException("Expression can never match: $expression")
}
