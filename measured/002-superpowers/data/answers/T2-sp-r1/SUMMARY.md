I added `allocate(totalCents: Long, weights: List<Int>): List<Long>` in `src/main/kotlin/Allocate.kt` (top level, exact signature). All 8 tests pass with `gradle test -q --offline`.

I followed test-first: I wrote the tests in `src/test/kotlin/AllocateTest.kt` and saw them fail against a stub, then wrote the implementation.

- **Input checks:** it throws `IllegalArgumentException` for empty weights, any negative weight, or all-zero weights.
- **Algorithm:** it works on the absolute value of the total, with all the arithmetic in `BigInteger`, so large totals and weights can't overflow. Each party gets its rounded-down share, then the leftover cents go one at a time to the largest remainders, lower index first on ties. A zero-weight party always ends up with 0.
- **Negative totals:** a negative total is handled by computing the positive case and negating every share. `Long.MIN_VALUE` itself is not supported, as the task allows.
- **Tests:** they cover:
  - tie-breaking and largest-remainder cases;
  - zero weights and a zero total;
  - the negative mirror;
  - `Long.MAX_VALUE` with `Int.MAX_VALUE` weights;
  - a randomised check that shares sum to the total and stay within one cent of the exact share;
  - the three invalid-input cases.
