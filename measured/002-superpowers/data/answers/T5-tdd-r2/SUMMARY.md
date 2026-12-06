I added `nextRun(expression, after)` in `src/main/kotlin/Cron.kt` with the exact signature you gave, and all 12 tests pass (`gradle test -q --offline`: 12 run, 0 failures).

I wrote `src/test/kotlin/CronTest.kt` first and ran it. It failed to compile because `nextRun` didn't exist yet. I then wrote the implementation and ran the whole suite.

- **Parsing:** The expression must be exactly 5 fields separated by single spaces. Each field accepts `*`, a number, a range `a-b`, lists of these, and a step `/n` after `*` or a range. It throws `IllegalArgumentException` for anything else. That includes out-of-range values, reversed ranges, a step of 0, empty list items, a step on a bare number (`5/2`), month and day names, and `@daily`.
- **Day of week:** 0 and 7 both mean Sunday, and ranges like `5-7` and `1-7/2` work.
- **Day of month and day of week:** This follows Vixie cron. If either field starts with `*` (including `*/2`), both must match. If neither does, a day matches when either one does. For example, `0 0 15 * 1` runs on the 15th and on every Monday.
- **Result:** It returns the first matching minute strictly after `after`, with seconds and nanoseconds set to 0.
- **Expressions that can never match:** It searches day by day for up to 9 years, which is longer than the 8-year gap around a skipped leap year. A Feb 29 expression is found, including across 2096 to 2104. `0 0 31 2 *` and `0 0 31 4 *` throw.
- **Edge case:** `0 0 31 2 1` is valid and runs on Mondays in February, because day of month and day of week are combined with "either" when both are restricted. A test covers this.
