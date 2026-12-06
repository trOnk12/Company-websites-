Fixed. `parseCsvLine` in src/main/kotlin/Csv.kt now turns `"He said ""hi""",x` into [He said "hi", x]. The full suite passes (`gradle test -q --offline`, no failures).

The old parser flipped an in-quotes flag on every quote character. That dropped `""` pairs and treated a quote inside an unquoted field as a delimiter. I replaced it with a field-by-field parser that follows the doc comment:
- **Quoted fields:** `""` becomes one `"`, and commas inside the quotes stay part of the field.
- **Quotes in unquoted fields:** they stay as ordinary characters, so `a"b` is the field `a"b`.
- **Empty fields:** these are kept, including a trailing one (`"a,"` gives [a, ]) and an empty line (one empty field).
- **Errors:** an unclosed quote, or text after a closing quote that isn't a comma or the end of the line (`"a"b`), throws `IllegalArgumentException`.

The old code dropped a trailing empty field and returned an empty list for an empty line, so I fixed those too. The doc comment says they should behave differently.

I followed the TDD skill. I wrote the failing tests first and saw 6 of 10 fail, then rewrote the parser until all passed. The new tests in src/test/kotlin/CsvTest.kt cover:
- the reported bug (escaped quotes)
- a quote inside an unquoted field
- a trailing empty field
- an empty line
- an empty quoted field
- the two error cases
