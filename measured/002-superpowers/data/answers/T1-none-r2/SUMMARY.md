I added `compareVersions(a: String, b: String): Int` at top level in `src/main/kotlin/SemVer.kt`, with the exact signature you gave. I also added tests in `src/test/kotlin/SemVerTest.kt`, and `gradle test -q --offline` passes with no failures.

- **Validation:** Each string must match the SemVer 2.0.0 grammar in full, otherwise it throws `IllegalArgumentException`. That rejects leading zeros (`01.0.0`, `1.0.0-01`), empty identifiers, a leading `v`, whitespace or a trailing newline, non-ASCII digits and letters, and anything other than three numeric parts.
- **Comparison:** It compares major, then minor, then patch. A version with a pre-release ranks below the same version without one. Pre-release identifiers are compared left to right, numeric ones by value and the rest in ASCII order. A numeric identifier ranks below an alphanumeric one, and a shorter list ranks below a longer one when all earlier identifiers are equal. Build metadata is ignored, so `1.0.0+a` and `1.0.0+b` return 0.
- **Large numbers:** Numeric parts are compared as strings (by length, then lexically). Very large numbers therefore can't overflow.
- **Return value:** It is always -1, 0 or 1.

The tests cover the ordering chain from the spec, large numbers, build metadata, pre-release edge cases and about 27 invalid inputs, each checked as either argument.
