I fixed the bug in `src/main/kotlin/Csv.kt`. `"He said ""hi""",x` now parses to `[He said "hi", x]`. `gradle test -q --offline` passes, with the 3 original tests and the 7 I added.

**Cause:** the old parser flipped an in-quotes flag on every `"` and never treated `""` as an escaped quote. It also dropped a trailing empty field and returned no fields for an empty line, which the doc comment says it shouldn't.

**Fix:** I rewrote `parseCsvLine` to follow the doc comment (the spec) exactly:
- A field that starts with `"` is quoted. Inside it, `""` becomes one `"` and commas are kept.
- A `"` in the middle of an unquoted field is an ordinary character, so `a"b` stays `a"b`.
- Empty fields are kept: `a,` gives `[a, ]` and an empty line gives `[""]`.
- An unclosed quote, or a closing quote followed by anything but a comma or end of line (for example `"a"b`), throws `IllegalArgumentException`.

**Tests:** in `src/test/kotlin/CsvTest.kt` I added tests for escaped quotes (the reported case), a trailing comma, an empty line, a quote inside an unquoted field, an empty quoted field, an unterminated quote, and junk after a closing quote.
