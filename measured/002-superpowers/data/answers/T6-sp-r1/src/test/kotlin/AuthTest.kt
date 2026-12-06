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

    @Test fun concurrentUnauthorizedRefreshesOnce() = runTest {
        val store = TokenStore("old", "r1")
        var calls = 0
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                calls++
                check(refreshToken == "r1") { "refresh token already used" }
                delay(100)
                return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val results = (1..5).map { async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } } }.awaitAll()
        assertEquals(List(5) { "new" }, results)
        assertEquals(1, calls)
    }

    @Test fun failedRefreshFailsWaitersAndNextRefreshStartsFresh() = runTest {
        val store = TokenStore("old", "r1")
        var calls = 0
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                calls++
                delay(100)
                if (calls == 1) throw IllegalStateException("boom")
                return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val failed = (1..3).map { async { runCatching { client.call { t -> if (t == "old") throw UnauthorizedException() else t } } } }.awaitAll()
        assertTrue(failed.all { it.exceptionOrNull() is IllegalStateException })
        assertEquals("new", client.call { t -> if (t == "old") throw UnauthorizedException() else t })
        assertEquals(2, calls)
    }

    @Test fun cancellingOneRequestDoesNotCancelSharedRefresh() = runTest {
        val store = TokenStore("old", "r1")
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> { delay(100); return "new" to "r2" }
        }
        val client = AuthenticatedClient(store, api)
        val a = async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } }
        val b = async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } }
        runCurrent()
        a.cancel()
        assertEquals("new", b.await())
        assertEquals("r2", store.refreshToken)
    }

    @Test fun requestWithReplacedTokenRetriesWithoutRefreshing() = runTest {
        val store = TokenStore("old", "r1")
        val api = object : AuthApi { override suspend fun refresh(refreshToken: String): Pair<String, String> = error("must not refresh") }
        val client = AuthenticatedClient(store, api)
        val r = client.call { t ->
            if (t == "old") { store.accessToken = "new"; store.refreshToken = "r2"; throw UnauthorizedException() } else t
        }
        assertEquals("new", r)
    }
}
