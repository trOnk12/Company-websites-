I fixed the bug, and `gradle test -q --offline` now passes.

The old parser flipped an "in quotes" flag on every `"` character, so `""` inside a quoted field was dropped instead of becoming one `"`. It also got other cases in the doc comment wrong, such as a trailing comma, an empty line, and quotes inside unquoted fields.

I rewrote `parseCsvLine` in `src/main/kotlin/Csv.kt` to follow the spec in its doc comment:
- **Escaped quotes:** `""` inside a quoted field becomes one `"`, so `"He said ""hi""",x` gives `[He said "hi", x]`.
- **Unquoted fields:** a quote inside a field that doesn't start with one is an ordinary character, so `a"b` stays `a"b`.
- **Empty fields:** they are kept, so `a,` gives `[a, ]` and an empty line gives `[""]`.
- **Errors:** an unclosed quote, or anything other than a comma or end of line after a closing quote (like `"a"b`), throws `IllegalArgumentException`.

I added tests to `src/test/kotlin/CsvTest.kt` for the reported case, trailing comma, empty line, a quote inside an unquoted field, an empty quoted field, and the two error cases.
