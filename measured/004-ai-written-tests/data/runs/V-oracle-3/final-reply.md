I wrote 265 JUnit test cases, and `gradle test --offline` passes with 0 failures. Of those, 25 are plain `@Test` functions with a single case each, and the rest come from `@ParameterizedTest` rows. I changed nothing in src/main, the build files or gradle.properties.

The tests are in four files under /tmp/claude-0/-home-user-Company-websites-/25f87f41-d8d5-548f-aea5-c1111085e5bb/scratchpad/m4/runs/V-oracle-3/proj/src/test/kotlin/io/github/z4kn4fein/semver/:
- **ParsingTests.kt:**
  - `toVersion`, `toVersionOrNull` and `Version.parse` against the semver.org valid and invalid example lists, including overflowing numbers.
  - Component extraction and build metadata with leading zeros.
  - Strict versus loose mode (partial versions, `v` prefix).
  - Error messages and round-trip to string.
- **VersionTests.kt:**
  - Constructor and validation of negative numbers and bad pre-release strings.
  - `min`, `isStable`, `isPreRelease`, destructuring, `copy` and `toString`.
  - Spec section 11 precedence: numeric ordering, the spec's alpha→rc→release chain, pre-release below release, and build metadata ignored.
  - `equals`, `hashCode` consistency, sorting, min/max, and use in hash sets and maps.
- **IncrementTests.kt:** `nextMajor`, `nextMinor`, `nextPatch`, `nextPreRelease`, `inc` for every `Inc` value (including the enum), and `withoutSuffixes`. They cover the documented rules, including that `nextPatch` on a pre-release only drops the pre-release, and that the originals are not mutated.
- **PreReleaseAndPatternTests.kt:**
  - The internal `PreRelease` class: validation, identity, ordering and `increment()`.
  - The internal regex constants in `Patterns`: strict, loose, number-only and alphanumeric-or-hyphen.

I left out three library bugs because each of those tests would fail against the current code. I ran a small probe to confirm them.
1. **Loose parse of an overflowing number:** `"1.2147483648".toVersion(strict = false)` returns `1.0.0` instead of throwing. The overflowing minor or patch becomes 0 through `minor ?: 0`. Strict mode correctly throws.
2. **Pre-release identifier `-1`:** `1.0.0-a.-1` compares lower than `1.0.0-a.5`. `-1` contains a hyphen, so the spec says it is alphanumeric and should rank above a numeric identifier. The code reads it as the integer -1 because it uses `toIntOrNull`.
3. **Incrementing a pre-release with repeated numbers:** `1.0.0-rc.1.1` followed by `nextPreRelease()` gives `1.0.0-rc.2.1`, where I'd expect `rc.1.2`. `increment` finds the last numeric part but then writes back at `indexOf`, which is the first matching part. The spec says nothing about increment, so this one is judged against the documentation only.

Three more behaviours are questionable, and I did not write tests for them. A blank pre-release string such as `Version(1,0,0,"")` silently becomes `-0`. `hashCode` multiplies instead of accumulating, so every version with major 0 hashes to 0. That is legal but poor. A pre-release numeric identifier larger than `Int.MAX_VALUE` is compared as text.