I added `compareVersions(a: String, b: String): Int` in `src/main/kotlin/SemVer.kt`, and all 7 tests pass with `gradle test --offline`. I followed the TDD skill: I wrote `src/test/kotlin/SemVerTest.kt` first, watched it fail against a stub, then implemented.

- **Validation:** each version is checked against the strict SemVer 2.0.0 grammar, using ASCII digits only.
  - It rejects leading zeros in the major, minor, patch and numeric pre-release parts.
  - It rejects empty identifiers and anything with surrounding whitespace, a trailing newline or a `v` prefix.
  - Any invalid input on either side throws `IllegalArgumentException`.
- **Precedence:**
  - Major, minor and patch are compared numerically.
  - A release outranks any of its pre-releases.
  - Pre-release identifiers compare field by field. Numeric ones compare numerically and rank below alphanumeric ones, alphanumeric ones compare in ASCII order, and the version with more fields wins when the shorter one is a prefix.
  - Build metadata is ignored.
- **No overflow:** numbers are compared by length and then lexically, so very large values like `99999999999999999999` work. This is covered by a test.
- **Tests:** they cover the ordering chain from the spec, numeric versus lexical order, build metadata, edge cases for pre-release identifiers, and valid and invalid inputs.
- **Bugs caught by the tests:** the first run showed the release-versus-pre-release comparison had its sign flipped, which I fixed. It also showed one of my own test expectations was wrong, and I corrected that.
