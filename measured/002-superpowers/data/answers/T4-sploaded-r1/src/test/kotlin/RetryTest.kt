import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {
    @Test fun returnsFirstSuccessWithoutDelay() = runTest {
        val r = retry(3, 100, 1000) { attempt -> "ok$attempt" }
        assertEquals("ok1", r)
        assertEquals(0, currentTime)
    }

    @Test fun retriesUntilSuccessWithBackoff() = runTest {
        val attempts = mutableListOf<Int>()
        val r = retry(5, 100, 10_000) { a ->
            attempts += a
            if (a < 4) throw RuntimeException("f$a")
            "done"
        }
        assertEquals("done", r)
        assertEquals(listOf(1, 2, 3, 4), attempts)
        assertEquals(100L + 200 + 400, currentTime)
    }

    @Test fun delayIsCappedAndDoesNotOverflow() = runTest {
        val times = mutableListOf<Long>()
        val e = assertFailsWith<RuntimeException> {
            retry(100, 1000, 60_000, factor = 10.0) {
                times += currentTime
                throw RuntimeException("x")
            }
        }
        assertEquals(99, e.suppressed.size)
        val waits = times.zipWithNext { a, b -> b - a }
        assertEquals(99, waits.size)
        assertEquals(1000L, waits[0])
        assertEquals(10_000L, waits[1])
        assertTrue(waits.drop(2).all { it == 60_000L })
    }

    @Test fun lastExceptionThrownWithEarlierSuppressedInOrder() = runTest {
        val e = assertFailsWith<IllegalStateException> {
            retry(3, 10, 100) { a -> throw IllegalStateException("e$a") }
        }
        assertEquals("e3", e.message)
        assertEquals(listOf("e1", "e2"), e.suppressed.map { it.message })
        assertEquals(10L + 20, currentTime)
    }

    @Test fun shouldRetryFalseRethrowsImmediately() = runTest {
        var calls = 0
        val e = assertFailsWith<IllegalStateException> {
            retry(5, 100, 1000, shouldRetry = { it !is IllegalStateException }) {
                calls++
                throw IllegalStateException("no")
            }
        }
        assertEquals("no", e.message)
        assertEquals(1, calls)
        assertEquals(0, currentTime)
        assertEquals(0, e.suppressed.size)
    }

    @Test fun shouldRetryFalseOnLaterAttemptRethrowsThatOne() = runTest {
        var calls = 0
        val e = assertFailsWith<IllegalStateException> {
            retry(5, 100, 1000, shouldRetry = { it is RuntimeException && it !is IllegalStateException }) { a ->
                calls++
                if (a == 1) throw RuntimeException("first") else throw IllegalStateException("second")
            }
        }
        assertEquals("second", e.message)
        assertEquals(2, calls)
        assertEquals(100L, currentTime)
    }

    @Test fun cancellationExceptionNotRetried() = runTest {
        var calls = 0
        assertFailsWith<CancellationException> {
            retry(5, 100, 1000) {
                calls++
                throw CancellationException("c")
            }
        }
        assertEquals(1, calls)
        assertEquals(0, currentTime)
    }

    @Test fun cancellationExceptionNotRetriedEvenIfShouldRetryTrue() = runTest {
        var calls = 0
        assertFailsWith<CancellationException> {
            retry(5, 100, 1000, shouldRetry = { true }) {
                calls++
                throw CancellationException("c")
            }
        }
        assertEquals(1, calls)
    }

    @Test fun cancellingCallerStopsRetryDuringWait() = runTest {
        var calls = 0
        val job = launch {
            retry(5, 1000, 10_000) {
                calls++
                throw RuntimeException("x")
            }
        }
        advanceTimeBy(500)
        runCurrent()
        assertEquals(1, calls)
        job.cancel()
        job.join()
        assertTrue(job.isCancelled)
        advanceUntilIdle()
        assertEquals(1, calls)
    }

    @Test fun singleAttemptNoWait() = runTest {
        val e = assertFailsWith<RuntimeException> { retry(1, 100, 1000) { throw RuntimeException("x") } }
        assertEquals(0, e.suppressed.size)
        assertEquals(0, currentTime)
    }

    @Test fun zeroInitialDelayAllowed() = runTest {
        assertEquals("ok", retry(3, 0, 0) { a -> if (a < 3) throw RuntimeException() else "ok" })
        assertEquals(0, currentTime)
    }

    @Test fun invalidArgumentsRejected() = runTest {
        assertFailsWith<IllegalArgumentException> { retry(0, 0, 0) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, -1, 10) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 10, 9) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 10, 10, factor = 0.99) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 10, 10, factor = Double.NaN) { 1 } }
    }

    @Test fun sameExceptionInstanceThrownEveryTimeIsNotSelfSuppressed() = runTest {
        val boom = RuntimeException("same")
        val e = assertFailsWith<RuntimeException> { retry(3, 10, 100) { throw boom } }
        assertSame(boom, e)
    }

    @Test fun fractionalFactorDoesNotCompoundRounding() = runTest {
        val times = mutableListOf<Long>()
        assertFailsWith<RuntimeException> {
            retry(4, 3, 1000, factor = 1.5) { times += currentTime; throw RuntimeException() }
        }
        assertEquals(listOf(0L, 3L, 7L, 13L), times) // waits 3, 4.5->4, 6.75->6
    }
}
