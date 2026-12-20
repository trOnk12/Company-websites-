---
title: Is the database slow, or is the request waiting to reach it?
short: Is the database slow, or is the request waiting to reach it?
summary: Split one 950 ms request into connection wait, query execution and response work before choosing a repair.
takeaway: Measure when the request obtains a database connection and when its query finishes. The same total latency can hide a pool wait or a slow database operation.
---

## The problem

At 12:00:00.000 the service begins handling `GET /lots/west`. It needs a database connection before it can read the result.

The service keeps a **connection pool**: a small collection of open database connections that requests borrow and return. This request asks the pool immediately, but every connection is already borrowed.

A request ID ties four measurements to this one request. Without it, a busy service could pair one caller’s arrival with another caller’s reply. The service records all four moments on the same clock.

| Moment | Time from request start |
| --- | ---: |
| Request arrived and asked for a connection | 0 ms |
| Pool supplied a connection | 920 ms |
| Database query finished | 932 ms |
| Service sent the reply | 950 ms |

The complete request took 950 ms. A teammate proposes making the query instant. What is the greatest improvement that change could make to this trace?

## See it

Stop after step 2. The query has not started during the first 920 ms. Use the four moments above to predict how much time an instant query could remove.

```diagram diagnosis
```

## The building block

Do not label the complete 950 ms interval “database time.” Subtract adjacent moments:

```text
connection wait = 920 - 0   = 920 ms
query execution = 932 - 920 =  12 ms
response work   = 950 - 932 =  18 ms
total           = 950 - 0   = 950 ms
```

The request spent 920 ms inside the application waiting to borrow a connection. No database query from this request was running during that interval. Making its later query instant can remove at most 12 ms while the other intervals stay fixed. The resulting request would still take 938 ms.

A **trace** is the saved sequence of timed work for one request. **Latency** is the elapsed time between a request starting and its result becoming available. The useful boundary here is not “before database” versus “after database.” It is:

1. asked the pool;
2. acquired a connection;
3. finished the query;
4. sent the reply.

### The same total can have another cause

Request B also finishes in 950 ms, but it acquires a connection after 2 ms and finishes its query at 932 ms:

| Request | Connection wait | Query execution | Response work | Total |
| --- | ---: | ---: | ---: | ---: |
| A | 920 ms | 12 ms | 18 ms | 950 ms |
| B | 2 ms | 930 ms | 18 ms | 950 ms |

Query tuning can materially improve B. It cannot materially improve A unless it also changes how long other requests hold connections. One latency number does not identify the mechanism.

The checkout-lane analogy is literal enough to help: time waiting for a free till is different from time the cashier spends scanning your basket. A faster scanner does not remove a queue caused by every till being occupied.

## Reproduce both failures

