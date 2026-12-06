I fixed the logout bug in `src/main/kotlin/Auth.kt`, and `gradle test -q --offline` passes, including the new tests.

**Cause:** every request that got a 401 called `api.refresh` with the same refresh token. The first call rotated the token and the rest were rejected with "refresh token already used", which logged the user out.

**Fix:** `AuthenticatedClient` now follows the contract in its doc comment. The public API is unchanged.
- **One refresh at a time:** concurrent 401s share a single in-flight refresh, and the other requests wait for its token and retry with it.
- **Already-replaced token:** a request whose 401 came from a token that has since been replaced retries with the current token and does not refresh again.
- **Failed refresh:** every waiting request fails with the refresh's exception. The next 401 starts a new refresh.
- **Cancellation:** the refresh runs in its own scope. It uses the caller's dispatcher but has no parent job, so cancelling one waiting request doesn't cancel it for the others.
- **Retry limit:** a request is retried once. A second `UnauthorizedException` goes to the caller.

**Tests:** I added four to `src/test/kotlin/AuthTest.kt`:
- Five concurrent 401s cause one refresh, and the fake API rejects a reused token.
- A failed refresh fails all waiters, and the next call starts a new refresh.
- Cancelling one waiter doesn't break the refresh for another.
- A second 401 reaches the caller.
