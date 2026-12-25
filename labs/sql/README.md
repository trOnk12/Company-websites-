# SQL inside a lesson

Fence a self-contained example with `sql run` in a course puzzle. The page shows the SQL even without scripts. Running it starts a fresh SQLite database in a dedicated worker. The offline vault includes the same SQL as an ordinary code block. Examples that depend on concurrent PostgreSQL sessions use the native PostgreSQL lab instead.

The worker loads the unmodified single-file WebAssembly distribution of sql.js 1.17.0 only after a learner presses Run SQL. To reproduce the vendored files, unpack the npm package `sql.js@1.17.0` and copy `dist/sql-wasm-inline.js` , `LICENSE` and `AUTHORS`. The browser needs no external service or database credentials.

For ordered feeds, start with the [million-row plan lab](bookmark-feed-plan.md),
then compare [read/write bursts and index costs on permanent PostgreSQL tables](bookmark-feed-mixed.md).

## Compare a report on a phone and on two connections

Open [partial refunds](https://pachulski.dev/course/backend-ops/chapter-build-a-sql-report-that-survives-awkward-data.html#lesson-4).
Choose a query, predict the rows and run it. Change the grouping, then give back another 50 cents.
For a separate failure with correct grouping, [change a ticket price between two reads](report-snapshot.md).

A practice lesson may define `sqlVariants` alongside `sql` in its course's topics file. Each label maps to a list of pairs. Each pair supplies the exact old and new text. The builder starts each variant from the lesson query, applies the edits in order and rejects missing or ambiguous matches. The browser keeps edits for each version until reload. The offline chapter contains each full query. Keep the written exercise sufficient to reproduce the changes by hand, and compare the results with `python3 scripts/check-report-sql.py` and `npx playwright test tests/report-sql.test.js`.
