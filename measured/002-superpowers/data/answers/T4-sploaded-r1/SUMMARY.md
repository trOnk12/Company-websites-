I added `retry` in `src/main/kotlin/Retry.kt` with the exact signature you gave, and the full suite passes: 14 tests, 0 failures, 0 errors (`gradle test -q --offline`).

I wrote the tests first in `src/test/kotlin/RetryTest.kt` and watched them fail to compile because `retry` didn't exist. Then I implemented it.

- **Argument checks:** `IllegalArgumentException` for `times < 1`, `initialDelayMs < 0`, `maxDelayMs < initialDelayMs`, and `factor < 1.0`. `NaN` is rejected too.
- **Waiting:** after failed attempt k it waits min(initialDelayMs * factor^(k-1), maxDelayMs) using `delay`, so virtual-time tests work.
- **Overflow:** the delay is tracked as a `Double` and capped at `maxDelayMs` after every step, so it cannot overflow. A test covers `times = 100, 1000, 60000, factor = 10.0`: waits are 1000, 10000, then 60000 for every later wait.
- **Rounding:** because the delay stays a `Double`, a fractional factor does not compound rounding error between waits.
- **`shouldRetry` and cancellation:** if `shouldRetry` returns false the exception is rethrown at once with no wait. A `CancellationException` is rethrown immediately and never retried. Cancelling the caller during a wait stops the retry.
- **All attempts fail:** it throws the last exception with the earlier ones attached as suppressed, in order. If the same exception instance is thrown every time, it skips attaching it to itself, since `addSuppressed` would otherwise throw.

If `shouldRetry` returns false on the last attempt, that exception is thrown without the earlier ones suppressed. I read "rethrow immediately" that way.