The [complete Python fixture](https://pachulski.dev/labs/latency/trace.py) uses one real SQLite connection in a one-place pool. Its query calls a controlled SQLite function so the test can separately hold the connection before acquisition or hold the query after acquisition.

```sh
python3 labs/latency/trace.py
```

It prints:

```text
pool_wait before_release acquired=no available=0
pool_wait after_release wait_dominates=yes result=18 available=1
slow_query during_query acquired=yes response=pending available=0
slow_query after_query query_dominates=yes result=18 available=1
```

In the first case, another owner borrowed the only connection. The request thread is alive, but `acquired=no`: its database query has not started. Returning the connection unblocks this request and the query returns 18.

In the second case, `acquired=yes`: the request already owns the connection and is executing its database query. Adding another connection would not shorten the statement already executing on this connection. The test must investigate work after acquisition—how the database chose to read the rows, its wait, storage or lock—not pretend the pool wait caused it.

The fixture measures actual elapsed time and asserts that the named interval dominates by more than five times. Its printed output uses `yes` rather than unstable millisecond values. The **scheduler**—the operating-system mechanism that decides when each runnable thread receives processor time—may vary the exact durations without changing the lesson result.

Run each mechanism alone:

```sh
python3 labs/latency/trace.py --scenario pool-wait
python3 labs/latency/trace.py --scenario slow-query
```

### Do not repair a pool wait by guessing a pool size

For request A, first identify who holds the connections and for how long. A request may borrow one, start a transaction, then wait on another service before returning it. Adding connections can admit more copies of the same long holder and move the limit to the database.

For request B, “query execution” still does not mean “CPU is slow.” Once the connection is acquired, the database operation may execute instructions, read storage or wait for a row lock. The next measurement belongs inside that interval.

## Change one boundary

Treat this as a different hypothetical trace, not as a repair applied to request A:

| Moment | Time from request start |
| --- | ---: |
| Request arrived and asked for a connection | 0 ms |
| Pool supplied a connection | 20 ms |
| Database query finished | 932 ms |
| Service sent the reply | 950 ms |

Before continuing, subtract the adjacent moments. The connection wait is 20 ms, query execution is 912 ms and response work is 18 ms. The total is still 950 ms. Moving one boundary changes the diagnosis without changing the total.

## Go deeper: what should production evidence contain?

Measure connection acquisition in the application, because a request waiting in its local pool does not yet have a database session for its query. For example, HikariCP exposes a timer for time waiting in `getConnection()`, the count of active connections and the number of threads awaiting one.

After acquisition, the database activity view `pg_stat_activity` can show a connection's state, its current query and any database wait event. Interpret `query_start` with that state: while the state is active it is when the current query began; otherwise it describes the last query. A row-lock wait therefore belongs after acquisition even if very little CPU is used. Keep the application trace identity so a pool measurement and database observation can be joined to the same request without logging private query parameters.

This fixture is one program with one connection and a controlled SQLite delay. Production evidence still requires the actual pool, driver, database, concurrent workload and timeouts.

### Optional depth: does the request meet the service promise?

Suppose 99.9 percent of well-formed attempts must return the correct result within 500 ms over thirty days. This is a **service-level objective**. With exactly one million attempts, one thousand may miss that promise; that allowance is the **error budget**.

Both A and B miss the 500 ms objective, but the same alert does not give them the same repair. Use the objective to decide that an outcome is bad, then use the trace boundaries to explain where its time went.

## Try it

1. Before running the fixture, predict which scenario prints `acquired=no` and which prints `acquired=yes`.
2. Run both scenarios. Point to the exact observation proving that the request has or has not reached its database query.
3. Recalculate the changed trace. Explain why the same 950 ms total now points inside the database interval.
4. For a real service, name one application-side pool measurement and one database-side observation you would retain before changing either the query or pool size.

Pass when you can take four ordered timestamps, calculate three non-overlapping intervals and choose the next measurement without calling the whole total “database time.”

## Check yourself

- A request waits 640 ms for a connection and executes its database query for 85 ms. What could an instant query save while other intervals stay fixed?::*At most 85 ms||About 640 ms >> The query cannot remove time that elapsed before it started. >> the-building-block::Only the query-execution interval can disappear.
- The trace says `acquired=no` while the only pool connection is borrowed. Where is this request?::*Waiting in the application pool||Executing its database query >> It has no connection on which to execute a query. >> reproduce-both-failures::The acquisition boundary has not been crossed.
- Two requests both take 950 ms. What must you compare before choosing the same repair?::Their total latency and HTTP result again >> The totals are already equal. Split them at the acquisition and query-finish boundaries. >> the-building-block||*Wait time and query time::Equal totals can contain different mechanisms.

## Sources

- [HikariCP · Dropwizard Metrics](https://github.com/brettwooldridge/HikariCP/wiki/Dropwizard-Metrics) — its pool wait timer records “how long requesting threads to `getConnection()` are waiting for a connection”.
- [Official `pg_stat_activity` documentation](https://www.postgresql.org/docs/current/monitoring-stats.html#MONITORING-PG-STAT-ACTIVITY-VIEW) — the view exposes query start, state and database wait-event fields for each database session.
- [OpenTelemetry · Database client metrics](https://opentelemetry.io/docs/specs/semconv/db/database-metrics/) — defines separate connection-pool wait, use, count, pending-request and timeout measurements; several pool instruments are still marked development.
- Betsy Beyer et al., *Site Reliability Engineering*, O'Reilly, 2016, chapters 4 and 6 — background for separating an external reliability target from the measurements used to diagnose a particular request. The two traces and executable fixtures here are original.
