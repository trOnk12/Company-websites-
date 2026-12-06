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
    require(times >= 1) { "times must be >= 1" }
    require(initialDelayMs >= 0) { "initialDelayMs must be >= 0" }
    require(maxDelayMs >= initialDelayMs) { "maxDelayMs must be >= initialDelayMs" }
    require(factor >= 1.0) { "factor must be >= 1.0" }

    val earlier = mutableListOf<Throwable>()
    // Kept as a Double and capped at every step so it can never overflow.
    var wait = initialDelayMs.toDouble()
    var attempt = 1
    while (true) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!shouldRetry(e) || attempt >= times) {
                earlier.forEach { e.addSuppressed(it) }
                throw e
            }
            earlier += e
        }
        delay(wait.toLong().coerceAtMost(maxDelayMs))
        wait = (wait * factor).coerceAtMost(maxDelayMs.toDouble())
        if (wait.isNaN()) wait = maxDelayMs.toDouble()
        attempt++
    }
}
