# PostgreSQL query cancellation and connection reuse

Follow the [prediction and commands in lesson 18](https://pachulski.dev/course/system-design/18-waiter-deadlines.html#go-deeper-when-is-the-postgresql-connection-reusable).
The [drill](postgres_cancel.py) opens three connections over TCP. The first
holds a transaction-level advisory lock. The worker runs a small query
that waits for the lock. The observer sees the worker waiting in
`pg_stat_activity` and independently reads east during that wait.

On 15 December 2026, five runs of each variant passed on PostgreSQL 17.6,
Python 3.12.16 and Psycopg 3.2.13 with libpq 17.6.

| What the drill observes | Reuse before rollback | Rollback before reuse |
|---|---|---|
| Old query | `57014` before the safety timeout | `57014` before the safety timeout |
| Old connection after the query | Idle in an aborted transaction | Idle in an aborted transaction |
| First attempt at the new query | `25P02` | Returns west |
| Successful read | Returns west after rollback | Returns west on the first attempt |
| PostgreSQL process ID | Same before and after | Same before and after |

The worker's transaction has a 15-second statement timeout as a fallback.
The drill confirms the lock wait before sending the cancel request and requires
the cancelled query to finish before that fallback could have fired. No
application tables or persistent data are created. The drill uses a lock to
control the order of events. It does not exercise a pool, an HTTP deadline
propagating end to end, or cancellation races under sustained traffic.

- [PostgreSQL 17 protocol](https://www.postgresql.org/docs/17/protocol-flow.html#PROTOCOL-FLOW-CANCELING-REQUESTS) explains why a cancellation request does not report whether it succeeded.
- [PostgreSQL 17 activity view](https://www.postgresql.org/docs/17/monitoring-stats.html#MONITORING-PG-STAT-ACTIVITY-VIEW) documents states and wait events.
- [PostgreSQL 17 error codes](https://www.postgresql.org/docs/17/errcodes-appendix.html) distinguishes query cancellation from an already failed transaction.
- [Psycopg connections](https://www.psycopg.org/psycopg3/docs/api/connections.html#psycopg.Connection.cancel_safe) documents the cancellation call.
- The [*Site Reliability Engineering* chapter on cascading failures](https://sre.google/sre-book/addressing-cascading-failures/) motivates tracking work that outlives a caller's deadline. This drill follows one such cancellation to the database and back.
