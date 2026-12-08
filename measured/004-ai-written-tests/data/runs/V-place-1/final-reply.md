I wrote 140 passing tests (`gradle test --offline` is green) and found 5 suspected bugs. I put those in `suspected-bugs/SuspectedBugsTest.kt` and left `src/main`, the build files and `gradle.properties` untouched. To check the 5, I temporarily copied that file into `src/test`, and all 5 failed against the current code. I then removed the copy.

**Tests** (all in `src/test/kotlin/io/github/z4kn4fein/semver/`):
- `VersionParseTest` (48): strict and loose parsing, the `toVersion` and `toVersionOrNull` extensions, about 35 invalid inputs, the `Int.MAX_VALUE` boundary, and `toString` round-trips.
- `VersionTest` (24): constructor, negative numbers, `isStable`/`isPreRelease`, destructuring, `copy`, comparison and the spec precedence order, equals/hashCode (build metadata is ignored), and use as a map key.
- `PreReleaseTest` (29): validation and error messages, trimming, `identity`, `increment`, comparison rules, and equals/hashCode.
- `IncTest` (21): `nextMajor`, `nextMinor`, `nextPatch`, `nextPreRelease`, `inc` dispatch, `withoutSuffixes`, immutability, and invalid pre-release arguments.
- `PatternsTest` (18): the version, loose, number and alphanumeric regexes, plus basic checks on the operator, hyphen and Maven range regexes.

**Suspected bugs** (all in `suspected-bugs/SuspectedBugsTest.kt`):
1. `PreRelease.increment` bumps the wrong part. It finds the last numeric part but then uses `indexOf(value)`, which returns the first equal one. `1.a.1` becomes `2.a.1` instead of `1.a.2`, and `1.1` becomes `2.1`.
2. Numeric identifiers too big for `Int` are compared as text. `1.0.0-99999999999` sorts above `1.0.0-100000000000`, which is the wrong way round.
3. A pre-release part like `-1` is alphanumeric in the spec because it contains a hyphen. The code reads it as the number -1, so `1.0.0-a.-1` sorts below `1.0.0-a.0` when it should sort above.
4. `Version.hashCode` uses `hash *= 31 + x` where it should add. Every 0.x.y version therefore hashes to 0. Equal versions still get equal hashes, so it is a quality problem rather than a contract break.
5. The public `Version` constructor and `copy` do not validate build metadata, but parsing does. `Version(1, 0, 0, buildMetadata = "a_b")` is accepted.

One behaviour I treated as intended and tested as it is: a blank pre-release string becomes `"0"`.