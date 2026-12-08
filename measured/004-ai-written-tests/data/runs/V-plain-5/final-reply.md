I wrote 217 test cases and all of them pass with `gradle test --offline`: 0 failures and 0 skipped. That figure counts each parameterized case separately. It is made up of 57 test functions and the parameter rows they expand into. I changed nothing in src/main, the build files or gradle.properties.

The tests are in `src/test/kotlin/io/github/z4kn4fein/semver/`:

- **PreReleaseTest (51 cases):**
  - **Parsing:** valid strings round-trip, blank input becomes "0", whitespace is trimmed, and invalid input (empty part, leading zero, bad character) throws with the expected message.
  - **Behaviour:** `identity`, `increment`, `compareTo` and the spec's precedence ordering, equality and hash code, and the `toPreRelease` extension.
- **VersionTest (85 cases):**
  - **Construction and properties:** the constructor and defaults, rejection of negative numbers and invalid pre-release, `Version.min`, `isPreRelease`, `isStable`, destructuring, and `copy`.
  - **Parsing:** strict and loose `parse` for valid and invalid inputs, including Int overflow.
  - **Comparison:** ordering, the semver spec's precedence chain, build metadata being ignored in equality, equals and hashCode, use as set and map keys, sorting, and the `toString` round trip.
- **VersionExtensionsTest (43 cases):**
  - **Increments:** `nextMajor`, `nextMinor`, `nextPatch` and `nextPreRelease` (with and without a pre-release argument and with invalid input), `inc` for each `Inc` value, the `Inc` enum, and a check that the original version is not changed.
  - **Other extensions:** `withoutSuffixes`, `satisfies`, `satisfiesAll` and `satisfiesAny` (using `toConstraint` only to build constraints), `toVersion`, `toVersionOrNull` and `VersionFormatException`.
- **PatternsTest (38 cases):** the `VERSION_REGEX`, `LOOSE_VERSION_REGEX`, `ONLY_NUMBER_REGEX` and `ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX` patterns (capture groups, matches and rejects), plus basic checks of the operator, hyphen and Maven patterns.

**Bug in `PreRelease.increment`:** it increments the first part that equals the last numeric part, not the last numeric part itself. For example, "1.alpha.1" becomes "2.alpha.1". I did not write a test for this, so no test locks the wrong behaviour in.