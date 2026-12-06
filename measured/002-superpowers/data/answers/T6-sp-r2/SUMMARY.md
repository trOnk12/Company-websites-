I fixed the logout bug in `src/main/kotlin/Auth.kt`, and `gradle test -q --offline` now passes with no failures. The public API is unchanged.

**Cause:** `AuthenticatedClient.call` called `api.refresh(store.refreshToken)` separately for every request that got a 401. When several requests failed together after the app came back from the background, they all sent the same refresh token. The server accepts a rotated token once, so it answered "refresh token already used" and the user was logged out.

**Fix:** Refreshing now follows the contract in the doc comment.
- **One refresh at a time:** The first request that gets a 401 starts a refresh. The other 401s wait for that refresh and retry with its new token.
- **Already-replaced tokens:** A request whose 401 came from a token that has since been replaced retries with the current token and does not refresh again.
- **Failed refresh:** Every waiting request fails with the refresh's exception. The next 401 starts a new refresh.
- **Cancellation:** The refresh runs in its own scope that uses the caller's dispatcher but has no parent job. Cancelling one request cancels only its own wait, not the refresh.
- **Retry and visibility:** The retry is still made once, so a second `UnauthorizedException` still reaches the caller. I also marked the `TokenStore` token fields `@Volatile`, since the refresh can now write them from another thread.

**Tests:** I added tests to `src/test/kotlin/AuthTest.kt` for the following cases:
- five concurrent 401s cause one refresh;
- an already-replaced token retries without refreshing;
- a failed refresh fails all waiters, and the next 401 starts a new refresh;
- cancelling one request keeps the refresh alive for the others;
- a second 401 is thrown to the caller.

I did not read the Superpowers skill files, because the task was small enough to do directly.
