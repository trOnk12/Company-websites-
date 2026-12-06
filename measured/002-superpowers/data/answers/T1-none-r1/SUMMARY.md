I added `fun compareVersions(a: String, b: String): Int` as a top-level function in `src/main/kotlin/SemVer.kt`. The new tests pass with `gradle test -q --offline`.

- **Validation:** each string must match the SemVer 2.0.0 grammar exactly, otherwise it throws `IllegalArgumentException`. That rejects leading zeros (`01.0.0`, `1.0.0-01`), a `v` prefix, missing parts, empty pre-release or build identifiers, surrounding whitespace, a trailing newline and non-ASCII digits.
- **Comparison:** it follows section 11. Major, minor and patch are compared as numbers, a pre-release version ranks below the same version without one, and build metadata is ignored.
- **Pre-release identifiers:** these compare one by one. Numeric identifiers compare as numbers and rank below alphanumeric ones, which compare in ASCII order. If all shared identifiers are equal, the longer list wins.
- **Large numbers:** numeric parts are compared by length and then digits, not parsed into integers, so very large numbers don't overflow.
- **Return value:** the result is always -1, 0 or 1.

I also added `src/test/kotlin/SemVerTest.kt`. It covers the spec's example ordering, numeric versus lexical comparison, ASCII ordering, huge numbers, build metadata being ignored, valid edge cases, and about 25 invalid strings (checked as either argument).
