I added `fun compareVersions(a: String, b: String): Int` in `src/main/kotlin/SemVer.kt`, and `gradle test -q --offline` passes (11 tests, 0 failures). I wrote the tests first and saw them fail to compile before writing the implementation.

- **Validation:** both strings are checked against the official SemVer 2.0.0 grammar. Anything invalid throws `IllegalArgumentException`: leading zeros, a missing part, a `v` prefix, empty identifiers, non-ASCII characters, and surrounding spaces or a trailing newline.
- **Precedence:** major, minor and patch are compared as numbers. Numbers are compared as digit strings (length first, then text), so very large values can't overflow. A pre-release version is lower than the same version without one. Pre-release fields are compared one by one:
  - Numeric fields are compared as numbers.
  - A numeric field is lower than a text field.
  - Text fields are compared in ASCII order.
  - If all shared fields are equal, the version with more fields is higher.
- **Build metadata** is ignored, as section 11 requires.

The tests are in `src/test/kotlin/SemVerTest.kt`. They cover the spec's ordering example, the overflow case, build metadata and a long list of valid and invalid strings.
