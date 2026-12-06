import java.math.BigInteger

/**
 * Splits [totalCents] between parties by [weights] using the largest remainder method.
 * Ties on the remainder go to the lower index. Negative totals mirror positive ones.
 */
fun allocate(totalCents: Long, weights: List<Int>): List<Long> {
    require(weights.isNotEmpty()) { "weights must not be empty" }
    require(weights.none { it < 0 }) { "weights must not be negative" }

    val sum = weights.fold(BigInteger.ZERO) { acc, w -> acc + BigInteger.valueOf(w.toLong()) }
    require(sum.signum() > 0) { "at least one weight must be positive" }

    val negative = totalCents < 0
    val total = BigInteger.valueOf(totalCents).abs()

    val floors = ArrayList<BigInteger>(weights.size)
    val remainders = ArrayList<BigInteger>(weights.size)
    var floorSum = BigInteger.ZERO
    for (w in weights) {
        val (q, r) = (total * BigInteger.valueOf(w.toLong())).divideAndRemainder(sum)
        floors.add(q)
        remainders.add(r)
        floorSum += q
    }

    val leftover = (total - floorSum).toInt() // always < weights.size
    val order = weights.indices.sortedWith(
        compareByDescending<Int> { remainders[it] }.thenBy { it }
    )
    val extra = BooleanArray(weights.size)
    for (i in 0 until leftover) extra[order[i]] = true

    return weights.indices.map { i ->
        val share = floors[i].toLong() + if (extra[i]) 1L else 0L
        if (negative) -share else share
    }
}
