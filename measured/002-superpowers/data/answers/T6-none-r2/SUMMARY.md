I fixed the bug in `src/main/kotlin/Auth.kt`, and `gradle test -q --offline` passes with no failures. The public API is unchanged.

**Cause:** every request that got a 401 called `api.refresh` with the same refresh token. With several requests failing at once, the first refresh used the token and the rest sent an already-used one. That is the server's "refresh token already used", and it led to the logout.

**Fix:** `AuthenticatedClient` now follows the contract in its doc comment:
- **One shared refresh:** all requests that fail at the same time wait on a single in-flight refresh, and each retries once with the new token.
- **Already-replaced token:** a request whose 401 came from a token that has since been replaced retries with the current token and does not refresh again.
- **Failed refresh:** every waiting request fails with the refresh's exception. The in-flight refresh is cleared, so the next 401 starts a new one.
- **Cancellation:** the refresh runs in its own supervisor scope on the caller's dispatcher. Cancelling one request does not cancel a refresh that others are waiting for.
- **Second 401:** a second `UnauthorizedException` on the retry reaches the caller.

**Tests:** I added three tests to `src/test/kotlin/AuthTest.kt`:
- Five concurrent 401s trigger exactly one refresh, and the fake API fails if a refresh token is reused.
- Cancelling one caller leaves the other's refresh intact.
- A failed refresh fails all waiters, and the next call starts a new refresh.

**Not covered by tests:** a request that fails with an old token after the refresh has already finished. That path is in the code but has no test of its own.
