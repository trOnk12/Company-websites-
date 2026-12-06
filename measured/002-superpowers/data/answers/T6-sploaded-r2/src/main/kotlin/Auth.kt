import kotlinx.coroutines.*
import kotlin.coroutines.CoroutineContext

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
    private var refreshInFlight: Deferred<String>? = null

    suspend fun <T> call(request: suspend (accessToken: String) -> T): T {
        val used = store.accessToken
        return try {
            request(used)
        } catch (e: UnauthorizedException) {
            request(freshTokenAfter401(used))
        }
    }

    /** Returns the token to retry with after a 401 on [used]: the current one if it was already replaced, else the result of the single shared refresh. */
    private suspend fun freshTokenAfter401(used: String): String {
        val context = currentCoroutineContext()
        val refresh = synchronized(lock) {
            val current = store.accessToken
            if (current != used) return current
            refreshInFlight?.takeIf { it.isActive } ?: startRefresh(context).also { refreshInFlight = it }
        }
        return refresh.await() // cancelling this waiter only stops waiting; the refresh itself keeps running
    }

    // Runs in its own scope (no parent Job) so no single caller's cancellation can cancel it. It keeps the caller's
    // dispatcher. It stores the rotated tokens itself, so they are never lost even if every waiter is cancelled.
    private fun startRefresh(callerContext: CoroutineContext): Deferred<String> =
        CoroutineScope(callerContext.minusKey(Job)).async {
            val (access, refresh) = api.refresh(store.refreshToken)
            synchronized(lock) {
                store.refreshToken = refresh
                store.accessToken = access
            }
            access
        }
}
