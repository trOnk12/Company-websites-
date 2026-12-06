import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {
    @Test fun returnsFirstSuccess() = runTest {
        val attempts = mutableListOf<Int>()
        val r = retry(3, 100, 1000) { attempts += it; "ok" }
        assertEquals("ok", r); assertEquals(listOf(1), attempts); assertEquals(0, currentTime)
    }

    @Test fun retriesWithBackoffAndSucceeds() = runTest {
        val r = retry(5, 100, 10_000) { if (it < 4) throw RuntimeException("f$it") else it }
        assertEquals(4, r)
        assertEquals(100L + 200 + 400, currentTime)
    }

    @Test fun capsDelay() = runTest {
        var n = 0
        assertFailsWith<RuntimeException> { retry(5, 100, 250) { n++; throw RuntimeException("x") } }
        assertEquals(5, n)
        assertEquals(100L + 200 + 250 + 250, currentTime)
    }

    @Test fun noOverflowWithHugeAttempts() = runTest {
        val delays = mutableListOf<Long>()
        var last = 0L
        assertFailsWith<IllegalStateException> {
            retry(100, 1000, 60000, factor = 10.0) {
                delays += currentTime - last; last = currentTime
                throw IllegalStateException()
            }
        }
        assertEquals(listOf(0L, 1000L, 10000L), delays.take(3))
        assertTrue(delays.drop(3).all { it == 60000L })
        assertEquals(100, delays.size)
    }

    @Test fun allFailuresSuppressedInOrder() = runTest {
        val e = assertFailsWith<RuntimeException> { retry(3, 1, 1) { throw RuntimeException("e$it") } }
        assertEquals("e3", e.message)
        assertEquals(listOf("e1", "e2"), e.suppressed.map { it.message })
    }

    @Test fun shouldRetryFalseRethrowsWithoutWaiting() = runTest {
        var n = 0
        assertFailsWith<IllegalStateException> {
            retry(5, 100, 1000, shouldRetry = { it !is IllegalStateException }) { n++; throw IllegalStateException() }
        }
        assertEquals(1, n); assertEquals(0, currentTime)
    }

    @Test fun cancellationExceptionNotRetriedEvenIfShouldRetryTrue() = runTest {
        var n = 0
        assertFailsWith<CancellationException> { retry(5, 100, 1000) { n++; throw CancellationException("c") } }
        assertEquals(1, n); assertEquals(0, currentTime)
    }

    @Test fun cancelDuringWaitStopsRetry() = runTest {
        var n = 0
        val job = launch { retry(5, 1000, 1000) { n++; throw RuntimeException() } }
        advanceTimeBy(500); runCurrent()
        job.cancelAndJoin()
        advanceUntilIdle()
        assertEquals(1, n); assertTrue(job.isCancelled)
    }

    @Test fun validatesArguments() = runTest {
        assertFailsWith<IllegalArgumentException> { retry(0, 1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, -1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 10, 5) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, factor = 0.5) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, factor = Double.NaN) { 1 } }
    }

    @Test fun singleAttemptNoSuppressed() = runTest {
        val e = assertFailsWith<RuntimeException> { retry(1, 1, 1) { throw RuntimeException("a") } }
        assertTrue(e.suppressed.isEmpty())
    }
}
