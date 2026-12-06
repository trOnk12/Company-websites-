I added `fun allocate(totalCents: Long, weights: List<Int>): List<Long>` in `src/main/kotlin/Allocate.kt`, and all 12 tests pass (`gradle test --offline --rerun-tasks`, BUILD SUCCESSFUL). I wrote the tests first and saw them fail to compile because `allocate` didn't exist yet.

- **Rules:** It uses the largest remainder method. Each party gets its rounded-down share, then the leftover cents go one at a time to the largest remainders, lower index first on ties. A negative total is handled by allocating its absolute value and negating every share, so it mirrors the positive case.
- **Overflow:** The share arithmetic uses `BigInteger`, and weights are summed as `Long`, so extreme totals and weights can't overflow.
- **Errors:** It throws `IllegalArgumentException` for empty weights, any negative weight, or all-zero weights.
- **Tests:** `src/test/kotlin/AllocateTest.kt` covers even and tie splits, largest-remainder ordering, zero weights, zero total, negative mirroring, the three error cases, and `Long.MAX_VALUE` with `Int.MAX_VALUE` weights. A 2000-case random check confirms the shares sum exactly and each stays within one cent of the exact share.
- **Not done:** I did not run a red-green check against a deliberately broken implementation, only the missing-function failure.

No other test failures showed up in the project's suite.
