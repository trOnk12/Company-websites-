I fixed the bug. All 7 tests pass with `gradle test --offline`, the 6 new ones included.

**Cause:** `AuthenticatedClient.call` refreshed on every 401. Five requests that 401 together sent the same refresh token five times. The server only accepts a refresh token once, so it answered "refresh token already used" and the user was logged out.

**Tests first:** I added six tests to `src/test/kotlin/AuthTest.kt`, one per rule in the doc-comment contract, against a fake API that rejects a reused refresh token. I ran them before the fix and four failed: shared refresh, late request with a replaced token, failed refresh, cancellation. The other two (stale token, second 401) passed on the old code, so they only guard against regressions.

**Fix in `src/main/kotlin/Auth.kt`:** public API and signatures are unchanged.
- **One shared refresh:** the first 401 starts a refresh and later 401s wait for the same one. Everyone then retries once with the new token. A second 401 on the retry reaches the caller.
- **Late 401s:** `call` remembers which access token it used. If the store already holds a different one when that request gets its 401, it retries with the current token and does not refresh again.
- **Failed refresh:** all waiting requests fail with the refresh's exception. The next 401 starts a new refresh.
- **Cancellation:** the refresh runs in its own coroutine scope, so cancelling one request does not cancel it for the others.
- **Concurrency:** the check, the join and the clean-up are done under a lock. The refresh is registered before it starts running.

The refresh is not cancelled even if every waiting request is cancelled. It finishes and updates the store, which is what keeps the rotated refresh token from being lost.
