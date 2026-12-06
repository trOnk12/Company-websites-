import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent

/** Fake server: each refresh token works once; counts refreshes. */
class FakeApi(private val gate: CompletableDeferred<Unit>? = null, private val failWith: Exception? = null) : AuthApi {
    val used = mutableSetOf<String>()
    var refreshCalls = 0
    override suspend fun refresh(refreshToken: String): Pair<String, String> {
        refreshCalls++
        gate?.await()
        failWith?.let { throw it }
        check(used.add(refreshToken)) { "refresh token already used" }
        val n = refreshCalls
        return "access$n" to "r${n + 1}"
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AuthTest {
    @Test fun refreshesOnceAndRetries() = runTest {
        val store = TokenStore("old", "r1")
        val api = object : AuthApi { override suspend fun refresh(refreshToken: String) = "new" to "r2" }
        val client = AuthenticatedClient(store, api)
        val result = client.call { token -> if (token == "old") throw UnauthorizedException() else "ok with $token" }
        assertEquals("ok with new", result)
        assertEquals("r2", store.refreshToken)
    }

    @Test fun concurrentRequestsShareOneRefresh() = runTest {
        val store = TokenStore("old", "r1")
        val gate = CompletableDeferred<Unit>()
        val api = FakeApi(gate)
        val client = AuthenticatedClient(store, api)
        val results = (1..5).map { i ->
            async { client.call { t -> if (t == "old") throw UnauthorizedException() else "$i:$t" } }
        }
        runCurrent()
        gate.complete(Unit)
        assertEquals((1..5).map { "$it:access1" }, results.awaitAll())
        assertEquals(1, api.refreshCalls)
    }

    @Test fun staleTokenRetriesWithoutRefreshing() = runTest {
        val api = FakeApi()
        val client = AuthenticatedClient(TokenStore("new", "r2"), api)
        val result = client.call { t -> if (t == "stale") throw UnauthorizedException() else "ok $t" }
        assertEquals("ok new", result)
        assertEquals(0, api.refreshCalls)
    }

    @Test fun lateRequestWithReplacedTokenDoesNotRefreshAgain() = runTest {
        val store = TokenStore("old", "r1")
        val api = FakeApi()
        val client = AuthenticatedClient(store, api)
        val release = CompletableDeferred<Unit>()
        // Request B started with "old" but only fails after the refresh has already finished.
        val b = async {
            client.call { t -> if (t == "old") { release.await(); throw UnauthorizedException() } else "B:$t" }
        }
        runCurrent()
        assertEquals("A:access1", client.call { t -> if (t == "old") throw UnauthorizedException() else "A:$t" })
        release.complete(Unit)
        assertEquals("B:access1", b.await())
        assertEquals(1, api.refreshCalls)
    }

    @Test fun secondUnauthorizedIsThrownToCaller() = runTest {
        val client = AuthenticatedClient(TokenStore("old", "r1"), FakeApi())
        var calls = 0
        assertFailsWith<UnauthorizedException> { client.call<String> { calls++; throw UnauthorizedException() } }
        assertEquals(2, calls)
    }

    @Test fun failedRefreshFailsAllWaitersAndNextUnauthorizedStartsNewRefresh() = runTest {
        val store = TokenStore("old", "r1")
        val gate = CompletableDeferred<Unit>()
        var fail = true
        val api = object : AuthApi {
            var calls = 0
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                calls++
                gate.await()
                if (fail) throw IllegalStateException("refresh failed")
                return "fresh" to "r9"
            }
        }
        val client = AuthenticatedClient(store, api)
        val rs = (1..3).map { async { runCatching { client.call { t -> if (t == "old") throw UnauthorizedException() else t } } } }
        runCurrent()
        gate.complete(Unit)
        rs.awaitAll().forEach { r ->
            val e = r.exceptionOrNull()
            assertTrue(e is IllegalStateException && e.message == "refresh failed", "got $e")
        }
        assertEquals(1, api.calls)
        fail = false
        assertEquals("fresh", client.call { t -> if (t == "old") throw UnauthorizedException() else t })
        assertEquals(2, api.calls)
    }

    @Test fun cancellingOneRequestDoesNotCancelSharedRefresh() = runTest {
        val store = TokenStore("old", "r1")
        val gate = CompletableDeferred<Unit>()
        val api = FakeApi(gate)
        val client = AuthenticatedClient(store, api)
        val a = async { client.call { t -> if (t == "old") throw UnauthorizedException() else "A:$t" } }
        val b = async { client.call { t -> if (t == "old") throw UnauthorizedException() else "B:$t" } }
        runCurrent()
        a.cancel()
        runCurrent()
        gate.complete(Unit)
        assertEquals("B:access1", b.await())
        assertEquals(1, api.refreshCalls)
        assertEquals("r2", store.refreshToken)
    }
}
