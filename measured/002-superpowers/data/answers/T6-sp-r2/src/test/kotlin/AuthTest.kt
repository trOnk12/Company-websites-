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

    @Test fun concurrentRequestsRefreshOnce() = runTest {
        val store = TokenStore("old", "r1")
        var calls = 0
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                calls++
                delay(100)
                check(refreshToken == "r1") { "refresh token already used" }
                return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val results = (1..5).map { async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } } }.awaitAll()
        assertEquals(List(5) { "new" }, results)
        assertEquals(1, calls)
    }

    @Test fun staleTokenRetriesWithoutRefreshing() = runTest {
        val store = TokenStore("old", "r1")
        val api = object : AuthApi { override suspend fun refresh(refreshToken: String): Pair<String, String> = fail("no refresh") }
        val client = AuthenticatedClient(store, api)
        var first = true
        val r = client.call { t -> if (first) { first = false; store.accessToken = "new"; throw UnauthorizedException() } else t }
        assertEquals("new", r)
    }

    @Test fun failedRefreshFailsAllWaitersThenNextStartsNew() = runTest {
        val store = TokenStore("old", "r1")
        var calls = 0
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                calls++; delay(10)
                if (calls == 1) throw IllegalStateException("boom")
                return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val fails = (1..3).map { async { runCatching { client.call { t -> if (t == "old") throw UnauthorizedException() else t } } } }.awaitAll()
        assertTrue(fails.all { it.exceptionOrNull() is IllegalStateException })
        assertEquals(1, calls)
        assertEquals("new", client.call { t -> if (t == "old") throw UnauthorizedException() else t })
        assertEquals(2, calls)
    }

    @Test fun cancellingOneRequestKeepsRefreshAlive() = runTest {
        val store = TokenStore("old", "r1")
        val api = object : AuthApi { override suspend fun refresh(refreshToken: String): Pair<String, String> { delay(100); return "new" to "r2" } }
        val client = AuthenticatedClient(store, api)
        val a = async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } }
        val b = async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } }
        advanceTimeBy(50)
        a.cancel()
        assertEquals("new", b.await())
    }

    @Test fun secondUnauthorizedIsThrown() = runTest {
        val api = object : AuthApi { override suspend fun refresh(refreshToken: String) = "new" to "r2" }
        val client = AuthenticatedClient(TokenStore("old", "r1"), api)
        assertFailsWith<UnauthorizedException> { client.call<String> { throw UnauthorizedException() } }
    }
}
