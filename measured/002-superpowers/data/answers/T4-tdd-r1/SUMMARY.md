I added the retry helper in `src/main/kotlin/Retry.kt` with the exact signature you gave. The full test suite passes: 10 tests, 0 failures.

I wrote the tests first in `src/test/kotlin/RetryTest.kt` and ran them to confirm they failed. They failed with "Unresolved reference 'retry'". Then I wrote the implementation.

The tests use virtual time and cover each rule in your spec:
- **Success:** the first success is returned straight away, and a later success is returned after the right waits.
- **Delays:** the waits grow by the factor and are capped at `maxDelayMs`. For `times = 100, 1000, 60000, factor = 10.0`, the waits are 1000, 10000, then 60000 every time after.
- **Failures:** if every attempt fails, the last exception is thrown with the earlier ones attached as suppressed exceptions, in order. A single attempt has none attached.
- **`shouldRetry`:** when it returns false, the exception is rethrown at once with no wait.
- **Cancellation:** a `CancellationException` is never retried, and cancelling the caller during a wait stops the retry.
- **Arguments:** each invalid argument throws `IllegalArgumentException`.

The delay is tracked as a `Double` and capped at `maxDelayMs` after each step, so large attempt counts can't overflow. A factor of `NaN` is also rejected with `IllegalArgumentException`.

If `shouldRetry` returns false on the last attempt, the exception is rethrown as is, with no suppressed exceptions attached.
