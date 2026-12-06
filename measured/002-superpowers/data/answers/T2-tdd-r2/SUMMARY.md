I added `allocate(totalCents: Long, weights: List<Int>): List<Long>` in `src/main/kotlin/Allocate.kt`. All 14 tests pass with `gradle test -q --offline`.

I followed the test-first rule. I wrote `src/test/kotlin/AllocateTest.kt` first and confirmed it failed, because `allocate` didn't exist and the build didn't compile. I then wrote the function, and all 14 tests passed with 0 failures.

**How it works:**
- **Checks:** it throws `IllegalArgumentException` for an empty list, a negative weight, or all-zero weights.
- **Arithmetic:** it uses `BigInteger` for the weight sum and the products. That avoids overflow for any `Long` total above `Long.MIN_VALUE` and any `Int` weights, even when the weight sum exceeds `Int` or `Long`.
- **Rounding:** it works on `abs(total)`. Each party gets the rounded-down share, and the leftover cents go to the largest fractional remainders, with the lower index winning ties.
- **Negative totals:** it negates every share at the end, so `allocate(-x, w)` is the mirror of `allocate(x, w)`.
- **Zero weights:** a party with weight 0 always has remainder 0, so it never gets a leftover cent.

**What the tests cover:**
- an even split and a three-way tie, where the lowest index gets the extra cent
- a larger remainder beating a lower index
- a zero weight and a zero total
- negative mirroring
- `Long.MAX_VALUE` and `Long.MIN_VALUE + 1` with `Int.MAX_VALUE` weights
- ten `Int.MAX_VALUE` weights, whose sum exceeds `Int`
- the three invalid-input cases
