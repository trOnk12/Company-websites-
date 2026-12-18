---
title: If one driver gives up, whose read should stop?
short: Let one caller leave a shared read
summary: Give two callers different deadlines and trace what survives the first timeout.
takeaway: One caller can stop waiting while a shared operation still serves another caller.
---

## The problem

The circuit breaker currently allows calls. Ada and Ben ask the same worker for the west map. Request coalescing gives them one pending storage read. Ada can wait 400 milliseconds. Ben can wait six seconds. Storage has not replied when Ada's time runs out. When Ada gets a timeout, is Ben still waiting? What must happen before his six-second deadline for him to receive the map?

An instance is one running copy of the service. In HTTP, the protocol used here to request the map, a map reply carries status 200. Here, a caller gets status 504 when their time runs out before the storage reply arrives.

## See it

```diagram waiter-deadline
```

## The building block

Suppose both callers start at time zero. Ada can wait until 400 ms. Ben can wait six seconds, or 6,000 ms. Storage completes at its own time. Each caller receives whichever arrives first for that caller, their deadline or the shared answer.

If storage replies after 400 ms and before six seconds, Ada has already received a timeout and Ben can still receive the map. A caller's deadline ends that caller's wait. The service can continue to use the same pending result for the other caller.

Think of two people waiting for the same printed train timetable. Ada leaves to catch a bus. Ben is still at the counter, so the clerk keeps printing. If expensive work should stop when everyone leaves, the clerk needs to know how many people remain. That is a separate policy.

## Run the two callers

The browser starts both waits and releases the deadline and storage events in a fixed order. The model advances on events instead of waiting for a real clock. Choose “Both callers reach one instance.” Predict both replies and the number of storage reads before clicking “Run scenario.”

Next choose “One caller on each instance.” Each copy has its own table of unfinished reads, which maps a lot name such as west to its current read. Can the two callers still get the same replies? Predict which count changes. The final row includes a fresh read started after the first two callers and their storage work have finished.

```read-path waiters
```

The code first looks up the pending work for the lot. The last line creates a separate wait for each caller using both that result and the caller's own deadline. A later call after cleanup starts a new read because the model only keeps unfinished lookups.

Select “Both deadlines expire on one instance” for a third prediction. Just after Ben's deadline, how many callers are still waiting? Does the model remove the pending lookup at that instant or when storage finishes? Check the pending column, which counts the unfinished lookups still in the service's table.

## Try it

