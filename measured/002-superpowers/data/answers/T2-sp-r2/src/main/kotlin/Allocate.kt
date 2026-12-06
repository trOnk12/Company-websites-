import java.math.BigInteger

/**
 * Splits [totalCents] between parties in proportion to [weights] using the largest remainder method.
 * Shares add up to exactly [totalCents]; ties on equal remainders go to the lower index.
 * A negative total is the mirror image of the positive one.
 */
fun allocate(totalCents: Long, weights: List<Int>): List<Long> {
    require(weights.isNotEmpty()) { "weights must not be empty" }
    require(weights.none { it < 0 }) { "weights must not be negative" }
    require(weights.any { it > 0 }) { "at least one weight must be positive" }

    if (totalCents < 0) return allocate(-totalCents, weights).map { -it }

    val total = BigInteger.valueOf(totalCents)
    val sum = weights.fold(BigInteger.ZERO) { acc, w -> acc + BigInteger.valueOf(w.toLong()) }

    val shares = LongArray(weights.size)
    val remainders = Array(weights.size) { BigInteger.ZERO }
    var assigned = 0L
    for (i in weights.indices) {
        val (q, r) = (total * BigInteger.valueOf(weights[i].toLong())).divideAndRemainder(sum)
        shares[i] = q.toLong()
        remainders[i] = r
        assigned += shares[i]
    }

    val leftover = (totalCents - assigned).toInt()
    weights.indices
        .sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
        .take(leftover)
        .forEach { shares[it]++ }

    return shares.toList()
}
