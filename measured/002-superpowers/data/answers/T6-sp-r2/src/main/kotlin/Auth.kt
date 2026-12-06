import kotlinx.coroutines.*

class UnauthorizedException : Exception("401 Unauthorized")

/** Holds the current tokens. The refresh token is rotated by the server: each one works for exactly one refresh. */
class TokenStore(@Volatile var accessToken: String, @Volatile var refreshToken: String)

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
    private var inFlight: Deferred<Unit>? = null

    suspend fun <T> call(request: suspend (accessToken: String) -> T): T {
        val used = store.accessToken
        return try {
            request(used)
        } catch (e: UnauthorizedException) {
            awaitRefresh(used)
            request(store.accessToken)
        }
    }

    /** Makes sure the token [stale] has been replaced, sharing one refresh among all callers. */
    private suspend fun awaitRefresh(stale: String) {
        // The refresh runs in its own scope (same dispatcher, no parent Job), so cancelling one caller
        // cancels only that caller's wait, never the refresh others are waiting for.
        val ctx = currentCoroutineContext().minusKey(Job)
        val refresh = synchronized(lock) {
            if (store.accessToken != stale) return // already replaced: just retry with the current token
            inFlight?.takeIf { !it.isCompleted } ?: CoroutineScope(ctx + SupervisorJob()).async {
                val (access, refresh) = api.refresh(store.refreshToken)
                store.accessToken = access
                store.refreshToken = refresh
            }.also { inFlight = it }
        }
        refresh.await()
    }
}
