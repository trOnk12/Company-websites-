import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

class RetryTest {
    @Test fun succeedsFirstTry() = runTest {
        assertEquals("ok", retry(3, 100, 1000) { "ok" })
        assertEquals(0, currentTime)
    }

    @Test fun backoffAndAttemptNumbers() = runTest {
        val seen = mutableListOf<Int>()
        val r = retry(4, 100, 1000) { a -> seen += a; if (a < 4) error("x$a") else "done" }
        assertEquals("done", r)
        assertEquals(listOf(1, 2, 3, 4), seen)
        assertEquals(100 + 200 + 400L, currentTime)
    }

    @Test fun noOverflow() = runTest {
        val times = mutableListOf<Long>()
        assertFailsWith<IllegalStateException> {
            retry(6, 1000, 60000, 10.0) { times += currentTime; error("x") }
        }
        assertEquals(listOf(0L, 1000, 11000, 71000, 131000, 191000), times)
        val e = assertFailsWith<IllegalStateException> {
            retry(100, 1000, 60000, 10.0) { error("x") }
        }
        assertEquals(99, e.suppressed.size)
    }

    @Test fun suppressedOrderAndLast() = runTest {
        val e = assertFailsWith<RuntimeException> {
            retry(3, 1, 1) { a -> throw RuntimeException("e$a") }
        }
        assertEquals("e3", e.message)
        assertEquals(listOf("e1", "e2"), e.suppressed.map { it.message })
    }

    @Test fun shouldRetryFalseRethrowsWithoutWaiting() = runTest {
        var calls = 0
        assertFailsWith<IllegalStateException> {
            retry(5, 100, 1000, shouldRetry = { false }) { calls++; error("x") }
        }
        assertEquals(1, calls)
        assertEquals(0, currentTime)
    }

    @Test fun cancellationFromBlockNotRetried() = runTest {
        var calls = 0
        assertFailsWith<CancellationException> {
            retry(5, 100, 1000) { calls++; throw CancellationException("c") }
        }
        assertEquals(1, calls)
    }

    @Test fun cancelWhileWaiting() = runTest {
        var calls = 0
        val job = launch { retry(5, 1000, 1000) { calls++; error("x") } }
        advanceTimeBy(500)
        job.cancel()
        job.join()
        assertTrue(job.isCancelled)
        advanceUntilIdle()
        assertEquals(1, calls)
    }

    @Test fun validation() = runTest {
        assertFailsWith<IllegalArgumentException> { retry(0, 1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, -1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 5, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, 0.5) { 1 } }
    }

    @Test fun zeroInitialDelay() = runTest {
        assertFailsWith<IllegalStateException> { retry(3, 0, 0, 1000.0) { error("x") } }
        assertEquals(0, currentTime)
    }
}
