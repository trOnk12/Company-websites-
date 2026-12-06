I added `compareVersions(a: String, b: String): Int` in `src/main/kotlin/SemVer.kt`, and all 8 tests pass (`gradle test --offline --rerun-tasks`, BUILD SUCCESSFUL).

I followed the CLAUDE.md order. I wrote `src/test/kotlin/SemVerTest.kt` first and ran it, and it failed because `compareVersions` didn't exist yet. Then I wrote the function and the tests passed.

**How it works**
- **Validation:** each string is checked against the official SemVer 2.0.0 grammar, and anything that doesn't match throws `IllegalArgumentException`. That covers leading zeros, a `v` prefix, missing parts, empty identifiers, whitespace and a trailing newline.
- **Number size:** numbers are compared as `BigInteger`, so very large version numbers can't overflow.
- **Comparison:** it follows section 11: major, minor, then patch. A release outranks a pre-release of the same version. Pre-release parts are compared one by one, with numbers compared numerically, numbers lower than text, text compared in ASCII order, and the shorter list lower when everything else is equal.
- **Build metadata:** it is ignored, so `1.0.0+a` equals `1.0.0`.
- **Result values:** the result is negative, 0 or positive.

**What the tests cover:** the spec's own ordering chain (`1.0.0-alpha` up to `1.0.0`), numeric vs text pre-release parts, 20-digit numbers, build metadata, and about 25 invalid strings checked on both arguments.
