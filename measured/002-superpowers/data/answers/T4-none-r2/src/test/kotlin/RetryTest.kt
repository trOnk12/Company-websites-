import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {
    @Test fun returnsOnSuccess() = runTest {
        val seen = mutableListOf<Int>()
        val r = retry(3, 10, 100) { a -> seen += a; if (a < 3) error("x$a") else "ok" }
        assertEquals("ok", r); assertEquals(listOf(1, 2, 3), seen); assertEquals(30, currentTime)
    }

    @Test fun capsAndNoOverflow() = runTest {
        val times = mutableListOf<Long>()
        val e = assertFailsWith<IllegalStateException> {
            retry(100, 1000, 60000, 10.0) { a -> times += currentTime; error("e$a") }
        }
        assertEquals("e100", e.message)
        assertEquals(99, e.suppressed.size)
        assertEquals((1..99).map { "e$it" }, e.suppressed.map { it.message })
        val waits = times.zipWithNext { a, b -> b - a }
        assertEquals(listOf(1000L, 10000L, 60000L), waits.take(3))
        assertTrue(waits.drop(2).all { it == 60000L })
    }

    @Test fun hugeFactorAndZeroDelay() = runTest {
        assertFailsWith<RuntimeException> { retry(5, 0, 0, 1e300) { error("x") } }
        assertFailsWith<RuntimeException> { retry(2000, 1, 1000, 1e300) { _ -> throw RuntimeException() } }
    }

    @Test fun shouldRetryFalseRethrowsImmediately() = runTest {
        var n = 0
        assertFailsWith<IllegalStateException> {
            retry(5, 100, 1000, shouldRetry = { false }) { n++; error("x") }
        }
        assertEquals(1, n); assertEquals(0, currentTime)
    }

    @Test fun cancellationExceptionNotRetried() = runTest {
        var n = 0
        assertFailsWith<CancellationException> { retry(5, 100, 1000) { n++; throw CancellationException("c") } }
        assertEquals(1, n)
    }

    @Test fun cancelWhileWaiting() = runTest {
        var n = 0
        val job = launch { retry(5, 1000, 1000) { n++; error("x") } }
        runCurrent()
        job.cancel(); job.join()
        assertTrue(job.isCancelled); assertEquals(1, n)
    }

    @Test fun sameExceptionInstance() = runTest {
        val ex = RuntimeException("same")
        val e = assertFailsWith<RuntimeException> { retry(3, 1, 1) { throw ex } }
        assertSame(ex, e)
    }

    @Test fun validation() = runTest {
        assertFailsWith<IllegalArgumentException> { retry(0, 1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, -1, 1) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 5, 4) { 1 } }
        assertFailsWith<IllegalArgumentException> { retry(1, 1, 1, 0.5) { 1 } }
    }
}
