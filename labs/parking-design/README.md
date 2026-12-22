# Build and test a reservation service on the JVM

Start with the [system design course](https://pachulski.dev/course/system-design/). Lessons 0–2 work on paper or a phone. For the transaction lesson, use this lab to turn the last-space promise into an executable test.

## Run the first service

From this directory, use JDK 21, Python 3 and the H2 2.3.232 database driver. The first command downloads the driver from Maven Central. The test then runs locally. It creates a temporary file-backed database, starts a Java process on an ephemeral IPv4 loopback port and deletes the fixture on completion.

```sh
curl -fL -o h2.jar https://repo.maven.apache.org/maven2/com/h2database/h2/2.3.232/h2-2.3.232.jar
python3 verify.py h2.jar
```

The driver's SHA-256 digest is `8dae62d22db8982c3dcb3826edb9c727c5d302063a67eef7d63d82de401f07d3`. Expected output:

```text
Two contenders: one confirmed, one full. Replay preserved the original session.
After restart: west still full; the rejected client can reserve east.
```

1. **Predict the race.** Two clients with different identities request the last space in the west lot. Either one may win. Predict the pair of replies and the results of reading each identity afterwards.
2. **Trace the decision.** In [Parking.java](Parking.java), follow `handle`, `reserve` and `lookup`. The identity insert and the conditional inventory update share one transaction. When the update changes zero rows, rollback also removes the pending grant.
3. **Distinguish three outcomes.** A successful replay returns 200 and the original lot. Reusing the same identity for a different lot returns 409. A new client requesting a full lot also receives 409, with body `full`. What should the phone do in each case?
4. **Restart the process.** [verify.py](verify.py) stops Java, starts a fresh process on the same database file and checks both the winner and the remaining inventory. The rejected identity can still reserve at the east lot. Restoring a backup is a separate exercise in lesson 13.
5. **Break one condition.** In a copy, replace `free > 0` with `free >= 0`. Predict which database constraint will reject a negative count and which response the client will receive. Run the test. Does keeping the count nonnegative satisfy the whole response contract?

For manual calls, run `java -cp h2.jar Parking.java ./parking-demo`. In another terminal replace PORT with the printed number:

```sh
curl -i -X PUT --data-binary west http://127.0.0.1:PORT/sessions/ada-17
curl -i http://127.0.0.1:PORT/sessions/ada-17
```

The manual run retains its local database file when stopped. The fixture models synthetic sessions in one process without sign-in. A multiuser implementation must derive the owner from an authenticated identity and enforce authorization on each read and write. Extend the experiment to two instances and PostgreSQL in the [JVM graduation project](../jvm/README.md#jvm-backend-graduation-project).

## Model overload

```sh
python3 queue_model.py
python3 queue_model.py --after 100
python3 queue_model.py --limit 300
```

| Run | After the peak minute | After the recovery minute |
| --- | --- | --- |
| Defaults | 1,200 waiting | Zero waiting |
| Arrivals after peak at 100/s | 1,200 waiting | 1,200 waiting |
| Waiting limit of 300 | 300 waiting, 900 dropped | Zero waiting, 900 dropped in total |

Each simulated second adds arrivals, completes available work and bounds the remaining queue. Requests have equal cost and capacity is fixed. In a real load test, also measure latency distribution, errors and resource hold time. Predict the result for `--peak 160 --after 70 --capacity 120 --limit 500` before running it.

## Defend the design

Complete the [three case studies and review rubric](cases.md), then the [JVM graduation project](../jvm/README.md#jvm-backend-graduation-project). Retain your first sketch, the observed result and your revised decision so a reviewer can see which evidence changed your mind.

## Check the replies as well as the owner

Run `python3 labs/parking-design/confirmations.py` without installing packages. The ordered SQLite model uses one connection and two actions per driver. It checks all six orders for each of three write and reply rules. AABB and BBAA hide both bugs. The other four orders expose both of them. A previously booked space stays booked in 18 control runs. See [the exercise](https://pachulski.dev/labs/parking-design/#confirmations) and [the finding](https://pachulski.dev/measured/findings/#two-confirmations). These are deterministic schedules, not a traffic estimate or an AI evaluation.

## Reconcile two HTTP replies after a restart

From this directory run `python3 http_confirmations.py` with Python 3.10 or later. [Predict the result](https://pachulski.dev/labs/parking-design/#after-restart) before reading the table. The program starts two clients against a loopback server. Each handler reads through its own SQLite connection. Both reads finish before A writes, then B writes. Each write commits separately. After collecting both replies, the program stops the server process, starts another on the same file and reads the owner over HTTP.

| Rule | A and B changed rows | A and B HTTP status | Owner after restart | False promise |
| --- | --- | --- | --- | --- |
| Overwrite, check count | 1, 1 | 200, 200 | B | A |
| Guard write, ignore count | 1, 0 | 200, 200 | A | B |
| Guard write, check count | 1, 0 | 200, 409 | A | None |
| Start occupied, all three rules | both skip | 409, 409 | C | None |

The script asserts the faulty outcomes too. A successful run demonstrates the two defects and the repair. It does not measure live failure rates, test interrupted commits, charge a card or expose a public server. Unlike the JVM exercise above, it holds write order fixed and isolates the difference between a safe stored name and an honest reply.

## Which ticket did the retry cancel?

Run `python3 late_cancel.py` from this folder. The standard library starts a local HTTP server on an unused loopback port. Each schedule gets its own SQLite file. The client must see a disconnect, and the child must exit at the selected point. A different failure fails the check. A new process reads the file, accepts a second purchase attempt and handles the retry. A third process reads all the tickets. No sleeps decide the order.

Before running, predict the status of the attempted sale and the active IDs in each row. Ticket 41 is Ada's original Friday B12. Ticket 42 is the attempted replacement and 43 is her Saturday B12. Both rules check the buyer and require an active ticket. The seat rule matches Friday B12. The ticket rule matches 41.

| Exit relative to commit | Buyer of 42 | Rule | Sale | Retry changes | Active after restart |
| --- | --- | --- | --- | --- | --- |
| After | Ada | Seat | 201 | 42 | 43 |
| After | Ada | Ticket | 201 | None | 42, 43 |
| After | Ben | Seat | 201 | None | 42, 43 |
| After | Ben | Ticket | 201 | None | 42, 43 |
| Before | Ada | Seat | 409 | 41 | 43 |
| Before | Ada | Ticket | 409 | 41 | 43 |

The two rows with a single active Saturday ticket after a 409 have no Friday replacement in history. In the first row the clerk did issue 42. A final total of one cannot tell the histories apart.

**Break the repair.** In a copy of the script, change only `condition = "id = 41"` to `condition = "event = 'Friday' AND seat = 'B12'"`. Leave the expectations intact. The second schedule should reject a retry count of 1 where 0 was expected. Restore the line and check all six histories again.

The database keeps the cancelled row, and ticket numbers are never reused in this fixture. A real service must also verify the account, preserve the original target through offline retries and treat refunds separately. These are sequential operations with server exits on either side of commit. They do not measure simultaneous requests, disk failure during commit or real payment effects.

## Resell one cancelled ticket from two checkout processes

[Predict the replies and active IDs](https://pachulski.dev/labs/parking-design/#concurrent-resale)
before running. Python 3.11+ with SQLite 3.24+ is required. No package install is needed.

```sh
python3 -c "import sqlite3; print(sqlite3.sqlite_version)"
python3 concurrent_resale.py
python3 concurrent_resale.py --mutate no-seat-rule
python3 concurrent_resale.py --mutate ignore-count
python3 concurrent_resale.py --mutate cancel-by-seat
python3 concurrent_resale.py --first Ben --mutate cancel-by-seat
```

Two HTTP clients reach different server processes sharing one SQLite file. Both
finish reading the free chair before either starts writing. A barrier arranges
that schedule; it does not protect the data. The selected first buyer holds a
write transaction. The other server attempts `BEGIN IMMEDIATE` with timeout
zero and must observe the actual `SQLITE_BUSY` code before the first can
commit. The second then retries. Each server returns its status, inserted-row
count and ticket number. Both stop before a new process reads the full
history and accepts the old cancellation of 41; a fourth process reads the
file again. Every case gets a fresh temporary database.

Evidence on 22 December 2026: Python 3.12.16, SQLite 3.55.0, Linux x86-64.
Three complete runs of the final runner passed both write orders (six
histories). The two orders and three mutations were also run separately,
with the contract checks unchanged:

| First writer | Rule | Ada status / inserted | Ben status / inserted | Cancellation changed | Active IDs after restart | Exit |
| --- | --- | --- | --- | --- | --- | --- |
| Ada | Correct | 201 / 1 | 409 / 0 | 0 | 42, 43 | 0 |
| Ben | Correct | 409 / 0 | 201 / 1 | 0 | 43, 44 | 0 |
| Ada | No active-seat index | 201 / 1 | 201 / 1 | 0 | 42, 43, 44 | 1 |
| Ben | No active-seat index | 201 / 1 | 201 / 1 | 0 | 42, 43, 44 | 1 |
| Ada | Ignore insert count | 201 / 1 | 201 / 0 | 0 | 42, 43 | 1 |
| Ben | Ignore insert count | 201 / 0 | 201 / 1 | 0 | 43, 44 | 1 |
| Ada | Cancel by seat | 201 / 1 | 409 / 0 | 1 | 43 | 1 |
| Ben | Cancel by seat | 409 / 0 | 201 / 1 | 0 | 43, 44 | 0 |

All eight cases above observed BUSY for the second writer. The final row
is a deliberate false pass: Ben's different name masks the wrong cancellation
predicate. Compare both write orders, not merely one successful test.
The first two faulty rules fail the second-reply assertion, and the third
fails the cancellation assertion when Ada wins. The correct rule additionally
checks every saved field of the full history, including Saturday and the
cancelled ticket 41.

The HTTP endpoints accept synthetic callers and use distinct preassigned
ticket numbers; the generic conflict clause is not a full production
request-identity protocol. The synchronization signals deliberately control
overlap and retry, not load or lock wait duration. Process replacement happens
after the replies, and the retry after the sales. Interruption inside commit,
an old cancellation arriving while sales are still running, authentication,
payment/refund coordination with a provider and a networked database remain
separate experiments.

Sources checked on 22 December: [SQLite transaction modes](https://www.sqlite.org/lang_transaction.html)
documents the possibility of BUSY on starting a write; [unique partial indexes](https://www.sqlite.org/partialindex.html#unique_partial_indexes)
describe uniqueness limited to selected rows; [UPSERT](https://www.sqlite.org/lang_upsert.html)
describes the skipped insert on a uniqueness violation; [isolation](https://www.sqlite.org/isolation.html)
documents visibility between independent connections. For the design
principle, see Martin Kleppmann, *Designing Data-Intensive Applications*,
first edition, chapter 12, “Correctness”. The ticket IDs, HTTP fixture and
controlled schedules are original.
