# Two timeouts, one connection and a completely different map

Ada and Ben ask for west. One database query can answer both requests. Cara needs east and cannot use their answer. The service has one database connection to lend. What can stop Cara from getting her map even if the database could answer her query immediately?

[Try the browser scenarios](https://pachulski.dev/course/system-design/18-waiter-deadlines.html#run-the-two-callers) or use the real local service below. If you are on a phone, open the [recorded run](http-cancel-trace.txt). Look for the first line where west has zero waiters. Predict the next use of the connection before scrolling.

## Follow one connection

1. The queries use a separate program, PostgreSQL. Each query returns a lot name to stand in for the map. A test connection takes a lock. West tries to take the same lock, so it has to wait. An observer checks the identity of the connection blocking west.
2. Both HTTP requests have joined the same read. Now the clock starts. At 400 ms Ada gets a timeout. Ben still needs the answer. Cancelling just because Ada left would take away his chance to receive it.
3. In the shorter cases Ben's handler also runs out of time, at 800 ms. The two handlers now have zero requests waiting for west. What does the pool know about that number? Nothing. It only knows that its connection is on loan.
4. Cara requests east. The service allows one second to borrow the connection for her. Check whether the log reaches `east SQL starts` before her reply. Match its `pid`, the ID of the database process, to the one at the beginning.

## Predict, then compare

| Run | What changes | Ada reads | Ben reads | Cara reads | Did east execute? |
| --- | --- | --- | --- | --- | --- |
| stay | Release the lock after Ada leaves, within Ben's six seconds | 504 | 200 west | 200 east | Yes |
| keep | Keep west waiting for the lock until Cara gives up | 504 | 504 | 503 pool busy | No |
| cancel | Ask PostgreSQL to cancel west when the last wait ends | 504 | 504 | 200 east | Yes |
| close | Same policy, but Ben closes his HTTP connection before the clock starts | 504 | No reply read | 200 east | Yes |

A 504 here means the server ran out of time waiting for the map. A 503 means it could not start Cara's query in time. Those are choices made by this service. A status alone cannot localize a delay on an unfamiliar system.

In the first recorded **cancel** run the service asked PostgreSQL to stop at 800.5 ms. The original query reported error 57014 at 807.4 ms. An observer then saw an aborted transaction. At 822.8 ms Cara was still in the queue. The worker finished rollback at 823.3 ms and left the block that borrows a connection. East started on the original process, 115, at 823.9 ms. Which of those observations proves Cara could actually use the connection?

The last one does. Sending a stop request alone is inconclusive. The query could have finished before the request arrived. Even after an interruption the transaction can remain failed. Even after rollback the pool can still be waiting for its borrower to return the connection. To isolate that last mistake, try the [pool-only drill](pool-cancel.md).

## Run on your computer

Use a regular account on Linux or macOS with Bash, Python 3.11+ and the PostgreSQL 17 tools `initdb` and `pg_ctl` on your command path. Save [http_cancel.py](http_cancel.py) and [local_postgres.sh](local_postgres.sh) in an empty folder. Inspect the scripts and run these commands from that folder.

```sh
initdb --version
pg_ctl --version
python3 -m venv .venv
source .venv/bin/activate
python3 -m pip install 'psycopg[binary]==3.2.13' 'psycopg_pool==3.2.6'
bash local_postgres.sh http_cancel.py --rounds 3
```

The helper creates a temporary database with a random password, listens only on this computer and removes its own temporary directory after shutdown. The database, the HTTP server and the clients all run locally. A missing command means you need the [PostgreSQL binaries](https://www.postgresql.org/download/) or Python installed before continuing. If you already administer a disposable local PostgreSQL 17 server, you can instead run `python3 http_cancel.py 'host=127.0.0.1 dbname=course_lab'` with your own database name and normal client authentication.

## Break the repair

```sh
bash local_postgres.sh http_cancel.py --skip-cancel
```

Keep the expectation that Cara gets the map. Remove the action that stops west. The result should now include `(503, 'pool busy')`, no east query and a successful probe after the lock is released. The final check fails with `east needed 200`. A setup error tells you nothing about cancellation. Remove the flag to restore all four scenarios.

## Test a different client

In **close**, Ben's client closes its network connection without reading any response. His server handler waits on a shared result and doesn't watch that connection while waiting. At 400 ms it still counts as a waiter. At 800 ms it decides on 504. The client never reads it. Whether the server detects the closed connection during its write depends on timing. The experiment does not require the write to fail.

For another prediction, change only Ben's short budget from 0.8 to 1.6 seconds in `self.budgets`. Does Cara wait an extra 800 ms in the pool? Her request in this experiment starts **after** Ben's wait ends or the cancellation has been observed. The clock moves forward before Cara even enters the queue. Moving her arrival to a fixed instant would test a different workload.

## Evidence and limits

Three rounds on Linux with PostgreSQL 17.6, libpq 17.6 and psycopg 3.2.13 passed all 12 schedules. Changing Ben’s short wait to 1.6 seconds passed four more scenarios. The negative control failed the expected check. [Trace with individual events and the negative control](http-cancel-trace.txt).

The two short limits are server-side waits. Both HTTP clients have a 14-second network timeout. We deliberately start the budgets together after verifying the block and hold cleanup until the observer sees a queue. The delays demonstrate ordering. They cannot estimate production latency. The server serves one designated pair per schedule. It does not implement a general shared-read service. Automatic disconnect detection, a deadline carried across independent services, network failure and a race with a fresh west request need separate tests.

## Further reading

- [PostgreSQL 17 on cancellation](https://www.postgresql.org/docs/17/protocol-flow.html#PROTOCOL-FLOW-CANCELING-REQUESTS) explains why you still need the query result.
- [Psycopg pool checkout and return](https://www.psycopg.org/psycopg3/docs/api/pool.html) and [cancel_safe](https://www.psycopg.org/psycopg3/docs/api/connections.html#psycopg.Connection.cancel_safe) describe the two different operations.
- [Google, Site Reliability Engineering, chapter 22](https://sre.google/sre-book/addressing-cascading-failures/) discusses work that continues after a deadline and how to propagate it. This experiment isolates one service in that chain.
- [PostgreSQL 17 initdb](https://www.postgresql.org/docs/17/app-initdb.html) and [pg_ctl](https://www.postgresql.org/docs/17/app-pg-ctl.html) document the local server helper.
