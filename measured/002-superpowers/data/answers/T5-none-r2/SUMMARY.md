I added `nextRun(expression: String, after: LocalDateTime): LocalDateTime` in `src/main/kotlin/Cron.kt` with the exact signature you gave. The 13 tests I wrote in `src/test/kotlin/CronTest.kt` pass with `gradle test -q --offline`.

- **Parsing:** the expression must have exactly 5 fields separated by single spaces. Each field accepts `*`, a number, a range `a-b`, and comma lists of these. A `/n` step is only allowed after `*` or a range. Out-of-range values, reversed ranges like `5-1`, a step of 0, empty list items, names like `JAN` and `@daily` all throw IllegalArgumentException.
- **Day of week:** both 0 and 7 mean Sunday. `*/2` in that field gives Sunday, Tuesday, Thursday and Saturday, as in Vixie cron.
- **Day-of-month vs day-of-week:** as in Vixie cron, if either field starts with `*` (including `*/2`), both must match. If neither does, a day matches when either one does. For example, `0 0 15 * 5` runs on the 15th and on every Friday.
- **Result:** the first matching minute strictly after `after`, with seconds and nanoseconds zeroed.
- **Never-matching expressions:** it searches day by day for up to 401 years, which covers the 400-year calendar cycle. If nothing matches in that span it throws IllegalArgumentException, for example `0 0 31 2 *` or `0 0 31 4 *`. Feb 29 works and is found in the next leap year.

The never-match check happens inside `nextRun`, not at parse time, so a hopeless expression costs a scan of up to about 146,000 days before it throws.