Does this outcome also occur across real HTTP connections? Save [the local experiment](https://pachulski.dev/labs/read-path/waiters.py) as waiters.py. Open a terminal in the folder where you saved it and run this command with Python 3. The script starts temporary servers on your computer. Each service copy keeps its own pending table.

```sh
python3 waiters.py
```

The script holds the storage response until both requests have joined their lookup. The next line waits for that existing read's result using the current caller's time limit. A successful map has HTTP status 200. If this caller runs out of time, the map service answers with 504 because it still lacks the storage reply needed to answer the request.

```python
try:
    return result.result(timeout=WAIT_SECONDS[budget])
except TimeoutError:
    return 504, "caller deadline"
```

## Compare your result

| Scenario | Ada | Ben | Storage reads for the first two callers | Total after the later lookup |
| --- | ---: | ---: | ---: | ---: |
| One service copy, Ada's deadline first | 504 | 200 | 1 | 2 |
| Separate copies, Ada's deadline first | 504 | 200 | 2 | 3 |
| One service copy, both deadlines first | 504 | 504 | 1 | 2 |

In the third browser case the pending count stays at one after Ben's deadline and falls to zero when storage replies. The local HTTP drill repeats all three cases. Its last case uses 400 ms and 800 ms to shorten the experiment. It verifies both timeouts and the unfinished entry before releasing the storage response. The service completes that read, removes the pending entry and starts another read for the later caller. The script prints the two caller statuses and how many reads started for the overlap.

## Go deeper: How do you prove storage stopped?

Try a different rule. As long as at least one caller needs a read, keep it running. When the last caller leaves, ask the database to stop. Start with Ada gone and Ben still waiting. The running database query, which produces the result for west, is paused so we can choose what happens next. Now Cara asks for west just as Ben leaves. Before running the drill, predict how many queries start in each order. Who still needs the first query when Ben leaves?

| Order | Your prediction |
| --- | --- |
| Cara joins, then Ben leaves | Can Cara use the first query? |
| Ben leaves, then Cara joins before the first query has stopped | Which query should Cara use? |

Save [cancel_last_waiter.py](https://pachulski.dev/labs/read-path/cancel_last_waiter.py). Open a terminal in the folder where you saved it and run this command with Python 3.11 or newer. The drill simulates callers joining and leaving one copy of the service. Each query uses its own SQLite database in memory, adds 1 through 500 and normally returns 125250. That small query gives both runs the same answer to check.

```sh
python3 cancel_last_waiter.py
```

The service counts callers for each pending read. A lock in the service lets only one caller change the table and count at a time. When the count falls to zero, the service removes that read from the table and marks it as ready to stop. A new caller can then create a fresh read for west while the old query is still on its way out.

```python
if read.callers == 0 and self.pending.get(key) is read:
    del self.pending[key]
    read.stop.set()
```

SQLite calls a small Python function called a progress handler while it executes the query. The drill pauses each query on the first such call so it can choose the order exactly. After the pause, the function returns the number one if the service has asked for a stop. That tells SQLite to **interrupt the query**, which means ending it early with an error. Watch for both the stop request in the service and `SQLITE_INTERRUPT` from the database. Those are two separate events.

When Cara joins first, the caller count goes from one to two, then back to one when Ben leaves. The west entry stays the same. One query starts and Cara gets 125250 from it.

When Ben leaves first, the count reaches zero and the service removes the west entry. Cara's arrival creates a new entry with one caller. The drill waits for Cara's query to start and pauses it too. Then it lets the old query receive the stop request and end with `SQLITE_INTERRUPT`. It checks that west still points to Cara's paused query before letting that query return 125250.

**Break one line.** Find this line under “finally” at the end of the function that runs the query. That block cleans up after a query even if it ended with an error. The line checks that the table still contains the exact read that is finishing.

```python
if self.pending.get(key) is read:
```

Replace just that line, keeping its indentation. This version checks only whether any read is listed under west. Predict what happens to Cara's entry when the old query exits, then run again.

```python
if key in self.pending:
```

The first order still passes. The second stops at this failed check because the old query found the west key and removed Cara's entry.

```text
AssertionError: The old query's cleanup removed Cara's pending read
```

Restore the original line and run again. Both orders now end with Cara getting 125250.

The next drill checks the same stop boundary when the database runs in a separate process and the service connects over the network.

- Why does starting a second query before the first one exits help test the repair?::Both reads use the same west key. The first read must leave the second read's entry alone when it exits.

## Go deeper: When is the PostgreSQL connection reusable?

Ben has stopped waiting. One connection to a separate PostgreSQL server still has a query for west in flight. To hold the query in place, the drill uses an **advisory lock**, a named lock requested explicitly by SQL. A second connection holds the lock in an open transaction. A third connection observes the waiting query and reads east independently.

The Python driver, the library that sends SQL and reads replies, asks the server to stop the query. It can return from sending the request before the running query reports how it ended. Ben's cancelled statement leaves his transaction open and failed. In this drill, the service must end the failed transaction before the connection can run Cara's query. A rollback ends the transaction and discards its uncommitted changes.

Assume the database has just reported that Ben's query ended with an error. The second connection releases its lock. Cara borrows Ben's connection to read west. Predict the result if she sends her query immediately. What if the service rolls back Ben's transaction first?

Save [the PostgreSQL drill](https://pachulski.dev/labs/read-path/postgres_cancel.py). Use a disposable PostgreSQL 17 database and Python 3.11 or newer. Install the pinned driver into a Python virtual environment, a local environment for the drill's dependencies. In the directory with the script, run the commands below. Replace the sample database name with yours and use the address and port of your local PostgreSQL server directly.

```sh
python3 -m pip install 'psycopg[binary]==3.2.13'
python3 postgres_cancel.py 'host=127.0.0.1 dbname=course_lab' --skip-rollback
python3 postgres_cancel.py 'host=127.0.0.1 dbname=course_lab'
```

PostgreSQL first reports that Ben's query was cancelled. The observer sees the original query has stopped but its transaction is still open and failed. In the first run, Cara's first query is rejected because the old transaction has failed. The script rolls it back and retries. In the second run Cara's query works on the first attempt because the script rolls back before sending it. The original server process ID stays the same through recovery in both runs.

```text
57014  Query cancelled
25P02  Current transaction is aborted
```

- If the driver has sent the stop request, why still wait for the original query's result?::The request can reach the server after the query has already ended. A return from sending it does not identify how that query ended.

## Check yourself

- What expires when Ada's time runs out?::*Ada's wait for this result||The lifetime of Ben's lookup >> Ben has his own deadline and still needs the read. >> s2::A caller can stop waiting while shared work is pending.
- What changes after routing the callers to separate instances?::Ben must also time out >> The second instance can still return the released storage result. >> run-the-two-callers||*The storage read count::Each instance has an independent pending table.
- Why does the later lookup start fresh work?::*The pending entry was removed||A 200 response invalidates all map data >> This experiment keeps only unfinished reads. >> the-building-block::It deliberately has no completed-answer cache.

## Sources

- [Python · Future.result](https://docs.python.org/3/library/concurrent.futures.html#concurrent.futures.Future.result) — “this method will wait up to timeout seconds”
- [Python · SQLite progress handler](https://docs.python.org/3/library/sqlite3.html#sqlite3.Connection.set_progress_handler) — “Returning a non-zero value from the handler function will terminate the currently executing query”
- [MDN · Promise.race](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Promise/race)
- [PostgreSQL 17 · Canceling requests](https://www.postgresql.org/docs/17/protocol-flow.html#PROTOCOL-FLOW-CANCELING-REQUESTS)
- [Psycopg 3.2 · Connection.cancel_safe](https://www.psycopg.org/psycopg3/docs/api/connections.html#psycopg.Connection.cancel_safe)
