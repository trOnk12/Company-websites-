I wrote 217 test cases, and `gradle test --offline` passes: 214 run and pass, 3 are skipped with `@Disabled`. The count includes the parameterized cases. Those 3 cover real bugs the tests found, so they can't pass against the current code. I left them disabled instead of deleting them. I changed nothing in src/main, the build files or gradle.properties.

The tests are in `/tmp/claude-0/-home-user-Company-websites-/25f87f41-d8d5-548f-aea5-c1111085e5bb/scratchpad/m4/runs/V-oracle-1/proj/src/test/kotlin/io/github/z4kn4fein/semver/`:

- **VersionParseTest.kt** covers parsing:
  - About 38 valid and 80 invalid strict inputs, using the SemVer 2.0.0 grammar: leading zeros, empty identifiers, bad characters, a `v` prefix, whitespace, and a missing part.
  - Int overflow and Int.MAX_VALUE.
  - Strict versus loose mode, `toVersionOrNull`, and the error message.
- **VersionTest.kt** covers:
  - Construction and validation, the `isStable` and `isPreRelease` flags, destructuring, `toString`, `copy` and `withoutSuffixes`.
  - Precedence (the spec's example chain, numeric versus text ordering, build metadata ignored), `equals`, `hashCode`, and sorting and set behavior.
  - kotest property tests for the round trip through `toString` and parse, antisymmetry, transitivity, and equality ignoring build metadata.
- **IncTest.kt** covers `nextMajor`, `nextMinor`, `nextPatch`, `nextPreRelease` and `inc` for every `Inc` value, including pre-release arguments, validation, immutability and overflow.
- **PreReleaseTest.kt** covers validation, `identity`, comparison, `equals`, `hashCode` and `increment`.
- **PatternsTest.kt** covers the version and loose-version regex groups, accept and reject cases, and the number and alphanumeric patterns. It also checks the operator, hyphen and Maven regexes.

The 3 disabled tests show two bugs in the library:
1. **Large numeric identifiers:** pre-release identifiers above Int.MAX_VALUE are compared as text instead of numerically, because `PreRelease.compareParts` uses `toIntOrNull`. For example, `1.0.0-10000000000` should be greater than `1.0.0-9999999999`. SemVer 11.4.1 says digit-only identifiers compare numerically. This accounts for two tests, one in PreReleaseTest and one in VersionTest.
2. **Wrong part incremented:** `PreRelease.increment` uses `indexOf`, so it bumps the first part equal to the last numeric value. `1.a.1` becomes `2.a.1` instead of `1.a.2`.

Not covered: the constraints subpackage and the serializers, as instructed. `Version.satisfies`, `satisfiesAll` and `satisfiesAny` also have no tests, because they depend on the constraints code.