I added `retry` in `src/main/kotlin/Retry.kt` with exactly the signature you gave. All 12 tests pass after a full rerun (`gradle test --offline --rerun-tasks`, BUILD SUCCESSFUL).

I wrote the tests first in `src/test/kotlin/RetryTest.kt`. They failed to compile because `retry` didn't exist yet. I then wrote the implementation and ran the whole suite.

The tests use virtual time and cover:
- immediate success, and attempt numbers starting at 1;
- the backoff schedule (waits of 100, 200, 400 ms);
- the overflow case you described (times = 100, initial 1000, max 60000, factor 10.0), which waits 1000, 10000, then 60000 every time after;
- the last exception being thrown, with earlier ones suppressed in order;
- `shouldRetry` returning false, which rethrows immediately with no wait;
- `CancellationException` never being retried, and cancelling the caller during a wait stopping the retry;
- all four argument checks.

Implementation notes:
- The wait is kept as a `Double` and capped at `maxDelayMs` after every step, so it can't overflow even with huge factors.
- If `shouldRetry` returns false on a later attempt, the earlier failures are still attached as suppressed exceptions. Your spec doesn't say either way, so I chose to keep them.
- `times = 1` makes a single attempt, with no wait and nothing suppressed.
