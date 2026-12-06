I added `retry` in `src/main/kotlin/Retry.kt` with the exact signature you gave, and `gradle test -q --offline` passes.

- **Validation:** it throws `IllegalArgumentException` for `times < 1`, `initialDelayMs < 0`, `maxDelayMs < initialDelayMs` and `factor < 1.0`.
- **Attempts:** `block` gets the attempt number starting at 1, and the first success is returned immediately.
- **Waiting:** after a failed attempt that has another attempt left, it calls `delay(min(initialDelayMs * factor^(k-1), maxDelayMs))`. The first wait is `initialDelayMs`, and virtual time works in tests.
- **No overflow:** the delay is kept as a `Double` and capped at `maxDelayMs` after every step, so it can't overflow. Your example (`times = 100`, 1000, 60000, factor 10.0) waits 1000, 10000, then 60000 for every later wait.
- **`shouldRetry`:** if it returns false, the exception is rethrown immediately with no wait.
- **Cancellation:** `CancellationException` is rethrown at once and never retried. Cancelling the caller during a wait stops the retry, because `delay` is cancellable.
- **All attempts fail:** the last exception is thrown, with the earlier ones added as suppressed exceptions in the order they happened. It skips adding an exception to itself, since `addSuppressed` would throw if the same instance failed more than once.

I added `src/test/kotlin/RetryTest.kt` with 9 tests covering each rule above and the zero-initial-delay case.
