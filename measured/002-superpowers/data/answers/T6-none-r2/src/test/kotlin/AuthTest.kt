import kotlin.test.*
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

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
    @Test fun concurrentUnauthorizedRefreshesOnce() = runTest {
        val store = TokenStore("old", "r1")
        var calls = 0
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                calls++
                check(refreshToken == "r1") { "refresh token already used" }
                kotlinx.coroutines.delay(100)
                return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val results = (1..5).map { async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } } }.awaitAll()
        assertEquals(List(5) { "new" }, results)
        assertEquals(1, calls)
    }

    @Test fun cancellingOneCallerKeepsRefresh() = runTest {
        val store = TokenStore("old", "r1")
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                kotlinx.coroutines.delay(100); return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val a = async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } }
        val b = async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } }
        testScheduler.runCurrent()
        a.cancel()
        assertEquals("new", b.await())
    }

    @Test fun failedRefreshFailsAllThenNewRefreshStarts() = runTest {
        val store = TokenStore("old", "r1")
        var calls = 0
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                calls++
                kotlinx.coroutines.delay(10)
                if (calls == 1) throw IllegalStateException("boom")
                return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val rs = (1..3).map { async { runCatching { client.call { t -> if (t == "old") throw UnauthorizedException() else t } } } }.awaitAll()
        assertTrue(rs.all { it.exceptionOrNull() is IllegalStateException })
        assertEquals("new", client.call { t -> if (t == "old") throw UnauthorizedException() else t })
        assertEquals(2, calls)
    }
}
