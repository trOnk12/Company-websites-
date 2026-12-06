I fixed the quote bug in `src/main/kotlin/Csv.kt`. `He said ""hi"",x` now parses to [He said "hi", x]. The full test suite now passes (`gradle test -q --offline`, no failures).

The old parser flipped an in-quotes flag on every `"`, so `""` collapsed to nothing. It also broke other rules in the doc comment: `a"b` lost its quote, `a,` lost its trailing empty field, an empty line returned no fields, and unclosed quotes or text after a closing quote never threw an error. I rewrote `parseCsvLine` as a small field-by-field parser that follows the doc comment, which I left unchanged.

Following the test-driven-development skill, I added 8 tests to `src/test/kotlin/CsvTest.kt` before touching the parser, and 7 of the 11 tests failed. The new tests cover:
- the reported escaped-quote case
- a field that is only an escaped quote
- an empty quoted field
- a trailing empty field
- an empty line
- a quote inside an unquoted field
- an unclosed quote (throws `IllegalArgumentException`)
- text after a closing quote (throws `IllegalArgumentException`)
