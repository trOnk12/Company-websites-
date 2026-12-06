import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {
    @Test fun returnsFirstSuccess() = runTest {
        val attempts = mutableListOf<Int>()
        val r = retry(3, 10, 100) { attempts += it; "ok" }
        assertEquals("ok", r)
        assertEquals(listOf(1), attempts)
        assertEquals(0, currentTime)
    }

    @Test fun retriesThenSucceedsWithBackoff() = runTest {
        val times = mutableListOf<Long>()
        val r = retry(5, 100, 10_000) { a -> times += currentTime; if (a < 4) error("x$a") else a }
        assertEquals(4, r)
        assertEquals(listOf(0L, 100L, 300L, 700L), times)
    }

    @Test fun capsDelayAndNoOverflow() = runTest {
        val times = mutableListOf<Long>()
        assertFailsWith<IllegalStateException> {
            retry(100, 1000, 60_000, factor = 10.0) { times += currentTime; error("x") }
        }
        assertEquals(100, times.size)
        val waits = times.zipWithNext { a, b -> b - a }
        assertEquals(listOf(1000L, 10_000L), waits.take(2))
        assertTrue(waits.drop(2).all { it == 60_000L })
    }

    @Test fun lastExceptionWithSuppressedInOrder() = runTest {
        val e = assertFailsWith<IllegalStateException> { retry(3, 1, 1) { a -> throw IllegalStateException("e$a") } }
        assertEquals("e3", e.message)
        assertEquals(listOf("e1", "e2"), e.suppressed.map { it.message })
    }

    @Test fun shouldRetryFalseRethrowsImmediately() = runTest {
        var n = 0
        val e = assertFailsWith<IllegalArgumentException> {
            retry(5, 100, 100, shouldRetry = { it !is IllegalArgumentException }) { n++; throw IllegalArgumentException("no") }
        }
        assertEquals(1, n)
        assertEquals(0, currentTime)
        assertTrue(e.suppressed.isEmpty())
    }

    @Test fun cancellationExceptionNotRetried() = runTest {
        var n = 0
        assertFailsWith<CancellationException> { retry(5, 100, 100) { n++; throw CancellationException("c") } }
        assertEquals(1, n)
        assertEquals(0, currentTime)
    }

    @Test fun cancellationExceptionNotRetriedEvenIfShouldRetryTrue() = runTest {
        var n = 0
        assertFailsWith<CancellationException> {
            retry(5, 100, 100, shouldRetry = { true }) { n++; throw TimeoutCancellation() }
        }
        assertEquals(1, n)
    }

    @Test fun cancelDuringWaitStopsRetry() = runTest {
        var n = 0
        val job = launch { retry(5, 1000, 1000) { n++; error("x") } }
        runCurrent()
        assertEquals(1, n)
        job.cancel()
        advanceUntilIdle()
        assertEquals(1, n)
        assertTrue(job.isCancelled)
    }

    @Test fun invalidArguments() = runTest {
        assertFailsWith<IllegalArgumentException> { retry(0, 1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, -1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 10, 5) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, factor = 0.5) { 1 } }
    }

    @Test fun shouldRetryFalseOnLaterAttemptRethrowsThatExceptionPlain() = runTest {
        val e = assertFailsWith<IllegalStateException> {
            retry(3, 1, 1, shouldRetry = { it.message == "e1" }) { a -> throw IllegalStateException("e$a") }
        }
        assertEquals("e2", e.message)
        assertTrue(e.suppressed.isEmpty())
    }
}

private class TimeoutCancellation : CancellationException("t")
