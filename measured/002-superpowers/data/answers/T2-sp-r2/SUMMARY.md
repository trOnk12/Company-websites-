I added `allocate(totalCents: Long, weights: List<Int>): List<Long>` in `src/main/kotlin/Allocate.kt`, and `gradle test -q --offline` now passes. The Gradle run is quiet on success, so I didn't see a per-test pass list.

I followed the TDD skill. I wrote the tests first against a stub that only threw `TODO`, and all 14 failed. Then I wrote the implementation and re-ran the suite, which passed.

- **Method:** it uses the largest remainder method. It takes each party's rounded-down share and then gives the leftover cents, one each, to the largest remainders. Equal remainders go to the lower index first.
- **Overflow:** the arithmetic is done in `BigInteger`, so `Long.MAX_VALUE` with many `Int.MAX_VALUE` weights doesn't overflow, including the sum of the weights.
- **Negative totals:** a negative total is computed as the negation of the positive case, so the mirror property holds exactly.
- **Errors:** it throws `IllegalArgumentException` for an empty list, any negative weight, or all-zero weights.
- **Zero weights:** a party with weight 0 gets nothing.

The tests are in `src/test/kotlin/AllocateTest.kt`. They cover tie-breaking, the largest-remainder choice, zero weights, a zero total, a single party, negative mirroring, the three error cases and huge values. A randomized property test (2000 cases) checks that the length is right, the shares sum to the total, each share is within 1 cent of the exact share, and the negated total gives the negated shares.
