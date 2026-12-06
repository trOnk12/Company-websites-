I fixed the quote bug: `"He said ""hi""",x` now parses to [He said "hi", x]. The full suite passes with `gradle test -q --offline`: 11 tests, no failures.

The old parser flipped an in-quotes flag on every `"` character, so `""` inside a quoted field was dropped instead of becoming one quote. It also broke other rules in the doc comment. For example, it dropped a trailing empty field, so `a,` gave [a] instead of [a, ""]. Unquoted fields containing a quote were also mangled. And malformed lines never threw.

What I did, test first:
1. **Tests:** I added 8 tests to `src/test/kotlin/CsvTest.kt`, one for each rule in the doc comment. They are the reported case, a field that is only an escaped quote, a quote inside an unquoted field, a trailing comma, an empty line, an empty quoted field, an unclosed quote, and text after a closing quote. 7 of the 11 failed before the fix.
2. **Fix:** I rewrote `parseCsvLine` in `src/main/kotlin/Csv.kt` as a field-by-field scanner that follows the doc comment. It throws `IllegalArgumentException` for an unclosed quote or text after a closing quote. I left the doc comment unchanged.
