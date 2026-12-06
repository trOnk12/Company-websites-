import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*

class AuthTest {
    @Test fun refreshesOnceAndRetries() = runTest {
        val store = TokenStore("old", "r1")
        val api = object : AuthApi { override suspend fun refresh(refreshToken: String) = "new" to "r2" }
        val client = AuthenticatedClient(store, api)
        val result = client.call { token -> if (token == "old") throw UnauthorizedException() else "ok with $token" }
        assertEquals("ok with new", result)
        assertEquals("r2", store.refreshToken)
    }
}

class AuthConcurrencyTest {
    private class FakeApi : AuthApi {
        var calls = 0
        val used = mutableSetOf<String>()
        val gate = CompletableDeferred<Unit>()
        var failWith: Exception? = null
        override suspend fun refresh(refreshToken: String): Pair<String, String> {
            calls++
            check(used.add(refreshToken)) { "refresh token already used" }
            gate.await()
            failWith?.let { throw it }
            return "a$calls" to "r${calls + 1}"
        }
    }

    @Test fun concurrentRequestsRefreshOnce() = runTest {
        val store = TokenStore("old", "r1")
        val api = FakeApi()
        val client = AuthenticatedClient(store, api)
        val results = (1..5).map { async { client.call { t -> if (t == "old") throw UnauthorizedException() else "ok $t" } } }
        runCurrent()
        api.gate.complete(Unit)
        assertEquals(List(5) { "ok a1" }, results.awaitAll())
        assertEquals(1, api.calls)
    }

    @Test fun staleTokenRetriesWithoutRefreshing() = runTest {
        val store = TokenStore("old", "r1")
        val api = FakeApi()
        val client = AuthenticatedClient(store, api)
        val result = client.call { t ->
            if (t == "old") { store.accessToken = "new"; throw UnauthorizedException() }  // 401 for a token already replaced
            "ok $t"
        }
        assertEquals("ok new", result)
        assertEquals(0, api.calls)
    }

    @Test fun secondUnauthorizedIsThrown() = runTest {
        val api = FakeApi().also { it.gate.complete(Unit) }
        val client = AuthenticatedClient(TokenStore("old", "r1"), api)
        assertFailsWith<UnauthorizedException> { client.call<String> { throw UnauthorizedException() } }
        assertEquals(1, api.calls)
    }

    @Test fun refreshFailureFailsAllWaitersAndNextCallRefreshesAgain() = runTest {
        val store = TokenStore("old", "r1")
        val api = FakeApi().also { it.failWith = IllegalStateException("boom") }
        val client = AuthenticatedClient(store, api)
        val rs = (1..3).map { async { runCatching { client.call { t -> if (t == "old") throw UnauthorizedException() else "ok" } } } }
        runCurrent()
        api.gate.complete(Unit)
        rs.awaitAll().forEach { assertEquals("boom", it.exceptionOrNull()?.message) }
        assertEquals(1, api.calls)
        api.failWith = null
        store.refreshToken = "r9"
        assertEquals("ok", client.call { t -> if (t == "old") throw UnauthorizedException() else "ok" })
        assertEquals(2, api.calls)
    }

    @Test fun cancellingOneRequestKeepsRefreshForOthers() = runTest {
        val store = TokenStore("old", "r1")
        val api = FakeApi()
        val client = AuthenticatedClient(store, api)
        val req: suspend (String) -> String = { t -> if (t == "old") throw UnauthorizedException() else "ok $t" }
        val a = async { client.call(req) }
        val b = async { client.call(req) }
        runCurrent()
        a.cancel()
        runCurrent()
        api.gate.complete(Unit)
        assertEquals("ok a1", b.await())
        assertEquals(1, api.calls)
    }
}
