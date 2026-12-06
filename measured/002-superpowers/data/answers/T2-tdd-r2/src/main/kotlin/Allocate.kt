import java.math.BigInteger

/**
 * Splits [totalCents] between parties by [weights] using the largest remainder method.
 * Ties between equal remainders go to the lower index. A negative total mirrors the positive one.
 */
fun allocate(totalCents: Long, weights: List<Int>): List<Long> {
    require(weights.isNotEmpty()) { "weights must not be empty" }
    require(weights.none { it < 0 }) { "weights must not be negative" }
    val sum = weights.fold(BigInteger.ZERO) { acc, w -> acc + BigInteger.valueOf(w.toLong()) }
    require(sum.signum() > 0) { "at least one weight must be positive" }

    val total = BigInteger.valueOf(totalCents).abs()
    val floors = LongArray(weights.size)
    val remainders = Array<BigInteger>(weights.size) { BigInteger.ZERO }
    var given = BigInteger.ZERO
    weights.forEachIndexed { i, w ->
        val (q, r) = (total * BigInteger.valueOf(w.toLong())).divideAndRemainder(sum)
        floors[i] = q.longValueExact()
        remainders[i] = r
        given += q
    }
    val leftover = (total - given).toInt() // always < number of parties
    val order = weights.indices.sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
    for (k in 0 until leftover) floors[order[k]]++

    val sign = if (totalCents < 0) -1L else 1L
    return floors.map { it * sign }
}
