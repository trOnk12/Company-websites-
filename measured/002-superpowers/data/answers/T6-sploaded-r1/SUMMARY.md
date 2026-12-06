I fixed the bug in `src/main/kotlin/Auth.kt`. The full suite now passes with `gradle test --offline`: the existing test plus 5 new ones, 6 of 6 green.

**Cause:** every request that got a 401 called `api.refresh(store.refreshToken)` on its own. With several requests in flight, the second and later calls reused a refresh token the server had already rotated. That produced "refresh token already used" and the logout.

**Fix:**
- **One shared refresh:** a request that gets a 401 first checks whether its token has already been replaced. If so, it retries with the current token and does not refresh. Otherwise it joins the refresh already in flight, or starts one if there is none.
- **Cancellation:** the refresh runs in its own coroutine scope, so cancelling one waiting request does not cancel it for the others.
- **Refresh failure:** every waiter gets the refresh's exception, and the next 401 starts a new refresh.
- **Second 401:** the retry still happens once, and a second `UnauthorizedException` goes to the caller.
- **Public API:** class names, constructors and the `call` signature are unchanged. `AuthenticatedClient` now has two private fields and two private helper functions.

**Tests:** I added `AuthConcurrencyTest` to `src/test/kotlin/AuthTest.kt`. Its fake API throws if a refresh token is used twice. It covers:
- concurrent 401s causing one refresh
- a stale token retrying without refreshing
- a second 401 being thrown to the caller
- a refresh failure reaching every waiter, then a new refresh on the next 401
- cancelling one request while another still waits for the refresh

**TDD caveat:**
- Three of the new tests failed before the fix with "refresh token already used": the concurrent-refresh test, the failure test and the cancellation test.
- The stale-token test also failed at that point, but because the test itself was wrong. I corrected the test and it has only passed since.
- `secondUnauthorizedIsThrown` passed on the old code too, because the old code already behaved that way. It is there as a guard.
- I did not run the new tests against the old code after the corrections, so those results are from the first run only.
