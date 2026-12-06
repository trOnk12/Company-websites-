import java.math.BigInteger

/**
 * Splits [totalCents] between parties by [weights] using the largest remainder method.
 * Shares add up to exactly [totalCents]; ties go to the lower index; negative totals mirror positive ones.
 */
fun allocate(totalCents: Long, weights: List<Int>): List<Long> {
    require(weights.isNotEmpty()) { "weights must not be empty" }
    require(weights.none { it < 0 }) { "weights must not be negative" }
    val sum = weights.fold(BigInteger.ZERO) { acc, w -> acc + BigInteger.valueOf(w.toLong()) }
    require(sum.signum() > 0) { "at least one weight must be positive" }

    val negative = totalCents < 0
    val total = BigInteger.valueOf(totalCents).abs()

    val shares = LongArray(weights.size)
    val remainders = arrayOfNulls<BigInteger>(weights.size)
    var assigned = BigInteger.ZERO
    weights.forEachIndexed { i, w ->
        val qr = (total * BigInteger.valueOf(w.toLong())).divideAndRemainder(sum)
        shares[i] = qr[0].toLong()
        remainders[i] = qr[1]
        assigned += qr[0]
    }

    val leftover = (total - assigned).toInt()
    weights.indices
        .sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
        .take(leftover)
        .forEach { shares[it]++ }

    return shares.map { if (negative) -it else it }
}
