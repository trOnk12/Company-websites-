The bug is fixed, and all 7 tests pass (`gradle test -q --offline` printed nothing). I wrote the failing tests first, and 5 of the 7 failed against the old code.

**Cause:** every request that got a 401 called `api.refresh(store.refreshToken)` on its own. When several requests failed together after the app came back from the background, they all sent the same refresh token. The server accepted the first and rejected the rest with "refresh token already used", which logged the user out.

**Fix (in `src/main/kotlin/Auth.kt`, public API unchanged):**
- **One shared refresh:** all requests that hit a 401 at the same time wait for a single refresh and retry with its result.
- **Stale token:** a request whose token has already been replaced retries with the current token and does not refresh again.
- **Refresh failure:** every waiter gets the refresh's exception, and the next 401 starts a fresh refresh.
- **Cancellation:** the refresh runs in its own scope, so cancelling one request, even the only one waiting, doesn't cancel it. The new tokens are still saved.
- **Second 401:** it is still thrown to the caller after one retry.

I added `src/test/kotlin/AuthConcurrencyTest.kt` with 6 tests covering those cases. The existing `AuthTest` is unchanged and still passes.
