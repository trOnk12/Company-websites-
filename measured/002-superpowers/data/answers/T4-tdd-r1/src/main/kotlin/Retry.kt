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
    require(times >= 1) { "times must be >= 1" }
    require(initialDelayMs >= 0) { "initialDelayMs must be >= 0" }
    require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be >= initialDelayMs" }
    require(factor >= 1.0) { "factor must be >= 1.0" } // also rejects NaN

    val earlier = mutableListOf<Throwable>()
    // Kept as a Double and capped at maxDelayMs after every step, so it can never overflow.
    var wait = initialDelayMs.toDouble()
    var attempt = 1
    while (true) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!shouldRetry(e)) throw e
            if (attempt >= times) {
                earlier.forEach { e.addSuppressed(it) }
                throw e
            }
            earlier += e
        }
        delay(minOf(wait, maxDelayMs.toDouble()).toLong().coerceAtMost(maxDelayMs))
        wait = minOf(wait * factor, maxDelayMs.toDouble())
        attempt++
    }
}
