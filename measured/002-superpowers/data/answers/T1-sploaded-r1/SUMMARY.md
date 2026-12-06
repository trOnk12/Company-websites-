I added `fun compareVersions(a: String, b: String): Int` as a top-level function in `src/main/kotlin/SemVer.kt` (in the T1-sploaded-r1 workspace). `gradle test -q --offline` passes: 11 tests, 0 failures, 0 errors, no other tests in the suite.

I wrote the tests first, in `src/test/kotlin/SemVerTest.kt`. They failed to compile because `compareVersions` didn't exist yet, and then passed once I added it. I did not do a revert-the-fix check on any individual test.

**How it behaves**
- **Precedence:** it follows section 11 of the spec. Major, minor and patch are compared as numbers (BigInteger, so very large numbers don't overflow). A version with a pre-release ranks below the same version without one.
- **Pre-release identifiers:** these are compared field by field. Numeric ones compare as numbers, numeric ranks below alphanumeric, and alphanumeric ones compare in ASCII order. If all shared fields are equal, the version with more fields ranks higher.
- **Build metadata:** it is checked for validity but ignored when comparing.
- **Invalid input:** any malformed string on either side throws `IllegalArgumentException` with a message saying why. That covers:
  - a wrong number of core parts, leading zeros in core parts, or non-digits in them;
  - leading zeros in numeric pre-release identifiers;
  - empty identifiers, empty `-` or `+` sections, more than one `+`, and characters outside `[0-9A-Za-z-]`;
  - a leading `v`, whitespace, a trailing newline, and non-ASCII digits.
- **Parsing:** I parse by hand with ASCII checks instead of a regex, which avoids the `$`-before-trailing-newline and Unicode-digit pitfalls.

The tests cover the spec's example ordering chain (alpha through 1.0.0) and the other precedence cases above. They also cover valid edge cases (e.g. `1.0.0-0A`, `1.0.0+-`) and about 40 invalid strings checked on both argument positions.
