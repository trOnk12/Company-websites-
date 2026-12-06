I added `nextRun(expression: String, after: LocalDateTime): LocalDateTime` in `src/main/kotlin/Cron.kt`, and the full suite passes. The last `gradle test -q --offline` run printed no errors or failures.

I wrote the tests first in `src/test/kotlin/CronTest.kt` and saw them fail (the build failed because `nextRun` didn't exist), then wrote the code.

**What the tests cover:**
- A result strictly after the input, with seconds and nanoseconds dropped.
- `*`, numbers, ranges, lists, and steps (`*/15`, `8-18/5`).
- Rollover into the next year, and a Feb 29 job.
- Day of week 0 and 7 both meaning Sunday, including ranges like `5-7`.
- Day-of-month and day-of-week combining.
- Expressions that can never match (Feb 30, Feb 31, Apr 31), which throw.
- About 30 malformed expressions, which throw.

**How it behaves:**
- **Day-of-month and day-of-week:** If both fields are restricted, a day matches when either one matches. If either field starts with `*` (including `*/2`), both must match. This is how Vixie cron does it.
- **Invalid input:** It throws `IllegalArgumentException` for:
  - the wrong number of fields, or extra or leading/trailing spaces
  - out-of-range values
  - reversed ranges
  - a step of 0
  - a step on a plain number such as `5/2`
  - empty list items
  - names such as `JAN` or `@daily`
- **Impossible schedules:** It searches day by day for up to 9 years. That is long enough for a Feb 29 job across century years that aren't leap years. If nothing matches in that window, it throws.

**Decision for you:** `*/60 * * * *` is accepted and only matches minute 0. Cron implementations disagree on whether a step larger than the range is an error, so I didn't reject it. I took the `*/60` case out of the test list.
