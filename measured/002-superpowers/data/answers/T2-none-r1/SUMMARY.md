I added `allocate(totalCents: Long, weights: List<Int>): List<Long>` in `src/main/kotlin/Allocate.kt` as a top-level function, and `gradle test -q --offline` passes with no failures.

- **Arithmetic:** it uses `BigInteger` for the sum of weights and for `total * weight`, so large Long totals and large Int weights can't overflow.
- **Largest remainder:** each party first gets its rounded-down share. The leftover cents (always fewer than the number of parties) go to the largest remainders, and a tie goes to the lower index.
- **Zero weights:** a party with weight 0 never receives a leftover cent.
- **Negative totals:** it allocates the absolute value and negates every share, so `allocate(-x, w)` is the mirror of `allocate(x, w)`.
- **Errors:** it throws `IllegalArgumentException` for an empty list, any negative weight, or all-zero weights.

I also added tests in `src/test/kotlin/AllocateTest.kt`. They cover an even split, tie-breaking by index, a zero weight, negative mirroring, a no-overflow case with `Long.MAX_VALUE` and `Int.MAX_VALUE` weights, and the three error cases. Two of them (`largestRemainderWins` and `remainderOrder`) are weak: each only checks part of its result.
