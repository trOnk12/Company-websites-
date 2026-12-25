---
title: Ada stops waiting. Can Ben still get the map?
short: Two people ask for the same map
summary: Follow two requests for the west map and find out why a third person cannot get the east map.
takeaway: One caller can stop waiting while a shared operation still serves another caller.
---

## The problem

Ada and Ben are looking for parking. Each phone asks a program called the map service for the west lot. The service asks storage, the part of the system that holds the maps, for one copy. Fetching that copy is a read, also called a lookup. Sharing one unfinished read across requests is called request coalescing.

A phone asking for a map is a caller. While its request waits for the answer, we count one waiter. The read stays **pending**, or unfinished, until storage replies or the read stops.

For each request the service sets a **deadline**, the latest time it will wait. Ada gets 400 milliseconds. Ben gets six seconds. Storage has yet to reply at 400 milliseconds. The service stops waiting for Ada. That's a timeout. Can Ben still get the map?

The phones and the service exchange requests and replies using rules called HTTP. Each reply has a number, its status. Here 200 means the map arrived and 504 means the service ran out of time waiting for storage. An instance is one running copy of the service.

## See it

```diagram waiter-deadline
```

## The building block

Suppose both callers start at time zero. We write milliseconds as ms. Ada can wait until 400 ms. Ben can wait six seconds, or 6,000 ms. Storage completes at its own time. Each caller receives whichever arrives first for that caller, their deadline or the shared answer.

If storage replies after 400 ms and before six seconds, Ada has already received a timeout and Ben can still receive the map. A caller's deadline ends that caller's wait. The service can continue to use the same pending result for the other caller.

Think of two people waiting for the same printed train timetable. Ada leaves to catch a bus. Ben is still at the counter, so the clerk keeps printing. If expensive work should stop when everyone leaves, the clerk needs to know how many people remain. That is a separate policy.

## Run the two callers

The browser plays out the deadlines and replies in a fixed order. You can see six seconds of waiting in one click. Choose “Both callers reach one instance.” In the first two scenarios storage replies after Ada's deadline and before Ben's. Predict both replies and the number of storage reads before clicking “Run scenario.”

Next choose “One caller on each instance.” Each copy has its own table of unfinished reads, which maps a lot name such as west to its current read. Can the two callers still get the same replies? Predict which count changes. The final row includes a fresh read started after the first two callers and their storage work have finished.

The short wait belongs to Ada and the long one to Ben. Once the service removes a finished read, a later call starts a fresh one.

For a third prediction, consider “Both deadlines expire on one instance.” Just after Ben's deadline, how many callers are still waiting? Does the model remove the pending lookup at that instant or when storage finishes? Check the pending column, which counts the unfinished lookups still in the service's table.

A promise stands for a future result. In the browser code, “const” gives a value a name that will keep referring to it. An arrow written as an equals sign followed by a greater-than sign introduces a small function. Its right side says what to do when the result arrives.

The table named “pending” stores one such promise per lot. If the lot is missing, add one read. The word “then” says what to return when storage replies. The word “finally” removes the entry when the read ends. The line with “push” adds that read to a list so the experiment can wait for it to finish. The last line races each caller's deadline against the shared result. The first to finish decides that caller's reply.

```read-path waiters
```

So far, nobody else needed the line to storage. What if there is just one line, called a connection, and somebody else needs it?

## Who gets the only connection?

Now Cara asks for the east map. She needs a different read. The maps live in a database, a program that stores data and answers questions. The service asks for a map by sending a question, or query, in a language called SQL.

Imagine one phone line to the database. While west uses it, east has to wait. The service keeps this connection open and lends it to one read at a time. This is a **pool** of size one. For this exercise, a session is one open connection. In the next three scenarios, “Session 1” shows who holds it. The table lists events in order. We call this record a trace. “Callers” counts only requests waiting for west.

A 503 reply means the service was too busy to start the query. If the service asks PostgreSQL, the database here, to stop a running query, watch for the result. In this example the database reports 57014 when the query stops.

PostgreSQL groups SQL commands into a unit called a **transaction**. Even one read can have its own transaction. Here the error leaves that unit open and failed. The service ends it and discards any changes with a **rollback**. Returning the connection to the pool is a separate step.

1. Choose “Pool, Ben stays.” At 400 ms, Ada runs out of time. Who would lose the map if the service stopped the read now? In this run the database replies before Ben's six seconds are up.
2. Choose “Pool, keep west running.” Ben now runs out of time at 800 ms. West keeps the connection for longer than Cara can wait. Predict whether you will see “East SQL starts.”
3. Choose “Pool, cancel west.” This time the service asks the database to stop when the last west caller leaves. Find the first row where Cara can borrow the connection.

The code below runs when a caller's time runs out. It removes that name from the set of waiters and records the deadline. Three equals signs test for an exact match. The two ampersands mean both tests must pass. Only the cancellation policy with zero waiters asks west to stop.

```read-path pool
```

In “keep west running,” Cara gets 503 before her query even starts. In “cancel west,” find 57014 and then “Rollback done.” Both rows still show west. Only “West returns session” leaves the connection free for Cara.

