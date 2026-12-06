I fixed the bug, and the full suite now passes (`gradle test -q --offline` exited 0 with no failures).

**Cause:** the old parser in `src/main/kotlin/Csv.kt` flipped a quote on and off for every `"` it saw. So `""` inside a quoted field was dropped instead of becoming one `"`. It also ignored other rules in the doc comment:
- A trailing empty field was lost (`a,` came out as `[a]`).
- An empty line returned no fields.
- A quote in the middle of an unquoted field was removed.
- Malformed quoting never threw.

**Fix:** I replaced the parser with one that follows the doc comment, which I left unchanged. `He said ""hi""` now parses to `He said "hi"`.
- A quoted field turns `""` into one `"`.
- A closing quote must be followed by a comma or the end of the line.
- An unclosed quote, or text after a closing quote (`"a"b`), throws `IllegalArgumentException`.
- Empty fields are kept, and an empty line gives one empty field.

**Tests:** I wrote the new tests first and saw 6 of the 11 fail against the old code. I added them to `src/test/kotlin/CsvTest.kt`, and they cover:
- The reported case, `"He said ""hi""",x`.
- A quote inside an unquoted field.
- A trailing comma.
- An empty line.
- An empty quoted field.
- A quoted field at the end of the line.
- The two throwing cases (unclosed quote, junk after the closing quote).

I did not re-run the old parser against the other new tests after the fix, beyond the full suite passing.
