import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {
    @Test fun returnsFirstSuccessWithoutDelay() = runTest {
        val r = retry(3, 100, 1000) { it }
        assertEquals(1, r)
        assertEquals(0, currentTime)
    }

    @Test fun retriesUntilSuccessWithBackoff() = runTest {
        val attempts = mutableListOf<Int>()
        val r = retry(5, 100, 1000) { a ->
            attempts += a
            if (a < 4) throw RuntimeException("f$a")
            "ok"
        }
        assertEquals("ok", r)
        assertEquals(listOf(1, 2, 3, 4), attempts)
        assertEquals(100L + 200 + 400, currentTime)
    }

    @Test fun delayCappedAndNoOverflow() = runTest {
        val times = mutableListOf<Long>()
        val ex = assertFailsWith<RuntimeException> {
            retry(100, 1000, 60000, factor = 10.0) { a ->
                times += currentTime
                throw RuntimeException("f$a")
            }
        }
        assertEquals("f100", ex.message)
        val waits = times.zipWithNext { a, b -> b - a }
        assertEquals(99, waits.size)
        assertEquals(listOf(1000L, 10000L), waits.take(2))
        assertTrue(waits.drop(2).all { it == 60000L })
    }

    @Test fun lastExceptionThrownWithSuppressedInOrder() = runTest {
        val ex = assertFailsWith<IllegalStateException> {
            retry(3, 10, 100) { a -> throw IllegalStateException("e$a") }
        }
        assertEquals("e3", ex.message)
        assertEquals(listOf("e1", "e2"), ex.suppressed.map { it.message })
    }

    @Test fun shouldRetryFalseRethrowsImmediately() = runTest {
        var calls = 0
        val ex = assertFailsWith<IllegalStateException> {
            retry(5, 100, 1000, shouldRetry = { it !is IllegalStateException }) {
                calls++
                throw IllegalStateException("fatal")
            }
        }
        assertEquals("fatal", ex.message)
        assertEquals(1, calls)
        assertEquals(0, currentTime)
        assertTrue(ex.suppressed.isEmpty())
    }

    @Test fun shouldRetryFalseAfterEarlierFailure() = runTest {
        var calls = 0
        val ex = assertFailsWith<RuntimeException> {
            retry(5, 100, 1000, shouldRetry = { it.message != "stop" }) { a ->
                calls++
                throw RuntimeException(if (a == 2) "stop" else "go")
            }
        }
        assertEquals("stop", ex.message)
        assertEquals(2, calls)
        assertEquals(100, currentTime)
    }

    @Test fun cancellationExceptionNotRetriedEvenIfShouldRetryTrue() = runTest {
        var calls = 0
        assertFailsWith<CancellationException> {
            retry(5, 100, 1000) { calls++; throw CancellationException("c") }
        }
        assertEquals(1, calls)
    }

    @Test fun cancellingCallerStopsRetryWhileWaiting() = runTest {
        var calls = 0
        val job = launch {
            retry(10, 1000, 1000) { calls++; throw RuntimeException("x") }
        }
        runCurrent()
        assertEquals(1, calls)
        advanceTimeBy(500)
        job.cancelAndJoin()
        advanceTimeBy(10_000)
        assertEquals(1, calls)
        assertTrue(job.isCancelled)
    }

    @Test fun singleAttemptNoWait() = runTest {
        assertFailsWith<RuntimeException> { retry(1, 100, 100) { throw RuntimeException() } }
        assertEquals(0, currentTime)
    }

    @Test fun zeroDelayAllowed() = runTest {
        val r = retry(3, 0, 0) { if (it < 3) error("x") else it }
        assertEquals(3, r)
    }

    @Test fun invalidArguments() = runTest {
        assertFailsWith<IllegalArgumentException> { retry(0, 1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, -1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 10, 5) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, factor = 0.9) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, factor = Double.NaN) { 1 } }
    }

    @Test fun factorOneKeepsConstantDelay() = runTest {
        assertFailsWith<RuntimeException> { retry(4, 50, 1000, factor = 1.0) { throw RuntimeException() } }
        assertEquals(150, currentTime)
    }
}
