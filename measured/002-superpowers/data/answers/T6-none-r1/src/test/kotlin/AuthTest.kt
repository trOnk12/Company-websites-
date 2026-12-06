import kotlin.test.*
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.async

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
    @Test fun concurrentRequestsRefreshOnce() = runTest {
        val store = TokenStore("old", "r1")
        var calls = 0
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                calls++
                kotlinx.coroutines.delay(100)
                check(refreshToken == "r1") { "refresh token already used" }
                return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val results = (1..5).map {
            async { client.call { t -> if (t == "old") throw UnauthorizedException() else "ok $t" } }
        }.map { it.await() }
        assertEquals(List(5) { "ok new" }, results)
        assertEquals(1, calls)
    }

    @Test fun failedRefreshFailsWaitersThenRetries() = runTest {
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
        val first = (1..3).map { async { runCatching { client.call { t -> if (t == "old") throw UnauthorizedException() else t } } } }.map { it.await() }
        assertTrue(first.all { it.exceptionOrNull() is IllegalStateException })
        assertEquals("new", client.call { t -> if (t == "old") throw UnauthorizedException() else t })
        assertEquals(2, calls)
    }

    @Test fun cancellingOneWaiterKeepsRefresh() = runTest {
        val store = TokenStore("old", "r1")
        val api = object : AuthApi {
            override suspend fun refresh(refreshToken: String): Pair<String, String> {
                kotlinx.coroutines.delay(100); return "new" to "r2"
            }
        }
        val client = AuthenticatedClient(store, api)
        val a = async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } }
        val b = async { client.call { t -> if (t == "old") throw UnauthorizedException() else t } }
        kotlinx.coroutines.delay(10)
        a.cancel()
        assertEquals("new", b.await())
    }

    @Test fun secondUnauthorizedPropagates() = runTest {
        val client = AuthenticatedClient(TokenStore("old", "r1"), object : AuthApi {
            override suspend fun refresh(refreshToken: String) = "new" to "r2"
        })
        assertFailsWith<UnauthorizedException> { client.call<String> { throw UnauthorizedException() } }
    }
}
