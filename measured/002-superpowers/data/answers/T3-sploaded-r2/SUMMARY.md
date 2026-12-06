I fixed the quote bug in `src/main/kotlin/Csv.kt`, and `gradle test -q --offline` now passes with no failures. That run covers all 11 tests: the 3 existing ones and 8 new ones.

**Cause:** the old parser flipped a quoted/unquoted flag on every `"` and never handled `""`. So `"He said ""hi""",x` lost its inner quotes. The same parser also broke other rules in the doc comment, which is the agreed spec:
- A quote inside an unquoted field (`a"b`) was dropped instead of kept.
- A trailing comma (`a,`) lost its empty field.
- An empty line gave `[]` instead of one empty field.
- An unclosed quote, or text after a closing quote (`"a"b`), did not throw `IllegalArgumentException`.

**Fix:** I rewrote `parseCsvLine` as a small position-based parser that follows the spec.
- Inside a quoted field, `""` becomes one `"`.
- The closing quote must be followed by a comma or the end of the line.
- Unclosed quotes and text after a closing quote throw `IllegalArgumentException`.

**Tests:** I added them to `src/test/kotlin/CsvTest.kt` before changing the parser. Before the fix, 7 of the 11 tests failed. They cover:
- the reported case, `He said "hi"`
- an ordinary quote in an unquoted field
- a trailing comma
- an empty line
- a quoted empty field
- a field that is a single `"`
- both error cases

I did not run the red-to-green check on each test separately. The failing count came from one run before the rewrite.
