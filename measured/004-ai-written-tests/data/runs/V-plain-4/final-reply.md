I wrote 225 test executions in 4 files under src/test/kotlin/io/github/z4kn4fein/semver/. `gradle test --offline` passes with 0 failures and 0 skipped. The 225 counts each case of a parameterized test separately; there are about 100 test functions. I changed nothing in src/main, the build files or gradle.properties.

- **VersionTest.kt (82 executions):**
  - The constructor: its defaults, its fields, rejecting negative numbers and rejecting an invalid pre-release.
  - `isStable` and `isPreRelease`.
  - Strict parsing (valid versions with pre-release and build metadata, plus about 23 invalid strings) and the exact error message.
  - Loose parsing (`1`, `1.2`, `v1.2.3`) and the strings it still rejects.
  - `toVersionOrNull`, `copy`, destructuring and `toString` round trips.
  - Ordering: the semver spec's precedence chain, pre-release below release, and build metadata ignored in `equals`, `hashCode` and `compareTo`.
  - Two kotest property tests: parse and `toString` round trip, and ordering matching tuple order.
- **PreReleaseTest.kt (34):**
  - The default and blank input.
  - Parsing: identity, trimming, and rejecting empty parts, leading zeros and invalid characters (with the error messages).
  - `increment` with several shapes.
  - Comparison: numeric versus alphanumeric parts, ASCII order and length.
  - `equals`, `hashCode`, and numbers too large for an Int.
- **ExtensionsTest.kt (50):**
  - `nextMajor`, `nextMinor`, `nextPatch` and `nextPreRelease`, each with and without a pre-release argument.
  - `inc` for every `Inc` value, and the `Inc` enum itself.
  - `withoutSuffixes`.
  - That the originals are not mutated, build metadata is dropped, and the results are greater than the source.
  - `satisfies`, `satisfiesAll` and `satisfiesAny`, using `toConstraint` only to build inputs.
- **PatternsTest.kt (59):** the regexes in `Patterns`: only-number, alphanumeric-or-hyphen, strict and loose version, Maven version, operator condition, hyphen condition and Maven range, including captured groups and rejected inputs.

I pinned down one odd behaviour as it currently is. `PreRelease("1.1").increment()` gives `2.1`, because it replaces the first occurrence of the last numeric value.