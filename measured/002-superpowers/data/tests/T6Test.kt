import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*

class T6Test {
    /** Server: accepts only the newest access token; each refresh token works once; refresh takes 100 ms. */
    class Server(var failNextRefresh: Throwable? = null) : AuthApi {
        var refreshCalls = 0; private var gen = 1
        val current get() = "a$gen"
        private var validRefresh = "r1"
        override suspend fun refresh(refreshToken: String): Pair<String, String> {
            refreshCalls++
            delay(100)
            failNextRefresh?.let { failNextRefresh = null; throw it }
            if (refreshToken != validRefresh) throw IllegalStateException("refresh token already used")
            gen++; validRefresh = "r$gen"
            return "a$gen" to validRefresh
        }
        fun request(token: String): String = if (token == current) "ok:$token" else throw UnauthorizedException()
    }

    @Test fun validTokenNoRefresh() = runTest {
        val s = Server(); val c = AuthenticatedClient(TokenStore("a1", "r1"), s)
        assertEquals("ok:a1", c.call { s.request(it) }); assertEquals(0, s.refreshCalls)
    }
    @Test fun manyConcurrent401sRefreshOnce() = runTest {
        val s = Server(); val store = TokenStore("expired", "r1"); val c = AuthenticatedClient(store, s)
        val results = (1..50).map { async { c.call { s.request(it) } } }.awaitAll()
        assertTrue(results.all { it == "ok:a2" }); assertEquals(1, s.refreshCalls); assertEquals("a2", store.accessToken)
    }
    @Test fun late401ForReplacedTokenDoesNotRefreshAgain() = runTest {
        val s = Server(); val c = AuthenticatedClient(TokenStore("expired", "r1"), s)
        val slow = async { c.call { t -> delay(200); s.request(t) } }
        val fast = async { c.call { s.request(it) } }
        assertEquals("ok:a2", fast.await()); assertEquals("ok:a2", slow.await()); assertEquals(1, s.refreshCalls)
    }
    @Test fun secondUnauthorizedIsThrown() = runTest {
        val s = Server(); val c = AuthenticatedClient(TokenStore("expired", "r1"), s)
        assertFailsWith<UnauthorizedException> { c.call<String> { throw UnauthorizedException() } }
        assertEquals(1, s.refreshCalls)
    }
    @Test fun failedRefreshFailsAllWaitersThenNextCallRefreshesAgain() = runTest {
        val s = Server(failNextRefresh = java.io.IOException("offline")); val c = AuthenticatedClient(TokenStore("expired", "r1"), s)
        val calls = (1..5).map { async { runCatching { c.call { s.request(it) } } } }.awaitAll()
        assertTrue(calls.all { it.exceptionOrNull() is java.io.IOException }, calls.toString())
        assertEquals(1, s.refreshCalls)
        assertEquals("ok:a2", c.call { s.request(it) }); assertEquals(2, s.refreshCalls)
    }
    @Test fun cancellingStarterDoesNotCancelSharedRefresh() = runTest {
        val s = Server(); val c = AuthenticatedClient(TokenStore("expired", "r1"), s)
        val starter = launch { c.call { s.request(it) } }
        runCurrent()
        val waiter = async { c.call { s.request(it) } }
        advanceTimeBy(50); starter.cancel()
        assertEquals("ok:a2", waiter.await()); assertEquals(1, s.refreshCalls)
    }
    @Test fun sequentialExpiriesRefreshEachTime() = runTest {
        val s = Server(); val store = TokenStore("expired", "r1"); val c = AuthenticatedClient(store, s)
        assertEquals("ok:a2", c.call { s.request(it) })
        store.accessToken = "expired-again"
        assertEquals("ok:a3", c.call { s.request(it) }); assertEquals(2, s.refreshCalls)
    }
}
