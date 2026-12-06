import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

suspend fun <T> retry(
    times: Int,
    initialDelayMs: Long,
    maxDelayMs: Long,
    factor: Double = 2.0,
    shouldRetry: (Throwable) -> Boolean = { true },
    block: suspend (attempt: Int) -> T,
): T {
    require(times >= 1) { "times must be >= 1, was $times" }
    require(initialDelayMs >= 0) { "initialDelayMs must be >= 0, was $initialDelayMs" }
    require(maxDelayMs >= initialDelayMs) { "maxDelayMs ($maxDelayMs) must be >= initialDelayMs ($initialDelayMs)" }
    require(factor >= 1.0) { "factor must be >= 1.0, was $factor" } // also rejects NaN

    // The wait is kept as a Double that never exceeds maxDelayMs, so it cannot overflow.
    val cap = maxDelayMs.toDouble()
    var wait = minOf(initialDelayMs.toDouble(), cap)
    var failures: MutableList<Throwable>? = null

    for (attempt in 1..times) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!shouldRetry(e)) throw e
            if (attempt == times) {
                failures?.forEach { e.addSuppressed(it) }
                throw e
            }
            (failures ?: mutableListOf<Throwable>().also { failures = it }).add(e)
        }
        delay(if (wait >= cap) maxDelayMs else wait.toLong())
        val next = wait * factor
        wait = if (next.isNaN()) wait else minOf(next, cap) // NaN: 0 * infinity
    }
    throw IllegalStateException("unreachable")
}
