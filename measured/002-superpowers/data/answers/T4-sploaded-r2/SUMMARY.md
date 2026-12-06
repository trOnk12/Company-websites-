I added `retry` in `src/main/kotlin/Retry.kt` with the exact signature you gave, and the full suite passes (`gradle test -q --offline` exited 0). Most of the 14 tests in `src/test/kotlin/RetryTest.kt` use `runTest` virtual time and check the exact `currentTime` after each wait.

I wrote the tests first and ran them. They failed because `retry` didn't exist yet, and they passed once I added it. I did not do the extra check of temporarily breaking the overflow handling to see the overflow tests fail.

**Rules implemented**
- **Argument checks:** `require` throws `IllegalArgumentException` if `times < 1`, `initialDelayMs < 0`, `maxDelayMs < initialDelayMs` or `factor < 1.0`. A NaN `factor` is also rejected.
- **Return and delays:** `block` gets the attempt number starting at 1, and the first success is returned straight away. After failed attempt k, `delay` waits `min(initialDelayMs * factor^(k-1), maxDelayMs)`. The first wait is `initialDelayMs`.
- **No overflow:** the wait is stored as a Double and never allowed above `maxDelayMs`, so it can't overflow. With `times = 100, 1000, 60000, 10.0` the waits are 1000, 10000, then 60000 for every later wait.
- **`shouldRetry`:** if it returns false, the exception is rethrown at once without waiting.
- **Cancellation:** `CancellationException` is rethrown immediately, is never passed to `shouldRetry`, and is never retried. Cancelling the caller while it is waiting stops the retry, because `delay` throws the cancellation.
- **Final failure:** the last attempt's exception is thrown, with the earlier attempts' exceptions attached via `addSuppressed` in the order they happened.

**Beyond the spec**
- If `shouldRetry` returns false for an exception, the earlier attempts' exceptions are not attached to it. They are attached only when every attempt fails.
- With `initialDelayMs = 0` and an infinite factor, the wait stays at 0 instead of turning into NaN.
- A large `maxDelayMs` such as `Long.MAX_VALUE` can still be reached as a real wait. `delay` then waits effectively forever, which is expected.

I made one fix to my own test. A huge-factor test that used `Long.MAX_VALUE` as `maxDelayMs` hung because of that effectively infinite `delay`. I changed it to use 5000 ms and to assert the waits are 1, 5000, 5000.

No other test failures appeared.
