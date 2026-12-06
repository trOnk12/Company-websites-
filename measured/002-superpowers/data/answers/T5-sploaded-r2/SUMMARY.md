I added `nextRun(expression: String, after: LocalDateTime): LocalDateTime` as a top-level function in `src/main/kotlin/Cron.kt`, with the signature you gave. `gradle test -q --offline` passes: 25 tests, 0 failures. I wrote the tests first in `src/test/kotlin/CronTest.kt`. The first run failed to compile because `nextRun` didn't exist, which is the only "red" I watched. I didn't watch individual tests fail one by one.

- **Syntax:** `*`, numbers, ranges `a-b`, comma lists, and steps after `*` or after a range (`*/15`, `8-18/5`). Day of week accepts 0-7, and 7 counts as Sunday, including inside ranges like `5-7`.
- **Day-of-month and day-of-week:** these follow Vixie cron.
  - If both fields are restricted (neither starts with `*`), a day matches when either one matches.
  - If either field starts with `*`, including `*/2`, both must match.
- **Result:** the first matching minute strictly after `after`, with seconds and nanoseconds set to 0.
- **Invalid input:** `IllegalArgumentException` for anything malformed. That covers a wrong field count or spacing, out-of-range values, reversed ranges, a zero step, a step on a plain number, empty list items, names like `JAN` or `MON`, and `@daily`.
- **Never-matching expressions:** `0 0 31 2 *` and `0 0 31 4,6,9,11 *` throw. The function searches day by day for up to 100 years and throws if nothing matches. That window covers Feb 29 cases, including the 2096 to 2104 gap.

The `0 0 30 2 1` case (Feb 30 or any Monday) is valid and fires on Mondays, because the two fields are ORed.
