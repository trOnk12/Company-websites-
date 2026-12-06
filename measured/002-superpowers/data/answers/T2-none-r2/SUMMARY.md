I added `allocate(totalCents: Long, weights: List<Int>): List<Long>` in `src/main/kotlin/Allocate.kt`, and `gradle test -q --offline` passes.

- **Method:** it uses the largest remainder method.
  - Each share is rounded down, and the leftover cents go to the largest remainders, lowest index first on a tie.
  - Negative totals are handled by allocating the absolute value and negating every share, so the result is the exact mirror.
- **Overflow:** products and sums are computed with `BigInteger`, so any `Long` above `Long.MIN_VALUE` and any `Int` weights are safe.
- **Errors:** it throws `IllegalArgumentException` for an empty list, a negative weight, or all weights zero.
- **Tests:** I added `src/test/kotlin/AllocateTest.kt`. It covers an even split, a weighted split, a zero weight, the tie rule, the negative mirror, extreme values (`Long.MAX_VALUE` and `Long.MIN_VALUE + 1` with `Int.MAX_VALUE` weights) and the three error cases.
