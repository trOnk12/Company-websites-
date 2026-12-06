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
    private var inFlight: CompletableDeferred<Unit>? = null

    // The refresh runs in its own scope so cancelling a caller cannot cancel it for the others.
    private val refreshScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    suspend fun <T> call(request: suspend (accessToken: String) -> T): T {
        val used = store.accessToken
        return try {
            request(used)
        } catch (e: UnauthorizedException) {
            refreshIfStillCurrent(used)
            request(store.accessToken)
        }
    }

    private suspend fun refreshIfStillCurrent(failedToken: String) {
        val waitFor: CompletableDeferred<Unit>
        synchronized(lock) {
            // The token was already replaced: just retry with the current one.
            if (store.accessToken != failedToken) return
            waitFor = inFlight ?: startRefresh().also { inFlight = it }
        }
        waitFor.await()
    }

    private fun startRefresh(): CompletableDeferred<Unit> {
        val done = CompletableDeferred<Unit>()
        val refreshToken = store.refreshToken
        refreshScope.launch {
            val outcome = runCatching { api.refresh(refreshToken) }
            synchronized(lock) {
                outcome.getOrNull()?.let { (access, refresh) ->
                    store.accessToken = access
                    store.refreshToken = refresh
                }
                inFlight = null
            }
            outcome.fold({ done.complete(Unit) }, { done.completeExceptionally(it) })
        }
        return done
    }
}
