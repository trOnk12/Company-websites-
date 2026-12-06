import java.math.BigInteger

/**
 * Splits [totalCents] between parties by [weights] using the largest remainder method.
 * Ties on the remainder go to the lower index. Negative totals mirror positive ones.
 */
fun allocate(totalCents: Long, weights: List<Int>): List<Long> {
    require(weights.isNotEmpty()) { "weights must not be empty" }
    require(weights.all { it >= 0 }) { "weights must not be negative" }
    val sum = weights.fold(BigInteger.ZERO) { acc, w -> acc + BigInteger.valueOf(w.toLong()) }
    require(sum.signum() > 0) { "at least one weight must be positive" }

    val negative = totalCents < 0
    val total = BigInteger.valueOf(totalCents).abs()

    val shares = LongArray(weights.size)
    val remainders = ArrayList<BigInteger>(weights.size)
    var given = BigInteger.ZERO
    for ((i, w) in weights.withIndex()) {
        val (q, r) = (total * BigInteger.valueOf(w.toLong())).divideAndRemainder(sum)
        shares[i] = q.toLong()
        remainders.add(r)
        given += q
    }
    val leftover = (total - given).toInt()

    val order = weights.indices.sortedWith(
        compareByDescending<Int> { remainders[it] }.thenBy { it }
    )
    for (k in 0 until leftover) shares[order[k]]++

    return shares.map { if (negative) -it else it }
}
