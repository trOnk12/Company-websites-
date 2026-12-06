I added `retry` in `src/main/kotlin/Retry.kt` with the exact signature you gave, and `gradle test -q --offline` passes. I also added `src/test/kotlin/RetryTest.kt` with 8 tests, using virtual time.

All the rules are implemented as written, including the overflow case: times=100, 1000, 60000, factor 10.0 waits 1000, 10000, then 60000 every time after.

Two behaviours the spec didn't cover:
- **Same exception thrown every attempt:** if every attempt throws the same exception object, it is not added as suppressed to itself. Without that guard, `addSuppressed` would throw an IllegalArgumentException instead.
- **Shared exceptions:** the final exception can already carry suppressed exceptions of its own, so the earlier attempts' failures are added after those.

The tests cover:
- success on a later attempt
- the 100-attempt overflow case
- the order of suppressed exceptions
- huge factors and zero delay
- `shouldRetry` returning false (no wait)
- `CancellationException` (not retried)
- cancelling while waiting
- the same exception thrown twice
- argument validation

My first run of the test file hung once, because one of my own tests used `maxDelayMs = Long.MAX_VALUE` with 2000 attempts and ran out of virtual time. That was a flaw in the test, not in `retry`. I changed the test to use a realistic max delay, and it passes.
