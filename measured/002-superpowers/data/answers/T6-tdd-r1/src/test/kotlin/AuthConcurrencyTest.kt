import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest

class AuthConcurrencyTest {
    private class GatedApi(val gate: CompletableDeferred<Unit> = CompletableDeferred()) : AuthApi {
        var calls = 0
        val used = mutableListOf<String>()
        var failWith: Exception? = null
        override suspend fun refresh(refreshToken: String): Pair<String, String> {
            calls++
            used += refreshToken
            gate.await()
            failWith?.let { throw it }
            return "new$calls" to "r${calls + 1}"
        }
    }

    private suspend fun yieldAll() { repeat(20) { yield() } }

    @Test fun concurrentUnauthorizedRefreshOnlyOnce() = runTest {
        val store = TokenStore("old", "r1")
        val api = GatedApi()
        val client = AuthenticatedClient(store, api)
        val results = (1..5).map { async { client.call { t -> if (t == "old") throw UnauthorizedException() else "ok $t" } } }
        yieldAll()
        api.gate.complete(Unit)
        assertEquals(List(5) { "ok new1" }, results.awaitAll())
        assertEquals(1, api.calls)
        assertEquals("r2", store.refreshToken)
    }

    @Test fun staleTokenRetriesWithoutRefreshing() = runTest {
        val store = TokenStore("v1", "r1")
        val api = GatedApi().also { it.gate.complete(Unit) }
        val client = AuthenticatedClient(store, api)
        var attempt = 0
        // The token is replaced by someone else while this request is in flight, then it gets a 401.
        val r = client.call { t ->
            if (attempt++ == 0) { store.accessToken = "v2"; throw UnauthorizedException() } else "ok $t"
        }
        assertEquals("ok v2", r)
        assertEquals(0, api.calls)
    }

    @Test fun secondUnauthorizedIsThrown() = runTest {
        val api = GatedApi().also { it.gate.complete(Unit) }
        val client = AuthenticatedClient(TokenStore("a", "r1"), api)
        assertFailsWith<UnauthorizedException> { client.call<String> { throw UnauthorizedException() } }
        assertEquals(1, api.calls)
    }

    @Test fun failedRefreshFailsAllWaitersThenNextStartsNew() = runTest {
        val store = TokenStore("old", "r1")
        val api = GatedApi().also { it.failWith = IllegalStateException("boom") }
        val client = AuthenticatedClient(store, api)
        val results = (1..3).map { async { runCatching { client.call { t -> if (t == "old") throw UnauthorizedException() else "ok" } } } }
        yieldAll()
        api.gate.complete(Unit)
        results.awaitAll().forEach { r ->
            val e = r.exceptionOrNull()
            assertTrue(e is IllegalStateException && e.message == "boom", "got $e")
        }
        assertEquals(1, api.calls)
        api.failWith = null
        assertEquals("ok new2", client.call { t -> if (t == "old") throw UnauthorizedException() else "ok $t" })
        assertEquals(2, api.calls)
    }

    @Test fun cancellingOneRequestDoesNotCancelSharedRefresh() = runTest {
        val store = TokenStore("old", "r1")
        val api = GatedApi()
        val client = AuthenticatedClient(store, api)
        val a = async { client.call { t -> if (t == "old") throw UnauthorizedException() else "ok $t" } }
        val b = async { client.call { t -> if (t == "old") throw UnauthorizedException() else "ok $t" } }
        yieldAll()
        a.cancel()
        yieldAll()
        api.gate.complete(Unit)
        assertEquals("ok new1", b.await())
        assertEquals(1, api.calls)
        assertEquals("r2", store.refreshToken)
    }

    @Test fun cancellingTheOnlyRequestStillCompletesRefresh() = runTest {
        val store = TokenStore("old", "r1")
        val api = GatedApi()
        val client = AuthenticatedClient(store, api)
        val a = async { client.call { t -> if (t == "old") throw UnauthorizedException() else "ok $t" } }
        yieldAll()
        a.cancel()
        yieldAll()
        api.gate.complete(Unit)
        yieldAll()
        assertEquals("r2", store.refreshToken)
        assertEquals("new1", store.accessToken)
    }
}
