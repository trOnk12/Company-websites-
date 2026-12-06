import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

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

    var wait = initialDelayMs.toDouble()
    val earlier = mutableListOf<Throwable>()
    for (attempt in 1..times) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!shouldRetry(e)) throw e
            if (attempt == times) {
                earlier.forEach { e.addSuppressed(it) }
                throw e
            }
            earlier += e
        }
        // Clamp each step so the value never overflows; factor >= 1 keeps this equal to min(initial * factor^(k-1), max).
        delay(wait.toLong().coerceAtMost(maxDelayMs))
        wait = if (wait == 0.0) 0.0 else minOf(wait * factor, maxDelayMs.toDouble())
    }
    throw IllegalStateException("unreachable")
}
