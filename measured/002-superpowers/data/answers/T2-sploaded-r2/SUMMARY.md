I added `fun allocate(totalCents: Long, weights: List<Int>): List<Long>` in `src/main/kotlin/Allocate.kt`, and `gradle test --offline --rerun-tasks` passes all 14 tests with BUILD SUCCESSFUL.

I wrote the tests first in `src/test/kotlin/AllocateTest.kt` and ran them before any implementation. They failed to compile with "Unresolved reference 'allocate'", which was the expected failure.

**How it works**
- **Validation:** it throws `IllegalArgumentException` for empty weights, any negative weight, or all-zero weights.
- **Overflow:** it uses `BigInteger` for the weight sum and for `total * weight`, so it cannot overflow for any `Long` above `Long.MIN_VALUE` or any `Int` weights, however many there are.
- **Rounding:** every party first gets its rounded-down share (`total * weight / sum`). The leftover cents then go one each to the parties with the largest remainders, and a tie goes to the lower index.
- **Negative totals:** it works on the absolute value and negates every share at the end, so `allocate(-x, w)` is exactly the mirror of `allocate(x, w)`.
- **Zero weights:** a party with weight 0 never receives a leftover cent.

**What the tests cover**
- Ties and largest-remainder ordering.
- Zero weights.
- Negative mirroring.
- The three error cases.
- Huge values: `Long.MAX_VALUE` with `Int.MAX_VALUE` weights, `Long.MIN_VALUE + 1`, and a weight sum beyond `Int` range.
- A randomized check over 2000 cases: shares sum to the total, each share is within one cent of exact, and negation mirrors.

The suite had no pre-existing tests and no failures.
