I added `allocate(totalCents: Long, weights: List<Int>): List<Long>` in `src/main/kotlin/Allocate.kt`, and `gradle test -q --offline` passes with no failures.

I wrote the tests first in `src/test/kotlin/AllocateTest.kt`. The first run failed to compile because `allocate` didn't exist. I then wrote the function and the suite went green. I rewrote three of the first-draft test lines because they were garbled, and the expected values in them were checked by hand.

- **Method:** it uses largest remainder. Each party gets its rounded-down share, and the leftover cents go to the largest fractional remainders, with the lower index winning ties.
- **No overflow:** the arithmetic runs in `BigInteger`, so large totals and weights can't overflow. Because the weight sum can't be zero or negative after validation, the leftover count is always smaller than the number of parties with a nonzero remainder, so zero-weight parties never get a cent.
- **Negatives:** a negative total is handled by allocating the absolute value and negating every share. `Long.MIN_VALUE` is excluded, as the task allows.
- **Errors:** it throws `IllegalArgumentException` for empty weights, any negative weight, or all-zero weights.
- **Tests cover:**
  - even splits and the tie rule
  - remainder ordering
  - zero weights and a zero total
  - the negative mirror
  - `Long.MAX_VALUE` with `Int.MAX_VALUE` weights
  - a single party
  - the three error cases
