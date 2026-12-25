# When cancelling SQL does not free a connection

Follow [the overload practice lesson](https://pachulski.dev/course/system-design/chapter-choosing-boundaries-that-hold-during-overload.html#lesson-4). The experiment uses PostgreSQL over TCP and an actual Psycopg connection pool, not a model of a queue.

## Before running: predict the next row

A small search service has exactly two open database connections in its pool. A and B have borrowed both to read west. Another database session holds a lock that prevents those reads from finishing. C and D only want east, which needs no such lock, but both must first borrow a connection.

| Moment | A's database connection | Free connections in the pool | New readers waiting |
| --- | --- | --- | --- |
| A and B are blocked | Executing SQL, waiting for a lock | 0 | 2 |
| A's old query receives cancellation | ? | ? | ? |
| A's transaction is rolled back | ? | ? | ? |
| A's connection is returned | ? | ? | ? |

A transaction is the group of database commands that finish together; a rollback abandons an unfinished transaction. A **lease** here means exclusive temporary use of one pooled connection. Cancelling a command, rolling back its transaction and ending the lease are three separate operations. In this experiment, B remains blocked throughout both newcomers' attempts.

**Predict:** Can a new request time out even if PostgreSQL has already rolled back A's transaction? What would distinguish a database lock wait from waiting outside the database for a connection?

## Run it

Use Python 3.10+ and a **disposable** PostgreSQL database you administer. The lab creates no persistent application data and uses randomly chosen transaction-scoped advisory locks (explicit locks keyed by an integer). It needs four database sessions: two pooled, one lock holder, one observer. Do not point deliberate failure experiments at production. Use your normal local credential mechanism; avoid embedding a password in the command or shell history.

Save [pool_cancel.py](pool_cancel.py) locally. Install the tested driver versions in an isolated virtual environment:

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install 'psycopg[binary]==3.2.13' 'psycopg_pool==3.2.6'
export LAB_DSN='host=127.0.0.1 dbname=course_lab user=course_lab'
python pool_cancel.py "$LAB_DSN"
```

Replace the database and user in the example with your disposable instance's settings. A local TCP host is required. The baseline uses three rounds on the same pair of pooled connections. The program fails explicitly if the expected states, queue accounting, responses or original session IDs do not match.

## Reproduce the failure

```sh
python pool_cancel.py "$LAB_DSN" --rounds 2 --mutate retain-lease
```

The mutant still cancels A and rolls back its transaction; it deliberately withholds A's connection until the new readers exhaust their five-second acquisition budget. It then cleans up, probes both original sessions, and exits nonzero with `ACCEPTANCE FAILED`. That failure is the expected result of this mutation. A missing dependency or inability to observe a lock is *not* the expected failure.

### Read the evidence, not just the stopwatch

1. PostgreSQL's `pg_stat_activity` reports both old sessions as active, with `Lock / advisory`. `pg_blocking_pids` confirms a blocker for each.
2. The pool reports zero available connections and two waiters. The new readers have not yet borrowed a session, so their SQL has not started.
3. The cancellation call sends a request; the old query must separately end with SQLSTATE `57014` (`query_canceled`). A's session now reports `idle in transaction (aborted)`. It is still checked out.
4. Rolling back makes A's session idle. The pool still reports two waiting readers because its client has not returned the connection.
5. The repaired program calls `pool.putconn(a)` only after the old query has ended and rollback is complete. Both readers acquire A's original session, execute a separate east query, and return it. B remains blocked. In the mutant, both readers get `PoolTimeout`, never execute SQL and increase the pool's acquisition error count by two.
6. After cancelling and returning B too, borrow both connections simultaneously and verify their original process IDs and successful queries. One successful probe alone could hide a leaked second connection.

The independent observer can read east while the application pool is full. That proves a separate database session can answer this simple query; it does not prove that the database as a whole is healthy.

The acquisition interval spans the call to borrow until it succeeds or times out. The query interval spans acquisition through receipt of the SELECT result, measured at the client; it includes driver and network time and is not pure server execution time. For a timeout the query interval is **not started**, not zero milliseconds. The five-second limit is for borrowing, not an end-to-end HTTP deadline. The 20-second SQL statement timeout is only a safety fallback.

## Repair the actual lifecycle

The failing schedule withholds the lease after rollback. Remove that hold. In normal service code, prefer a scoped pool checkout:

```python
with pool.connection(timeout=remaining_acquire_seconds) as conn:
    value = conn.execute("SELECT 'east'").fetchone()[0]
```

The pool context commits on success or rolls back on error and returns the connection. For cancellation, coordinate the cancellation request with the task that owns the connection: that task must finish handling the old command and leave its checkout scope before another request can use it. Do not let a caller whose deadline expired independently return a connection that an old task may still be using. The lab uses explicit get/put operations only to let you inspect the intermediate states.

## Transfer

Change the number of waiting readers without growing the pool:

```sh
python pool_cancel.py "$LAB_DSN" --rounds 2 --newcomers 4
python pool_cancel.py "$LAB_DSN" --rounds 1 --newcomers 4 --mutate retain-lease
```

Before running, predict how many sessions are available immediately after rollback, how many new requests execute SQL, and which original session IDs they use. Then explain why adding pool capacity could hide a missing return without repairing it. The repaired case is only a small, controlled burst; a larger workload may exhaust its budget despite correct cleanup.

## Recorded run · 25 December 2026

[Full captured evidence](pool-cancel-evidence.txt) includes the observed backend IDs, blocking IDs, pool counts, cancelled SQLSTATEs and final recovery probes. Tested with PostgreSQL 17.6, Python 3.12.16, Psycopg 3.2.13 and psycopg_pool 3.2.6. Each variant reused its two pooled sessions across rounds.

| Variant | Rounds / readers per round | Successful reads | Acquisition timeouts | Client acquisition interval | Client query interval |
| --- | ---: | ---: | ---: | ---: | ---: |
| Return after rollback | 3 / 2 | 6 | 0 | 10.1–16.3 ms | 0.6–2.4 ms |
| Return, larger burst | 2 / 4 | 8 | 0 | 13.8–20.3 ms | 0.2–3.8 ms |
| Retain after rollback | 2 / 2 | 0 | 4 | 5000.4–5004.9 ms | Not started |
| Retain, larger burst | 1 / 4 | 0 | 4 | 5000.1–5030.6 ms | Not started |

In all eight rounds, the two old sessions were observed waiting for locks, then cancelled with SQLSTATE 57014. After rollback of A, the pool still reported zero available connections and all newcomers waiting. Both original sessions were usable again at the end of every round. The repaired 14 reads used A's original session, and all eight deliberately starved reads failed before sending SQL. Both mutant commands exited 1 after the recovery checks. These timings describe one controlled sample, not a latency target for other machines.

## Sources and scope

- [Psycopg pool API](https://www.psycopg.org/psycopg3/docs/api/pool.html): a borrow without the corresponding return depletes a pool; `connection()` applies transaction context behavior.
- [Psycopg pool behavior and statistics](https://www.psycopg.org/psycopg3/docs/advanced/pool.html): the current waiting-request count and acquisition errors describe different aspects of the pool.
- [PostgreSQL 17: monitoring statistics](https://www.postgresql.org/docs/17/monitoring-stats.html): backend activity and wait events distinguish a query waiting for a lock from an idle or failed transaction.
- [PostgreSQL 17 error codes](https://www.postgresql.org/docs/17/errcodes-appendix.html): SQLSTATE 57014 denotes cancellation.

These are deliberately controlled, local TCP bursts, not a benchmark of server capacity. The next acceptance step is a real HTTP service with independent client deadlines, cancellation propagation across the driver, representative arrival rates, and repeated traces correlated to database activity. Network failure while sending a cancellation and races during cleanup remain untested.
