import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs [block] up to [times] attempts (including the first), waiting between failed attempts.
 * See the task rules: exponential backoff capped at [maxDelayMs], cancellation is never retried,
 * and earlier failures are attached as suppressed exceptions to the last one.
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
    require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be >= initialDelayMs" }
    require(factor >= 1.0) { "factor must be >= 1.0, was $factor" }

    // Kept as a Double and capped at maxDelayMs after every step, so it can never overflow.
    var currentDelay = initialDelayMs.toDouble()
    val previous = ArrayList<Throwable>()
    var attempt = 1
    while (true) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!shouldRetry(e)) throw e
            if (attempt >= times) {
                for (p in previous) if (p !== e) e.addSuppressed(p)
                throw e
            }
            previous.add(e)
        }
        delay(minOf(currentDelay, maxDelayMs.toDouble()).toLong())
        currentDelay = minOf(currentDelay * factor, maxDelayMs.toDouble())
        attempt++
    }
}
