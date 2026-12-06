import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {
    @Test
    fun returnsFirstSuccessWithoutWaiting() = runTest {
        val attempts = mutableListOf<Int>()
        val r = retry(3, 100, 1000) { attempts += it; "ok" }
        assertEquals("ok", r)
        assertEquals(listOf(1), attempts)
        assertEquals(0L, currentTime)
    }

    @Test
    fun retriesUntilSuccessWithBackoff() = runTest {
        val attempts = mutableListOf<Int>()
        val r = retry(5, 100, 10_000) { a ->
            attempts += a
            if (a < 4) throw IllegalStateException("f$a")
            "done"
        }
        assertEquals("done", r)
        assertEquals(listOf(1, 2, 3, 4), attempts)
        assertEquals(100L + 200L + 400L, currentTime)
    }

    @Test
    fun waitsAreCappedAndDoNotOverflow() = runTest {
        val times = mutableListOf<Long>()
        assertFailsWith<IllegalStateException> {
            retry<Unit>(100, 1000, 60_000, 10.0) { times += currentTime; throw IllegalStateException() }
        }
        assertEquals(100, times.size)
        val gaps = times.zipWithNext { a, b -> b - a }
        assertEquals(1000L, gaps[0])
        assertEquals(10_000L, gaps[1])
        assertTrue(gaps.drop(2).all { it == 60_000L })
    }

    @Test
    fun hugeFactorAndMaxDoNotOverflow() = runTest {
        val times = mutableListOf<Long>()
        assertFailsWith<IllegalStateException> {
            retry<Unit>(4, 1, 5000, 1e300) { times += currentTime; throw IllegalStateException() }
        }
        assertEquals(4, times.size)
        assertEquals(listOf(1L, 5000L, 5000L), times.zipWithNext { a, b -> b - a })
    }

    @Test
    fun zeroInitialDelayWithHugeFactorStaysZero() = runTest {
        assertFailsWith<IllegalStateException> {
            retry<Unit>(5, 0, 0, Double.POSITIVE_INFINITY) { throw IllegalStateException() }
        }
        assertEquals(0L, currentTime)
    }

    @Test
    fun lastExceptionThrownWithEarlierSuppressedInOrder() = runTest {
        val ex = assertFailsWith<IllegalStateException> {
            retry<Unit>(3, 10, 100) { a -> throw IllegalStateException("e$a") }
        }
        assertEquals("e3", ex.message)
        assertEquals(listOf("e1", "e2"), ex.suppressed.map { it.message })
    }

    @Test
    fun singleAttemptThrowsWithoutSuppressedOrWait() = runTest {
        val ex = assertFailsWith<IllegalStateException> {
            retry<Unit>(1, 10, 100) { throw IllegalStateException("x") }
        }
        assertEquals(0, ex.suppressed.size)
        assertEquals(0L, currentTime)
    }

    @Test
    fun shouldRetryFalseRethrowsImmediately() = runTest {
        var calls = 0
        val ex = assertFailsWith<IllegalArgumentException> {
            retry<Unit>(5, 100, 1000, shouldRetry = { it !is IllegalArgumentException }) {
                calls++
                if (calls == 1) throw IllegalStateException("a")
                throw IllegalArgumentException("b")
            }
        }
        assertEquals("b", ex.message)
        assertEquals(2, calls)
        assertEquals(100L, currentTime)
    }

    @Test
    fun shouldRetryFalseOnFirstFailureDoesNotWait() = runTest {
        assertFailsWith<IllegalStateException> {
            retry<Unit>(5, 100, 1000, shouldRetry = { false }) { throw IllegalStateException() }
        }
        assertEquals(0L, currentTime)
    }

    @Test
    fun cancellationExceptionFromBlockIsNotRetried() = runTest {
        var calls = 0
        assertFailsWith<CancellationException> {
            retry<Unit>(5, 100, 1000) { calls++; throw CancellationException("c") }
        }
        assertEquals(1, calls)
        assertEquals(0L, currentTime)
    }

    @Test
    fun cancellationExceptionNotPassedToShouldRetry() = runTest {
        var asked = false
        assertFailsWith<CancellationException> {
            retry<Unit>(5, 100, 1000, shouldRetry = { asked = true; true }) { throw CancellationException("c") }
        }
        assertFalse(asked)
    }

    @Test
    fun cancellingCallerStopsRetryWhileWaiting() = runTest {
        var calls = 0
        val job = launch {
            retry<Unit>(5, 1000, 10_000) { calls++; throw IllegalStateException() }
        }
        advanceTimeBy(500)
        runCurrent()
        assertEquals(1, calls)
        job.cancel()
        job.join()
        advanceTimeBy(100_000)
        assertEquals(1, calls)
        assertTrue(job.isCancelled)
    }

    @Test
    fun invalidArgumentsThrow() = runTest {
        assertFailsWith<IllegalArgumentException> { retry(0, 1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, -1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 10, 9) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, 0.99) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, Double.NaN) { 1 } }
    }

    @Test
    fun boundaryArgumentsAreAccepted() = runTest {
        assertEquals(1, retry(1, 0, 0, 1.0) { 1 })
    }
}
