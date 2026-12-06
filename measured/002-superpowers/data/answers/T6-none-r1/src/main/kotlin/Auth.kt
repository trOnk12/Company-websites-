import kotlinx.coroutines.*

class UnauthorizedException : Exception("401 Unauthorized")

/** Holds the current tokens. The refresh token is rotated by the server: each one works for exactly one refresh. */
class TokenStore(var accessToken: String, var refreshToken: String)

interface AuthApi {
    /** Exchanges a refresh token for a new (access token, refresh token) pair. Each refresh token can be used only once. */
    suspend fun refresh(refreshToken: String): Pair<String, String>
}

/**
 * Runs authenticated requests and refreshes the access token when the server answers 401.
 *
 * Contract agreed with the mobile team:
 * - A request gets the current access token. If it throws UnauthorizedException, the token is refreshed and the
 *   request is retried once with the new token. A second UnauthorizedException is thrown to the caller.
 * - When several requests get 401 at the same time, the token is refreshed only once; the others wait for that
 *   refresh and retry with its token.
 * - A request whose 401 came from a token that has already been replaced retries with the current token
 *   without refreshing again.
 * - If a refresh fails, every request waiting for it fails with the refresh's exception. The next 401 after
 *   that starts a new refresh.
 * - Cancelling one request must not cancel a refresh that other requests are waiting for.
 */
class AuthenticatedClient(private val store: TokenStore, private val api: AuthApi) {
    private val lock = Any()
    private var inFlight: Deferred<String>? = null

    suspend fun <T> call(request: suspend (accessToken: String) -> T): T {
        val used = synchronized(lock) { store.accessToken }
        return try {
            request(used)
        } catch (e: UnauthorizedException) {
            request(freshToken(used))
        }
    }

    /** Returns a token newer than [stale]: the current one if already replaced, else the result of one shared refresh. */
    private suspend fun freshToken(stale: String): String {
        // Own scope (same dispatcher, no parent Job) so cancelling one caller does not cancel the shared refresh.
        val scope = CoroutineScope(currentCoroutineContext().minusKey(Job))
        var started: Deferred<String>? = null
        val refresh = synchronized(lock) {
            if (store.accessToken != stale) return store.accessToken
            inFlight ?: newRefresh(scope).also { inFlight = it; started = it }
        }
        started?.start()
        return refresh.await()
    }

    private fun newRefresh(scope: CoroutineScope): Deferred<String> {
        lateinit var job: Deferred<String>
        job = scope.async(start = CoroutineStart.LAZY) {
            try {
                val (access, newRefresh) = api.refresh(synchronized(lock) { store.refreshToken })
                synchronized(lock) {
                    store.accessToken = access
                    store.refreshToken = newRefresh
                }
                access
            } finally {
                synchronized(lock) { if (inFlight === job) inFlight = null }
            }
        }
        return job
    }
}
