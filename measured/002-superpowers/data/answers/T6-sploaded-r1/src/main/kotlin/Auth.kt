import kotlinx.coroutines.*
import kotlin.coroutines.CoroutineContext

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
    private var inFlight: Deferred<String>? = null // guarded by lock

    suspend fun <T> call(request: suspend (accessToken: String) -> T): T {
        val used = synchronized(lock) { store.accessToken }
        return try {
            request(used)
        } catch (e: UnauthorizedException) {
            request(refreshIfStale(used))
        }
    }

    /** Returns a fresh access token; [stale] is the token that just got a 401. */
    private suspend fun refreshIfStale(stale: String): String {
        val context = currentCoroutineContext()
        val refresh = synchronized(lock) {
            if (store.accessToken != stale) return store.accessToken
            inFlight ?: startRefresh(context).also { inFlight = it }
        }
        return refresh.await()
    }

    // Runs in its own scope (not a child of any caller), so cancelling one caller does not cancel the refresh.
    private fun startRefresh(context: CoroutineContext): Deferred<String> {
        val scope = CoroutineScope(context.minusKey(Job) + SupervisorJob())
        return scope.async(start = CoroutineStart.LAZY) {
            try {
                val token = synchronized(lock) { store.refreshToken }
                val (access, refresh) = api.refresh(token)
                synchronized(lock) {
                    store.accessToken = access
                    store.refreshToken = refresh
                }
                access
            } finally {
                synchronized(lock) { inFlight = null }
            }
        }
    }
}
