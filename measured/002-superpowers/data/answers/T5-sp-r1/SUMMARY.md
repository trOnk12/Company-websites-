I added `nextRun(expression: String, after: LocalDateTime): LocalDateTime` as a top-level function in `src/main/kotlin/Cron.kt`, and `gradle test -q --offline` passes. I did not read or follow any of the Superpowers skill files. I went straight to implementing and testing.

- **Fields:** it accepts `*`, a number, a range `a-b`, comma lists, and a step `/n` after `*` or a range. Day of week 0 and 7 both mean Sunday.
- **Day-of-month and day-of-week:** it follows Vixie cron. If either field starts with `*` (including `*/2`), both must match. Otherwise a day matches if either field matches.
- **Result:** it returns the first matching minute strictly after `after`, with seconds and nanoseconds set to 0.
- **Invalid input:** it throws `IllegalArgumentException` for the wrong number of fields (including double spaces), out-of-range values, descending ranges, zero steps, empty items, non-numeric text, and a step on a plain number such as `5/2`.
- **Never-matching expressions:** it searches day by day for up to 400 years and throws `IllegalArgumentException` if nothing matches, so `0 0 31 2 *` and `0 0 31 4 *` are rejected. The 400-year window also covers rare valid cases like Feb 29 falling on a Monday.
- **Tests:** I added `src/test/kotlin/CronTest.kt`, covering steps, lists, ranges, year rollover, Sunday as 0 and 7, the day-of-month/day-of-week combination, Feb 29, invalid expressions and never-matching ones.
