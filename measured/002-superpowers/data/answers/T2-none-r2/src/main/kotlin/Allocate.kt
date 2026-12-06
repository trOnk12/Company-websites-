import java.math.BigInteger

/**
 * Splits [totalCents] between parties by [weights] using the largest remainder method.
 * Ties between equal remainders go to the lower index. Negative totals mirror positive ones.
 */
fun allocate(totalCents: Long, weights: List<Int>): List<Long> {
    require(weights.isNotEmpty()) { "weights must not be empty" }
    require(weights.none { it < 0 }) { "weights must not be negative" }
    val sum = weights.fold(BigInteger.ZERO) { acc, w -> acc + BigInteger.valueOf(w.toLong()) }
    require(sum.signum() > 0) { "at least one weight must be positive" }

    val negative = totalCents < 0
    val total = BigInteger.valueOf(totalCents).abs()

    val floors = LongArray(weights.size)
    val remainders = Array(weights.size) { BigInteger.ZERO }
    var assigned = BigInteger.ZERO
    for (i in weights.indices) {
        val qr = (total * BigInteger.valueOf(weights[i].toLong())).divideAndRemainder(sum)
        floors[i] = qr[0].toLong() // <= |totalCents|, fits in Long
        remainders[i] = qr[1]
        assigned += qr[0]
    }
    val leftover = (total - assigned).toInt() // always < weights.size

    val order = weights.indices.sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
    for (k in 0 until leftover) floors[order[k]] += 1L

    return floors.map { if (negative) -it else it }
}