## Try it

Try the first three scenarios on a computer with Python 3 installed. A terminal is a window where you can type commands. A script is a file of instructions that Python runs. Save [the local experiment](https://pachulski.dev/labs/read-path/waiters.py) as waiters.py. Open a terminal in the folder where you saved it and run this command to start temporary servers, programs that answer requests on your computer. Each service copy keeps its own pending table.

```sh
python3 waiters.py
```

The script holds the storage response until both requests have joined their lookup. The Python below handles a timeout much like a Kotlin try and catch block. The first return waits for the answer up to this caller's limit. If the time runs out, `except` catches the timeout and returns a pair with a status and a message. A successful map has HTTP status 200. If this caller runs out of time, the map service answers with 504 because it still lacks the storage reply needed to answer the request.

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

Try a different rule. As long as at least one caller needs a read, keep it running. When the last caller leaves, immediately remove that read from the table and ask the database to stop. A new caller must start a fresh read even if the old one is still stopping. Start with Ada gone and Ben still waiting. The running database query, which produces the result for west, is paused so we can choose what happens next. Now Cara asks for west just as Ben leaves. Before running the drill, predict how many queries start in each order. Who still needs the first query when Ben leaves?

| Order | Your prediction |
| --- | --- |
| Cara joins, then Ben leaves | Can Cara use the first query? |
| Ben leaves, then Cara joins before the first query has stopped | Which query should Cara use? |

Save [cancel_last_waiter.py](https://pachulski.dev/labs/read-path/cancel_last_waiter.py). Open a terminal in the folder where you saved it and run this command with Python 3.11 or newer. The drill simulates callers joining and leaving one copy of the service. SQLite is a database that runs inside the Python program. Each query uses its own temporary database in memory, with no database file on disk, adds 1 through 500 and normally returns 125250. That small query gives both runs the same answer to check.

```sh
python3 cancel_last_waiter.py
```

The service uses the lot name as a key to find a pending read in its table. In Python, the word “is” checks that two names refer to the very same object. The service counts callers for each pending read. A lock in the service lets only one caller change the table and count at a time. When the count falls to zero, the service removes that read from the table and marks it as ready to stop. A new caller can then create a fresh read for west while the old query is still on its way out.

```python
if read.callers == 0 and self.pending.get(key) is read:
    del self.pending[key]
    read.stop.set()
```

SQLite calls a small Python function called a progress handler while it executes the query. The drill pauses each query on the first such call so it can choose the order exactly. After the pause, the function returns the number one if the service has asked for a stop. That tells SQLite to **interrupt the query**, which means ending it early with an error. Watch for both the stop request in the service and `SQLITE_INTERRUPT` from the database. Those are two separate events.

When Cara joins first, the caller count goes from one to two, then back to one when Ben leaves. The west entry stays the same. One query starts and Cara gets 125250 from it.

When Ben leaves first, the count reaches zero and the service removes the west entry. Cara's arrival creates a new entry with one caller. The drill waits for Cara's query to start and pauses it too. Then it lets the old query receive the stop request and end with `SQLITE_INTERRUPT`. It checks that west still points to Cara's paused query before letting that query return 125250.

Break one line. Find this line under “finally” at the end of the function that runs the query. That block cleans up after a query even if it ended with an error. The line checks that the table still contains the exact read that is finishing.

```python
if self.pending.get(key) is read:
```

Replace just that line, keeping its indentation. This version checks only whether any read is listed under west. Predict what happens to Cara's entry when the old query exits, then run again.

```python
if key in self.pending:
```

The first order still passes. In the second, Python reports a failed check because the old query found the west key and removed Cara's entry.

```text
AssertionError: The old query's cleanup removed Cara's pending read
```

Restore the original line and run again. Both orders now end with Cara getting 125250.

The next drill checks the same stop boundary when the database runs as a separate running program, or process. The service sends requests through a network connection. Both programs can still run on the same computer.

- Why does starting a second query before the first one exits help test the repair?::Both reads use the same west key. The first read must leave the second read's entry alone when it exits.

## Go deeper: When is the PostgreSQL connection reusable?

Ben has stopped waiting. One connection to a separate PostgreSQL server still has a query for west waiting for an answer. To hold the query in place, the drill uses an advisory lock, a named lock requested explicitly by SQL. A second connection holds the lock in an open transaction. A third connection observes the waiting query and reads east independently.

The Python program uses a driver, a collection of functions that send SQL and read replies. It asks the server to stop the query. It can return from sending the request before the running query reports how it ended. The request can even arrive after the query finished normally. Here the stop succeeds and leaves Ben's transaction open and failed. In this drill, the service must end the failed transaction before the connection can run Cara's query. Rolling back discards any changes that the transaction has yet to make permanent.

Assume the database has just reported that Ben's query ended with an error. The second connection releases its lock. Cara borrows Ben's connection to read west. Predict the result if she sends her query immediately. What if the service rolls back Ben's transaction first?

You can check both predictions here. When PostgreSQL tells you that the transaction is aborted, it means the transaction failed and needs to end. Each database process has a number, its process ID. Here the same process serves a direct connection until it closes. Compare that number within one run to see whether Cara used the original connection.

| What happened | Send Cara's query immediately | Roll back first |
| --- | --- | --- |
| Ben's query ends | 57014 on process 38 | 57014 on process 74 |
| Cara's first attempt | Rejected with 25P02 because the transaction failed | Returns west on 74 |
| After a rollback and retry | Returns west on 38 | No retry needed |

These numbers came from two runs. Process IDs can change on your computer. The important part is that the successful read uses the same process that reported 57014 in that run.

Optional computer setup. On Linux or macOS, install [Python](https://www.python.org/downloads/) 3.11 or newer and the [PostgreSQL 17 tools](https://www.postgresql.org/download/). Save [the PostgreSQL drill](https://pachulski.dev/labs/read-path/postgres_cancel.py) and [the local server script](https://pachulski.dev/labs/read-path/local_postgres.sh) in your Downloads folder. Use the account you normally work in. The database refuses to start under the special account that has full control of the computer.

Open Terminal and type the commands below one at a time. The first opens Bash, a program that runs commands. The second moves to Downloads. Check that the next two commands both print a version beginning with 17. If either version check fails, use the results above for now. The next three commands put the extra code that Python needs in a separate folder for this exercise. Each of the last two starts a temporary database and removes it after the run.

```sh
bash
cd ~/Downloads
initdb --version
pg_ctl --version
python3 -m venv .venv
source .venv/bin/activate
python3 -m pip install 'psycopg[binary]==3.2.13' 'psycopg_pool==3.2.6'
bash local_postgres.sh postgres_cancel.py --skip-rollback
bash local_postgres.sh postgres_cancel.py
```

- If the driver has sent the stop request, why still wait for the original query's result?::The request can reach the server after the query has already ended. A return from sending it does not identify how that query ended.

## Go deeper: What if Ben closes the app?

Ben's phone, the HTTP client, sends a request and closes its network connection without reading a reply. This time the service allows Ben 800 ms. This server checks the connection only when it writes a response. While it waits for the map it watches the clock. At 400 ms Ada's time runs out. How many requests does the server still count for west? Will Ben see a timeout on his phone?

Save [http_cancel.py](https://pachulski.dev/labs/read-path/http_cancel.py) with the files from the previous drill. In the same terminal run the experiment.

```sh
bash local_postgres.sh http_cancel.py
```

The [recorded run](https://pachulski.dev/labs/read-path/http-cancel-trace.txt) also works if you are reading on a phone. It repeats the three pool cases with real requests and adds the closed connection. Look for the line where Ben's handler, the code serving his request, decides which reply to send. Compare that with what the client receives.

Try a change. Leave the 800 ms limit in place but remove the request to stop the query. Which map will fail? Predict whether the database will see a request for east before you run this command.

```sh
bash local_postgres.sh http_cancel.py --skip-cancel
```

The check should fail with “east needed 200.” Find the 503 in the output and look for the missing “east SQL starts” line. Run the first command again to restore cancellation. The final line should say that all four scenarios passed. See [the experiment notes](https://pachulski.dev/labs/read-path/http-cancel.md) for what the timing can tell us.

- Why can the service still count one request after Ada leaves, even when both phones have stopped waiting?::Ben's handler has no signal that the phone left while the query was running. It waits until its own 800 ms limit and chooses 504. The closed client reads no reply. A server that actively detects a disconnect could release that wait earlier.

## Check yourself

- What expires when Ada's time runs out?::*Ada's wait for this result||Ben's wait for the map >> Ben has his own deadline and still needs the read. >> s2::A caller can stop waiting while shared work is pending.
- What changes when each caller reaches a different instance?::Ben must also time out >> The second instance can still return the released storage result. >> run-the-two-callers||*The storage read count::Each instance has an independent pending table.
- Why does the later lookup start fresh work?::*The pending entry was removed||A 200 response makes all stored maps unusable >> This experiment keeps only unfinished reads. >> the-building-block::The service saves no finished answers.

## Sources

- [Python · Future.result](https://docs.python.org/3/library/concurrent.futures.html#concurrent.futures.Future.result) — “this method will wait up to timeout seconds”
- [Python · SQLite progress handler](https://docs.python.org/3/library/sqlite3.html#sqlite3.Connection.set_progress_handler) — “Returning a non-zero value from the handler function will terminate the currently executing query”
- [MDN · Promise.race](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Promise/race)
- [PostgreSQL 17 · Canceling requests](https://www.postgresql.org/docs/17/protocol-flow.html#PROTOCOL-FLOW-CANCELING-REQUESTS)
- [Psycopg 3.2 · Connection.cancel_safe](https://www.psycopg.org/psycopg3/docs/api/connections.html#psycopg.Connection.cancel_safe)
- [Psycopg · Pool connections](https://www.psycopg.org/psycopg3/docs/api/pool.html) — “Upon context exit, return the connection to the pool.”
- [Google, Site Reliability Engineering · Addressing Cascading Failures](https://sre.google/sre-book/addressing-cascading-failures/) — See the section on propagating deadlines.
