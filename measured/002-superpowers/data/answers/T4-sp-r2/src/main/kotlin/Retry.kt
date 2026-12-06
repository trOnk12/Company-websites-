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
    require(factor >= 1.0) { "factor must be >= 1.0, was $factor" }

    var currentDelay = initialDelayMs
    var last: Throwable? = null
    val earlier = mutableListOf<Throwable>()

    for (attempt in 1..times) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (!shouldRetry(e)) throw e
            last?.let { earlier += it }
            last = e
            if (attempt == times) break
            delay(currentDelay)
            // Compute in Double and clamp, so large factors/attempt counts cannot overflow.
            val next = currentDelay * factor
            currentDelay = if (next >= maxDelayMs.toDouble()) maxDelayMs else next.toLong()
        }
    }
    val failure = last!!
    earlier.forEach { failure.addSuppressed(it) }
    throw failure
}
