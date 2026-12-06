import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

private class CronSpec(
    val minutes: BooleanArray,
    val hours: BooleanArray,
    val daysOfMonth: BooleanArray,
    val months: BooleanArray,
    val daysOfWeek: BooleanArray, // index 0 = Sunday .. 6 = Saturday
    val domStar: Boolean,
    val dowStar: Boolean,
) {
    fun dayMatches(date: LocalDate): Boolean {
        if (!months[date.monthValue]) return false
        val dom = daysOfMonth[date.dayOfMonth]
        val dow = daysOfWeek[date.dayOfWeek.value % 7]
        // Vixie cron: if both day fields are restricted, either may match; otherwise both must.
        return if (!domStar && !dowStar) dom || dow else dom && dow
    }
}

private fun parseField(text: String, min: Int, max: Int, name: String): BooleanArray {
    require(text.isNotEmpty()) { "Empty $name field" }
    val result = BooleanArray(max + 1)
    for (part in text.split(",")) {
        require(part.isNotEmpty()) { "Empty list item in $name field" }
        val slash = part.indexOf('/')
        val rangeText = if (slash >= 0) part.substring(0, slash) else part
        var step = 1
        if (slash >= 0) {
            val stepText = part.substring(slash + 1)
            step = parseNumber(stepText, name)
            require(step >= 1) { "Step must be positive in $name field" }
        }
        val lo: Int
        val hi: Int
        if (rangeText == "*") {
            lo = min; hi = max
        } else if (rangeText.contains('-')) {
            val bounds = rangeText.split("-")
            require(bounds.size == 2) { "Bad range '$rangeText' in $name field" }
            lo = parseNumber(bounds[0], name)
            hi = parseNumber(bounds[1], name)
            require(lo in min..max && hi in min..max) { "Range '$rangeText' out of bounds in $name field" }
            require(lo <= hi) { "Range '$rangeText' is backwards in $name field" }
        } else {
            require(slash < 0) { "Step needs '*' or a range in $name field: '$part'" }
            lo = parseNumber(rangeText, name)
            hi = lo
            require(lo in min..max) { "Value $lo out of bounds in $name field" }
        }
        var v = lo
        while (v <= hi) {
            result[v] = true
            v += step
        }
    }
    return result
}

private fun parseNumber(text: String, name: String): Int {
    require(text.isNotEmpty() && text.length <= 4 && text.all { it in '0'..'9' }) {
        "Invalid number '$text' in $name field"
    }
    return text.toInt()
}

private fun parseCron(expression: String): CronSpec {
    val fields = expression.split(" ")
    require(fields.size == 5) { "Expected 5 fields separated by single spaces: '$expression'" }
    val dow = parseField(fields[4], 0, 7, "day of week")
    if (dow[7]) dow[0] = true // 7 is also Sunday
    return CronSpec(
        minutes = parseField(fields[0], 0, 59, "minute"),
        hours = parseField(fields[1], 0, 23, "hour"),
        daysOfMonth = parseField(fields[2], 1, 31, "day of month"),
        months = parseField(fields[3], 1, 12, "month"),
        daysOfWeek = dow,
        domStar = fields[2].startsWith("*"),
        dowStar = fields[4].startsWith("*"),
    )
}

/**
 * Returns the first minute strictly after [after] that matches the crontab [expression]
 * (Vixie cron semantics). Throws [IllegalArgumentException] for an invalid expression or one
 * that can never match.
 */
fun nextRun(expression: String, after: LocalDateTime): LocalDateTime {
    val spec = parseCron(expression)
    val start = after.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
    var date = start.toLocalDate()
    // The Gregorian calendar repeats every 400 years, so anything that matches at all matches within that span.
    val lastDate = date.plusYears(400)
    var first = true
    while (!date.isAfter(lastDate)) {
        if (spec.dayMatches(date)) {
            val fromMinuteOfDay = if (first) start.hour * 60 + start.minute else 0
            for (m in fromMinuteOfDay until 24 * 60) {
                if (spec.hours[m / 60] && spec.minutes[m % 60]) {
                    return date.atTime(m / 60, m % 60)
                }
            }
        }
        first = false
        date = date.plusDays(1)
    }
    throw IllegalArgumentException("Expression can never match: '$expression'")
}
