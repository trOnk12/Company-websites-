import kotlinx.coroutines.*
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class AuthConcurrencyTest {
    /** Server that rotates tokens: each refresh token works once, otherwise it throws. */
    private class RotatingApi(val delayMs: Long = 100, val failFirst: Boolean = false) : AuthApi {
        var calls = 0
        private val used = mutableSetOf<String>()
        override suspend fun refresh(refreshToken: String): Pair<String, String> {
            calls++
            val n = calls
            delay(delayMs)
            if (failFirst && n == 1) throw IllegalStateException("network down")
            check(used.add(refreshToken)) { "refresh token already used" }
            return "access$n" to "refresh$n"
        }
    }

    private fun expiredFor(vararg old: String): suspend (String) -> String = { t ->
        if (t in old) throw UnauthorizedException() else "ok $t"
    }

    @Test fun concurrentUnauthorizedRequestsRefreshOnce() = runTest {
        val store = TokenStore("old", "r0")
        val api = RotatingApi()
        val client = AuthenticatedClient(store, api)
        val results = (1..5).map { async { client.call(expiredFor("old")) } }.awaitAll()
        assertEquals(1, api.calls)
        assertEquals(List(5) { "ok access1" }, results)
        assertEquals("refresh1", store.refreshToken)
    }

    @Test fun requestWithAlreadyReplacedTokenRetriesWithoutRefreshing() = runTest {
        val store = TokenStore("old", "r0")
        val api = RotatingApi()
        val client = AuthenticatedClient(store, api)
        // slow request: started with "old", gets its 401 only after another request already refreshed.
        val slow = async { client.call { t -> delay(500); if (t == "old") throw UnauthorizedException() else "ok $t" } }
        val fast = async { client.call(expiredFor("old")) }
        assertEquals("ok access1", fast.await())
        assertEquals("ok access1", slow.await())
        assertEquals(1, api.calls)
    }

    @Test fun secondUnauthorizedIsThrownToCaller() = runTest {
        val store = TokenStore("old", "r0")
        val client = AuthenticatedClient(store, RotatingApi())
        assertFailsWith<UnauthorizedException> { client.call { throw UnauthorizedException() } }
    }

    @Test fun failedRefreshFailsAllWaitersAndNextUnauthorizedStartsNewRefresh() = runTest {
        val store = TokenStore("old", "r0")
        val api = RotatingApi(failFirst = true)
        val client = AuthenticatedClient(store, api)
        val outcomes = (1..3).map { async { runCatching { client.call(expiredFor("old")) } } }.awaitAll()
        assertEquals(1, api.calls)
        outcomes.forEach { assertTrue(it.exceptionOrNull() is IllegalStateException, "got $it") }
        assertEquals("ok access2", client.call(expiredFor("old")))
        assertEquals(2, api.calls)
    }

    @Test fun cancellingOneWaiterDoesNotCancelSharedRefresh() = runTest {
        val store = TokenStore("old", "r0")
        val api = RotatingApi()
        val client = AuthenticatedClient(store, api)
        val first = async { client.call(expiredFor("old")) } // starts the refresh
        val second = async { client.call(expiredFor("old")) }
        runCurrent()
        first.cancelAndJoin()
        assertEquals("ok access1", second.await())
        assertEquals(1, api.calls)
        assertEquals("refresh1", store.refreshToken)
    }
}
