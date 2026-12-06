I added `retry` in `src/main/kotlin/Retry.kt` with the exact signature you gave. `gradle test -q --offline` passes, including the 12 new tests.

I followed the Superpowers test-driven-development skill. I wrote the tests first against a stub that threw `TODO`, and all 12 failed. Then I implemented `retry` and all 12 passed.

**Behaviour**
- It throws `IllegalArgumentException` for `times < 1`, `initialDelayMs < 0`, `maxDelayMs < initialDelayMs` or `factor < 1.0`. A NaN `factor` is also rejected.
- `block` gets attempt numbers starting at 1, and the first success is returned straight away.
- The wait after a failed attempt is `min(initialDelayMs * factor^(k-1), maxDelayMs)`, done with `delay`. Each wait is computed from the previous one and clamped to `maxDelayMs`, so huge `times` or `factor` values cannot overflow.
- A `CancellationException` is rethrown immediately and never retried. Cancelling the caller while it is waiting stops the retry.
- If `shouldRetry` returns false, that exception is rethrown at once with no wait.
- If every attempt fails, the last exception is thrown with the earlier ones attached as suppressed, in the order they happened.

**Tests**, in `src/test/kotlin/RetryTest.kt`, run on virtual time. They cover:
- success on the first try and the backoff timing;
- your `times = 100, initialDelayMs = 1000, maxDelayMs = 60000, factor = 10.0` example, which waits 1000, 10000, then 60000 each time;
- suppressed exceptions and their order;
- `shouldRetry` returning false on the first and a later attempt;
- cancellation, both when `block` throws it and when the caller is cancelled mid-wait;
- `times = 1`;
- zero delay;
- `factor = 1.0`;
- the invalid arguments.
