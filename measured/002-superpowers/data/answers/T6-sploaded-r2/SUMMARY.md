Fixed the random logouts. Concurrent 401s now share one refresh instead of each spending the same one-use refresh token. The full suite passes (`gradle test --offline`: 6 tests, 0 failures). I wrote the new tests first and watched them fail before changing `Auth.kt`.

**Cause:** every request that got a 401 called `api.refresh(store.refreshToken)` itself. After the app resumed, several requests did this at once with the same refresh token. The server accepted the first and answered "refresh token already used" to the rest, so those requests failed with the refresh error and the user was logged out.

**Fix, in `src/main/kotlin/Auth.kt`** (public API unchanged):
- `call` remembers which access token each request used.
- On a 401, if the store already holds a different token, the request retries with it and does not refresh.
- Otherwise the first request starts the refresh, and the others wait for that same refresh and retry with its token.
- A second 401 on the retry still goes to the caller.
- If a refresh fails, everyone waiting gets that exception. The next 401 starts a new refresh.
- The refresh runs in its own coroutine, not as a child of any caller. Cancelling one request therefore cannot cancel a refresh others are waiting for. The refresh stores the new tokens itself, so a rotated token is never lost, even if every waiter is cancelled.
- It keeps the caller's dispatcher, so it works under `runTest` virtual time.
- `TokenStore`'s two fields are now `@Volatile`.

**New tests, in `src/test/kotlin/AuthConcurrencyTest.kt`:** five tests, run against a fake server that rotates tokens and rejects reuse.
- Five concurrent 401s cause exactly one refresh.
- A request whose token was already replaced retries without refreshing.
- A second 401 on the retry is thrown to the caller.
- A failed refresh fails all waiters, and the next 401 starts a new refresh.
- Cancelling one waiter does not cancel the shared refresh.

I did not run the red-green check the other way, by reverting the fix and re-running the new tests.
