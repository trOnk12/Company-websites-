I wrote 133 tests in four files under `src/test/kotlin/io/github/z4kn4fein/semver/`. `gradle test --offline` passes with 0 failures. I changed nothing in `src/main`, the build files or `gradle.properties`.

**What the tests cover**
- **`VersionTest.kt` (66 tests):** parsing in strict and loose mode, with invalid inputs and error messages; the constructor and its validation; `isStable`; `copy`; destructuring; `toString` round-trips; precedence (including the semver spec chain); `equals`/`hashCode`, where build metadata is ignored; and use in sets and sorting.
- **`PreReleaseTest.kt` (26 tests):** validation and error messages, the default and trimming, `increment`, ordering rules, and equality.
- **`IncTest.kt` (22 tests):** `nextMajor`, `nextMinor`, `nextPatch`, `nextPreRelease`, `inc(Inc.*)` and `withoutSuffixes`. It also checks that the original version is unchanged and that invalid pre-release arguments throw.
- **`PatternsTest.kt` (19 tests):** the number, alphanumeric, version, loose, operator, hyphen and Maven regexes, including their capture groups.

**Suspected bugs.** These are in `suspected-bugs/SuspectedBugsTest.kt` (not compiled). I copied the file into `src/test` once and confirmed all four tests fail, then removed it.
1. **`PreRelease.increment` bumps the wrong part.** It finds the last numeric part but then uses `indexOf(value)`, which returns the first equal part. So `alpha.1.1` becomes `alpha.2.1` instead of `alpha.1.2`, and `1.1.1` becomes `2.1.1`.
2. **Large numeric pre-release parts compare wrongly.** `compareParts` uses `toIntOrNull()`, so a numeric part above `Int.MAX_VALUE` is treated as text. `9999999999` then sorts above `10000000000` (compared as text), and above any alphanumeric part such as `a`.
3. **Build metadata is never validated in the constructor or `copy()`.** `Version(1, 0, 0, null, "bad meta!")` or `""` succeeds and prints `1.0.0+bad meta!`, which the parser then rejects. Pre-release is validated, so this looks like an oversight.
4. **`increment` on an overflowing numeric part appends `.0`.** `rc.2147483647` becomes `rc.2147483647.0`, instead of incrementing the number.

**Behaviours I noticed but did not treat as bugs, so there are no tests for them**
- `Version.hashCode` multiplies instead of adding, so every `0.x.y` version hashes to 0. It is still consistent with `equals`, just weak.
- `nextMajor` and `nextMinor` on a pre-release version (for example `2.0.0-alpha`) always bump the number. node-semver would return `2.0.0`.
- An empty pre-release string becomes `0`, so `Version(1, 0, 0, "")` gives `1.0.0-0`.