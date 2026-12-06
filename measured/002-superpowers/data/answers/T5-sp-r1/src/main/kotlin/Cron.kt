import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

private class CronField(val bits: BooleanArray, val startsWithStar: Boolean)

private fun parseNumber(s: String, name: String): Int {
    require(s.isNotEmpty() && s.length <= 4 && s.all { it in '0'..'9' }) { "Invalid $name value: '$s'" }
    return s.toInt()
}

private fun parseField(text: String, min: Int, max: Int, name: String): CronField {
    require(text.isNotEmpty()) { "Empty $name field" }
    val bits = BooleanArray(max + 1)
    for (part in text.split(",")) {
        require(part.isNotEmpty()) { "Empty item in $name field" }
        val slash = part.indexOf('/')
        val rangeText = if (slash >= 0) part.substring(0, slash) else part
        var step = 1
        if (slash >= 0) {
            step = parseNumber(part.substring(slash + 1), name)
            require(step >= 1) { "Step must be positive in $name field" }
        }
        val lo: Int
        val hi: Int
        if (rangeText == "*") {
            lo = min; hi = max
        } else {
            val dash = rangeText.indexOf('-')
            if (dash >= 0) {
                lo = parseNumber(rangeText.substring(0, dash), name)
                hi = parseNumber(rangeText.substring(dash + 1), name)
            } else {
                require(slash < 0) { "Step needs '*' or a range in $name field" }
                lo = parseNumber(rangeText, name); hi = lo
            }
        }
        require(lo in min..max && hi in min..max) { "Value out of range in $name field" }
        require(lo <= hi) { "Descending range in $name field" }
        var v = lo
        while (v <= hi) { bits[v] = true; v += step }
    }
    return CronField(bits, text.startsWith("*"))
}

fun nextRun(expression: String, after: LocalDateTime): LocalDateTime {
    val parts = expression.split(" ")
    require(parts.size == 5) { "Expected 5 fields, got ${parts.size}" }
    val minute = parseField(parts[0], 0, 59, "minute")
    val hour = parseField(parts[1], 0, 23, "hour")
    val dom = parseField(parts[2], 1, 31, "day of month")
    val month = parseField(parts[3], 1, 12, "month")
    val dowRaw = parseField(parts[4], 0, 7, "day of week")
    // 0 and 7 both mean Sunday.
    val dowBits = BooleanArray(7) { dowRaw.bits[it] }
    if (dowRaw.bits[7]) dowBits[0] = true

    fun dayMatches(d: LocalDate): Boolean {
        if (!month.bits[d.monthValue]) return false
        val domOk = dom.bits[d.dayOfMonth]
        val dowOk = dowBits[d.dayOfWeek.value % 7]
        // Vixie cron: if either field starts with '*', both must match; otherwise either may match.
        return if (dom.startsWithStar || dowRaw.startsWithStar) domOk && dowOk else domOk || dowOk
    }

    val start = after.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
    var date = start.toLocalDate()
    val lastDate = date.plusYears(400)
    while (date <= lastDate) {
        if (dayMatches(date)) {
            val firstDay = date == start.toLocalDate()
            for (h in (if (firstDay) start.hour else 0)..23) {
                if (!hour.bits[h]) continue
                val minFrom = if (firstDay && h == start.hour) start.minute else 0
                for (m in minFrom..59) {
                    if (minute.bits[m]) return date.atTime(h, m)
                }
            }
        }
        date = date.plusDays(1)
    }
    throw IllegalArgumentException("Expression can never match: '$expression'")
}
