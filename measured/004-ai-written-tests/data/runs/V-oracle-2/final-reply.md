I wrote 178 test executions (about 72 test methods, many parameterized), and `gradle test --offline` passes. 4 of the 178 are `@Disabled` because they expose real bugs. Counting the disabled ones as skipped, 174 pass. I changed nothing in src/main, the build files or gradle.properties.

The tests are in `src/test/kotlin/io/github/z4kn4fein/semver/`, in `VersionTests.kt` and `PatternsTests.kt`.

**What they cover**
- **Parsing:**
  - About 35 valid and 55 invalid strict version strings, including leading zeros, empty identifiers, `+` and `-` edge cases, whitespace, and numbers above Int range.
  - Loose mode fills missing parts with zero and accepts a `v` prefix. It still rejects garbage.
  - `toVersionOrNull` and the exception message.
- **Construction:** defaults, `Version.min`, negative numbers, invalid pre-release, destructuring, `copy`, `isStable`, `isPreRelease`, and `toString` round trips.
- **Precedence (spec section 11):**
  - Major, minor and patch compare numerically.
  - A pre-release ranks below the plain version.
  - The spec's own ordering example holds.
  - Numeric identifiers rank below alphanumeric ones, and ASCII order applies to the rest.
  - A longer set of identifiers wins when the prefix is equal.
  - Build metadata is ignored in comparison and equality, and sorting follows precedence.
- **Equality:** reflexive, symmetric and antisymmetric, and equal versions have equal hash codes.
- **Increments:** `nextMajor`, `nextMinor`, `nextPatch`, `nextPreRelease` and `inc` with and without a pre-release, `withoutSuffixes`, the `Inc` enum, immutability, and invalid arguments.
- **Patterns:** the strict, loose, number-only and alphanumeric regexes.

**Bugs the tests found (4 disabled tests, each with a reason in the `@Disabled` message)**
1. Numeric pre-release identifiers above `Int.MAX_VALUE` are compared as strings. `1.0.0-99999999999` ends up lower than `1.0.0-100000000000`. This violates spec rule 11.4.1.
2. `PreRelease.increment` uses `indexOf`, so it bumps the first identifier equal to the last numeric one. `1.0.0-alpha.1.1` becomes `alpha.2.1` instead of `alpha.1.2`.
3. Incrementing a pre-release number of `2147483647` does not work, because the same Int limit stops it being treated as numeric.
4. `Version.hashCode` multiplies by `(31 + x)`, so every version with major 0 hashes to 0. The equals/hashCode contract still holds, but the hash quality is poor.

**One judgement call**
- `nextMajor` and `nextMinor` on a pre-release version such as `1.0.0-rc` go to `2.0.0` and `1.1.0`. I left that untested because the docs and the spec don't say what it should be.