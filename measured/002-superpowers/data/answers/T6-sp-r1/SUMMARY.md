I fixed the bug in `src/main/kotlin/Auth.kt`, and all 5 tests pass (`gradle test --offline`).

**Cause:** every request that got a 401 called `api.refresh(store.refreshToken)` on its own. When several requests failed at once, they all sent the same refresh token. The server accepts a token once, so the later refreshes were rejected with "refresh token already used", which logged the user out.

**Fix:** `AuthenticatedClient` now follows the contract in its doc comment. The public API is unchanged.
- **Token captured per request:** `call` remembers which access token each request used.
- **Single refresh:** on a 401, the first request starts a refresh and publishes it under a mutex. The other requests wait for that refresh and retry with its token.
- **Already-replaced token:** a request whose token was already replaced skips the refresh and retries with the current token.
- **Failed refresh:** the exception goes to every waiting request, and the next 401 starts a new refresh.
- **Cancellation:** the refresh runs in the client's own `SupervisorJob` scope, using the caller's dispatcher. Cancelling one request does not cancel it for the others.
- **Retry limit:** the retry still happens once, and a second `UnauthorizedException` reaches the caller.

**Tests:** I added four tests to `src/test/kotlin/AuthTest.kt`:
- Five concurrent 401s cause one refresh. The fake API throws if a refresh token is reused.
- A failed refresh fails all waiters, and the next call refreshes again.
- Cancelling one request leaves the shared refresh and the other request working.
- A request whose token was already replaced retries without refreshing.
