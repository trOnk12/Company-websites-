import java.math.BigInteger

/**
 * Splits [totalCents] between parties by [weights] using the largest remainder method.
 * Ties on the remainder go to the lower index. Negative totals mirror positive ones.
 */
fun allocate(totalCents: Long, weights: List<Int>): List<Long> {
    require(weights.isNotEmpty()) { "weights must not be empty" }
    require(weights.none { it < 0 }) { "weights must not be negative" }
    val sum = BigInteger.valueOf(weights.sumOf { it.toLong() })
    require(sum.signum() > 0) { "at least one weight must be positive" }

    val total = BigInteger.valueOf(totalCents).abs()
    val floors = LongArray(weights.size)
    val remainders = Array<BigInteger>(weights.size) { BigInteger.ZERO }
    var given = BigInteger.ZERO
    weights.forEachIndexed { i, w ->
        val (q, r) = total.multiply(BigInteger.valueOf(w.toLong())).divideAndRemainder(sum)
        floors[i] = q.toLong()
        remainders[i] = r
        given = given.add(q)
    }

    val leftover = total.subtract(given).toInt() // always < weights.size
    weights.indices
        .sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
        .take(leftover)
        .forEach { floors[it]++ }

    val sign = if (totalCents < 0) -1L else 1L
    return floors.map { it * sign }
}
