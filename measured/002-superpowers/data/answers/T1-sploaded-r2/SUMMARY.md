I added `fun compareVersions(a: String, b: String): Int` as a top-level function in `src/main/kotlin/SemVer.kt`, and the full suite passes (`gradle test --offline`: 10 tests passed, build successful).

- **Validity:** a string must match the official semver.org grammar exactly. The regex is ASCII-only, so Unicode digits and trailing newlines are rejected, and anything else throws `IllegalArgumentException`. That covers leading zeros, a `v` prefix, spaces, empty pre-release or build parts, and a missing patch number.
- **Precedence:** it follows section 11. It compares major, minor and patch numerically, and a pre-release version ranks below the same version without one. Pre-release identifiers are compared left to right: numeric ones numerically, alphanumeric ones in ASCII order, and numeric ranks below alphanumeric. If all shared identifiers are equal, the version with more identifiers is higher. Build metadata is ignored.
- **Large numbers:** numbers are compared as strings by length and then lexically, which is safe because the grammar forbids leading zeros. A 20-digit patch number therefore cannot overflow.
- **Return value:** it is always -1, 0 or 1.

I followed test-first order. I wrote `src/test/kotlin/SemVerTest.kt` and saw it fail to compile because the function didn't exist, then wrote the implementation and re-ran the suite. The tests cover the full ordering chain from the spec, numeric versus lexical order, huge numbers, build metadata, identifier edge cases, a list of valid versions, and about 50 invalid strings checked in both argument positions.

I did not run a deliberate break-the-code check to confirm the tests fail on wrong behavior. The red step was only the compile failure.
