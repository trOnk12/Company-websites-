import kotlinx.coroutines.*
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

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
        val used = store.accessToken
        return try {
            request(used)
        } catch (e: UnauthorizedException) {
            request(refreshedToken(used))
        }
    }

    /** Returns a token newer than [failed], sharing one refresh between all callers. */
    private suspend fun refreshedToken(failed: String): String {
        val dispatcher = currentCoroutineContext()[ContinuationInterceptor] ?: EmptyCoroutineContext
        val refresh = synchronized(lock) {
            // The token was already replaced: no refresh needed.
            if (store.accessToken != failed) return store.accessToken
            inFlight ?: startRefresh(dispatcher).also { inFlight = it }
        }
        // The refresh runs in its own scope, so cancelling this caller does not cancel it.
        return refresh.await()
    }

    private fun startRefresh(dispatcher: CoroutineContext): Deferred<String> {
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        val refreshToken = store.refreshToken
        // LAZY: starts at the first await(), outside the lock.
        return scope.async(start = CoroutineStart.LAZY) {
            try {
                val (access, refresh) = api.refresh(refreshToken)
                synchronized(lock) {
                    store.accessToken = access
                    store.refreshToken = refresh
                    inFlight = null
                }
                access
            } catch (t: Throwable) {
                synchronized(lock) { inFlight = null }
                throw t
            }
        }
    }
}
