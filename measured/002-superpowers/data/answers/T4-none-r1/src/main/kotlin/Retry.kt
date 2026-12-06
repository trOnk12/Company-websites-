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
    require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be >= initialDelayMs" }
    require(factor >= 1.0) { "factor must be >= 1.0, was $factor" }

    val earlier = mutableListOf<Throwable>()
    // Kept as a Double and capped every step, so it can never overflow a Long.
    var nextDelay = initialDelayMs.toDouble()
    for (attempt in 1..times) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!shouldRetry(e)) throw e
            if (attempt == times) {
                for (prev in earlier) if (prev !== e) e.addSuppressed(prev)
                throw e
            }
            earlier += e
        }
        delay(nextDelay.toLong().coerceAtMost(maxDelayMs))
        nextDelay = minOf(nextDelay * factor, maxDelayMs.toDouble())
    }
    error("unreachable")
}
