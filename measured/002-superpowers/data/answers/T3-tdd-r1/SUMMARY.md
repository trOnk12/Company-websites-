I fixed the quote bug: `"He said ""hi""",x` now parses to [He said "hi", x]. The full suite passes (`gradle test -q --offline` printed no failures).

I wrote the failing tests first. I added 7 tests to `src/test/kotlin/CsvTest.kt`: the reported case plus the other rules in the doc comment. The doc comment is the spec we agreed with the data team. Six of the seven failed against the old code, and only the unquoted-field quote test passed.

The old parser was wrong in more places than the one in the report, so I rewrote `parseCsvLine` in `src/main/kotlin/Csv.kt` as a character-by-character scanner that follows the doc comment. The comment itself is unchanged. These are the other places it differed from the spec:
- **Trailing empty field:** "a," now gives [a, ], and an empty line gives one empty field.
- **Quoted empty field:** `"",b` now gives ["", "b"].
- **Bad quoting:** an unclosed quote, or text after a closing quote such as `"a"b`, now throws `IllegalArgumentException`.

A quote inside an unquoted field is kept as an ordinary character, so `a"b` stays `a"b`.
