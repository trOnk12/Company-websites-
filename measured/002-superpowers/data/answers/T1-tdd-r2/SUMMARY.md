I added `fun compareVersions(a: String, b: String): Int` in `src/main/kotlin/SemVer.kt`, and the full test suite passes (7 tests, 0 failures, via `gradle test -q --offline`).

I followed your CLAUDE.md and wrote `src/test/kotlin/SemVerTest.kt` first. It failed to compile because `compareVersions` didn't exist yet. I then wrote the function and reran everything.

- **Precedence:** it compares major, minor and patch as numbers, and a version without a pre-release ranks above the same version with one. Pre-release identifiers are compared one by one:
  - Numeric identifiers compare as numbers.
  - A numeric identifier ranks below an alphanumeric one.
  - Alphanumeric identifiers compare in ASCII order.
  - If all shared identifiers are equal, the version with more identifiers ranks higher.
- **Build metadata:** it is checked for validity but ignored when comparing.
- **Huge numbers:** numeric parts are compared as digit strings (length first, then text), so very large values can't overflow.
- **Invalid input:** `IllegalArgumentException` is thrown for either argument. Cases covered include leading zeros, empty identifiers, missing or extra parts, a `v` prefix, whitespace or a trailing newline, non-ASCII characters (including non-ASCII digits), and an empty `-` or `+` suffix. I parse by hand rather than with a regex, so a trailing newline can't slip through.
- **Tests:** they cover the ordering chain from section 11 of the spec, build metadata, edge cases and a list of about 30 invalid strings, each checked in both argument positions.
