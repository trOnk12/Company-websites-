I added `retry` in `src/main/kotlin/Retry.kt` with the exact signature you gave, and `gradle test -q --offline` passes.

I followed the TDD skill. I wrote `src/test/kotlin/RetryTest.kt` first and saw it fail to compile because `retry` didn't exist, then wrote the implementation.

The tests use `runTest` virtual time and cover:
- the first success returning immediately;
- the backoff waits (0, 100, 300, 700 ms);
- your overflow example (times=100, 1000, 60000, factor 10), which waits 1000, then 10000, then 60000 for every later wait;
- the last exception being thrown with earlier ones suppressed in order;
- `shouldRetry` returning false rethrowing without a wait;
- `CancellationException` not being retried, including when `shouldRetry` returns true, and cancelling while waiting stopping the retry;
- the four `IllegalArgumentException` cases.

- **Delay calculation:** the delay is a `Double` that is capped at `maxDelayMs` after each step, so it can't overflow. This gives the same result as `min(initial * factor^(k-1), max)` because `factor >= 1`. A `NaN` factor is also rejected, and an `initialDelayMs` of 0 stays 0.
- **`shouldRetry` false on a later attempt:** your rules say to rethrow "immediately" but don't mention suppressed exceptions. I rethrow that exception as is, without attaching earlier failures. Only exhausting all attempts attaches suppressed exceptions. One test pins this behaviour, so change it if you want them attached.
