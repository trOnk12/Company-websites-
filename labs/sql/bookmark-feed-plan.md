# Bookmark feed plan evidence

The [course lesson](https://pachulski.dev/course/backend-ops/chapter-reading-production-evidence.html#lesson-4)
asks for a prediction before running [the SQL lab](bookmark-feed-plan.sql).
Use a disposable PostgreSQL 17 database and connect with `psql`:

```sh
psql -X -v ON_ERROR_STOP=1 -d YOUR_LAB_DATABASE -f bookmark-feed-plan.sql
```

Replace `YOUR_LAB_DATABASE` with the database name. Add `-v show_plans=1`
to print the complete JSON plans. The script creates and indexes temporary
data within one transaction and finishes with a rollback.

On 14 December 2026, the final fixture passed three runs on PostgreSQL 17.6
(x86-64 Linux, `psql` 17.12). The one-million-row fixture assigns all
10,000 older bookmarks to owner 99 and all 990,000 newer ones to owner 1.
The output below preserves the actual ranges across the three runs.

| Query and available index | Chosen index | Returned | Removed by filter | Local block accesses | Execution time (ms) |
|---|---|---:|---:|---:|---:|
| Owner 1, time-first index | `feed_recent` | 20 | 0 | 4 | 0.028–2.669 |
| Owner 99, time-first index | `feed_recent` | 20 | 990,000 | 12,047 | 191.269–288.759 |
| Owner 99, both indexes | `feed_owner_recent` | 20 | 0 | 4 | 0.030–0.060 |
| All owners, both indexes | `feed_recent` | 20 | 0 | 4 | 0.031–0.059 |

The fixture checks the exact IDs and order, including tied timestamps. Its
64-block budget is enforced for the repaired lookup. The 20 ms example
budget is reported for each instrumented execution. It excludes planning
and network time. Local block accesses include cache hits and repeated
visits, so they cannot be read as a count of physical disk operations.

For approval on a production workload, keep the same output invariant and
measure on a permanent table with the actual mix of users and time ranges.
Include concurrent traffic, steady-state latency and the storage and write
cost of maintaining both indexes.

- [PostgreSQL 17, Indexes and ORDER BY](https://www.postgresql.org/docs/17/indexes-ordering.html) explains why an ordered index can supply the matching prefix for `ORDER BY` and `LIMIT`.
- [PostgreSQL 17, Multicolumn indexes](https://www.postgresql.org/docs/17/indexes-multicolumn.html) describes how equality on leading B-tree columns limits the scanned range.
- [PostgreSQL 17, Using EXPLAIN](https://www.postgresql.org/docs/17/using-explain.html) distinguishes an index condition, a filter, and actual executor measurements.
- [“Querying Top-N Rows”](https://use-the-index-luke.com/sql/partial-results/top-n-queries) by Markus Winand, author of *SQL Performance Explained*, inspired the test of early stopping under an ordered index. The lab changes the location of matches within the order.

Continue with the [permanent-table mixed workload](bookmark-feed-mixed.md) to
compare three index layouts, concurrent result correctness, index space and WAL.
