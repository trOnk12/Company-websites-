import java.math.BigInteger

/**
 * Splits [totalCents] between parties by [weights] using the largest remainder method.
 * Ties go to the lower index. Negative totals mirror positive ones.
 */
fun allocate(totalCents: Long, weights: List<Int>): List<Long> {
    require(weights.isNotEmpty()) { "weights must not be empty" }
    require(weights.none { it < 0 }) { "weights must not be negative" }
    val sum = weights.fold(BigInteger.ZERO) { acc, w -> acc + BigInteger.valueOf(w.toLong()) }
    require(sum.signum() > 0) { "at least one weight must be positive" }

    val total = BigInteger.valueOf(totalCents).abs()
    val shares = LongArray(weights.size)
    val remainders = ArrayList<BigInteger>(weights.size)
    var given = BigInteger.ZERO
    weights.forEachIndexed { i, w ->
        val (q, r) = (total * BigInteger.valueOf(w.toLong())).divideAndRemainder(sum)
        shares[i] = q.toLong() // q <= |total| <= 2^63, fits because |total| share never exceeds total
        remainders.add(r)
        given += q
    }
    val leftover = (total - given).toInt() // < weights.size
    weights.indices
        .sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
        .take(leftover)
        .forEach { shares[it]++ }

    val negative = totalCents < 0
    return shares.map { if (negative) -it else it }
}
