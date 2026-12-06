import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs [block] up to [times] attempts in total (the first one included).
 *
 * After failed attempt k, waits min(initialDelayMs * factor^(k-1), maxDelayMs) ms with [delay]
 * before the next attempt. A [CancellationException] is never retried. If [shouldRetry] returns
 * false the exception is rethrown at once. If all attempts fail, the last exception is thrown with
 * the earlier ones attached as suppressed exceptions, in order.
 */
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

    val previous = mutableListOf<Throwable>()
    // Kept as a Double and capped every step, so it can never overflow a Long.
    var currentDelay = initialDelayMs.toDouble()
    var attempt = 1
    while (true) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!shouldRetry(e)) throw e
            if (attempt >= times) {
                previous.forEach { if (it !== e) e.addSuppressed(it) }
                throw e
            }
            previous += e
        }
        delay(currentDelay.toLong())
        currentDelay = if (currentDelay == 0.0) 0.0 else minOf(currentDelay * factor, maxDelayMs.toDouble())
        attempt++
    }
}
