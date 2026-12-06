import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {
    @Test fun returnsFirstSuccessWithoutDelay() = runTest {
        val r = retry(3, 100, 1000) { it }
        assertEquals(1, r); assertEquals(0, currentTime)
    }

    @Test fun passesAttemptNumbersAndWaitsWithBackoff() = runTest {
        val attempts = mutableListOf<Int>()
        val times = mutableListOf<Long>()
        val r = retry(4, 100, 10_000) { a ->
            attempts += a; times += currentTime
            if (a < 4) throw IllegalStateException("f$a")
            "ok"
        }
        assertEquals("ok", r)
        assertEquals(listOf(1, 2, 3, 4), attempts)
        assertEquals(listOf(0L, 100L, 300L, 700L), times)
    }

    @Test fun delayIsCappedAndDoesNotOverflow() = runTest {
        val times = mutableListOf<Long>()
        assertFailsWith<RuntimeException> {
            retry<Unit>(100, 1000, 60_000, 10.0) { times += currentTime; throw RuntimeException() }
        }
        assertEquals(100, times.size)
        val waits = times.zipWithNext { a, b -> b - a }
        assertEquals(listOf(1000L, 10_000L), waits.take(2))
        assertTrue(waits.drop(2).all { it == 60_000L })
    }

    @Test fun lastExceptionThrownWithEarlierSuppressedInOrder() = runTest {
        val e = assertFailsWith<IllegalStateException> {
            retry<Unit>(3, 1, 10) { a -> throw IllegalStateException("e$a") }
        }
        assertEquals("e3", e.message)
        assertEquals(listOf("e1", "e2"), e.suppressed.map { it.message })
    }

    @Test fun singleAttemptNoDelayNoSuppressed() = runTest {
        val e = assertFailsWith<IllegalStateException> {
            retry<Unit>(1, 100, 100) { throw IllegalStateException("x") }
        }
        assertEquals(0, e.suppressed.size); assertEquals(0, currentTime)
    }

    @Test fun shouldRetryFalseRethrowsImmediately() = runTest {
        var n = 0
        val e = assertFailsWith<IllegalArgumentException> {
            retry<Unit>(5, 100, 1000, shouldRetry = { it !is IllegalArgumentException }) {
                n++; throw IllegalArgumentException("stop")
            }
        }
        assertEquals("stop", e.message); assertEquals(1, n); assertEquals(0, currentTime)
        assertEquals(0, e.suppressed.size)
    }

    @Test fun shouldRetryFalseOnLaterAttemptKeepsEarlierSuppressed() = runTest {
        val e = assertFailsWith<IllegalArgumentException> {
            retry<Unit>(5, 10, 100, shouldRetry = { it !is IllegalArgumentException }) { a ->
                if (a < 2) throw IllegalStateException("first") else throw IllegalArgumentException("second")
            }
        }
        assertEquals(listOf("first"), e.suppressed.map { it.message })
    }

    @Test fun cancellationExceptionNotRetried() = runTest {
        var n = 0
        assertFailsWith<CancellationException> {
            retry<Unit>(5, 100, 1000) { n++; throw CancellationException("c") }
        }
        assertEquals(1, n)
    }

    @Test fun cancellationIgnoresShouldRetryTrue() = runTest {
        var n = 0
        assertFailsWith<CancellationException> {
            retry<Unit>(5, 100, 1000, shouldRetry = { true }) { n++; throw CancellationException() }
        }
        assertEquals(1, n)
    }

    @Test fun cancellingCallerStopsRetryWhileWaiting() = runTest {
        var n = 0
        val job = launch { retry<Unit>(10, 1000, 1000) { n++; throw RuntimeException() } }
        runCurrent()
        assertEquals(1, n)
        advanceTimeBy(500)
        job.cancel()
        advanceUntilIdle()
        assertEquals(1, n)
        assertTrue(job.isCancelled)
    }

    @Test fun validatesArguments() = runTest {
        assertFailsWith<IllegalArgumentException> { retry(0, 1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, -1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 10, 5) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, factor = 0.9) { 1 } }
        assertEquals(1, retry(1, 0, 0, factor = 1.0) { 1 })
    }

    @Test fun zeroInitialDelayWithHugeFactorStaysZero() = runTest {
        var n = 0
        retry(5, 0, 0, 1e300) { a -> n++; if (a < 5) error("x") }
        assertEquals(5, n); assertEquals(0, currentTime)
    }
}
