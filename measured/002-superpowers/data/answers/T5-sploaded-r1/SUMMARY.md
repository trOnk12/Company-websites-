I added `nextRun(expression, after)` in `src/main/kotlin/Cron.kt`, and the full suite now passes (`gradle test -q --offline`, exit 0, 22 tests). I wrote the tests first in `src/test/kotlin/CronTest.kt` and watched all 22 fail against a `TODO()` stub before implementing.

- **Parsing:** it accepts exactly 5 fields separated by single spaces. Each field takes `*`, a number, a range `a-b`, a comma list of those, and a step `/n` after `*` or a range. Anything else throws `IllegalArgumentException`: empty items, out-of-range values, `a>b`, step 0, a step after a bare number, non-digits, and `@daily` or `JAN`.
- **Day of week:** 7 is treated as Sunday, so `5-7` means Friday, Saturday and Sunday.
- **Day-of-month and day-of-week:** I followed Vixie cron. If either of those two fields begins with `*` (including `*/2`), both must match. If neither does, a day matches when either one does.
- **Result:** it returns the first matching minute strictly after `after`, with seconds and nanoseconds set to 0.
- **Impossible expressions:** it searches day by day for up to 400 years, which covers the leap-year and weekday cycles. If nothing matches in that window it throws, so `0 0 31 2 *` fails and `0 0 29 2 *` correctly lands on the next leap day.

I treated `*,5` as valid, since a list of `*` and a number fits the syntax you described.


