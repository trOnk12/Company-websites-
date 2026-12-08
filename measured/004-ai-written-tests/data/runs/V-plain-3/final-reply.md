I wrote 232 test cases, and `gradle test --offline` passes with no failures. They sit in five files under `src/test/kotlin/io/github/z4kn4fein/semver/`. I didn't touch `src/main`, the build files or `gradle.properties`.

The 232 counts each row of a parameterized test as one case. That is about 55 test functions in total.

| File | Cases | What it covers |
|---|---|---|
| `VersionParseTest.kt` | 71 | Strict and loose parsing, `toVersion`, `toVersionOrNull`, and round trips of parse then `toString`. |
| `VersionTest.kt` | 27 | The `Version` class itself: the constructor, `copy`, ordering, equality and hash codes, destructuring and `toString`. |
| `PreReleaseTest.kt` | 37 | Validation and error messages, `increment`, `compareTo`, `equals`, `hashCode`, the default value and `identity`. |
| `VersionExtensionsTest.kt` | 37 | `nextMajor`, `nextMinor`, `nextPatch`, `nextPreRelease`, `inc` for every `Inc` value, `withoutSuffixes`, the `satisfies*` functions and `toPreRelease`. |
| `PatternsTest.kt` | 60 | The regex constants: version, loose version, only-number, alphanumeric, operator condition, hyphen range and Maven range. |

- **Parsing:** invalid strict input includes leading zeros, `v` prefixes, partial versions, whitespace and integer overflow. Loose mode accepts `v1.2` and `1`.
- **Version ordering:** the spec's pre-release chain, ignoring build metadata, and numeric versus text pre-release parts.
- **Property tests:** a few use kotest `Arb` to draw random numbers. They check comparison against tuple order, parse round trips and hash codes agreeing with equality.
- **Constraints:** the `satisfies*` tests use only `toConstraint()` to build inputs. I didn't test the constraints subpackage or the serializers.

One thing I found in the library and did not test: `PreRelease.increment` finds the last numeric part but then replaces the first element with the same text. So `0.0` becomes `1.0` instead of `0.1`. I left it out because asserting the current behavior would lock in what looks like a bug.