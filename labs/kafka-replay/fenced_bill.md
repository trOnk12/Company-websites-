# Can an old consumer still write after losing its partition?

Continue from the [Kafka practice exercise](/course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-9).
The previous billing lab stopped a consumer process. Here the old reader
remains alive, holds a fetched record and loses its Kafka assignment
because it stops polling. PostgreSQL must refuse a late write once its
own ownership record changes. The test uses two independent Kafka consumer
clients in one Python process, three separate PostgreSQL TCP sessions and
a controller connection. Each scenario creates its own topic, group and
database schema. This is not a two-host deployment or broker failure test.

## 1. Predict the two waits

Two partitions hold these events. A and B initially own one each, as
reported by their actual Kafka assignments; the partition numbers may
switch. The bill starts at 10.

| Partition originally assigned to | Offset | Event | Addition |
|---|---:|---|---:|
| A | 0 | E6 | 4 |
| A | 1 | E7 | 3 |
| A | 2 | E9 | 2 |
| B | 0 | E8 | 5 |

First A starts a SQL transaction for E6. It inserts the receipt and updates
the bill, but does not commit yet. B starts its transaction for E8; it
inserts a different receipt and tries to update the same bill row.
Predict the amount another connection sees before A commits. Who must
wait for whom? After both commit, predict the amount and the two next
offsets Kafka stores.

Next A reads E7 and stops calling poll. B eventually receives the partition
and the same record; A has not advanced that partition's saved offset.
The two readers hold different tokens for the same partition:
A retains its old token (A, 1); B is installing (B, 2).

B starts the ownership change:

```sql
UPDATE ownership
SET owner = 'B', epoch = epoch + 1
WHERE partition = :old_partition AND owner = 'A' AND epoch = 1
RETURNING epoch;
```

The `:old_partition` marker stands for the partition number actually assigned
to A. The Python runner supplies it as a bound parameter.
Before B commits, A tries a locking read:

```sql
SELECT owner, epoch
FROM ownership
WHERE partition = :old_partition
FOR UPDATE;
```

Predict the row returned after B commits. Should A insert E7? What happens
if A ignores the difference between the returned pair and its old token?
Keep the record-ID uniqueness rule in both versions.

## 2. Run the fixed experiment

Prerequisites: Python 3.10+, a disposable Kafka 4.1.1 broker and a disposable
PostgreSQL 17 database reachable over TCP. **Never use production services
or data.** The broker must permit creating and deleting topics and consumer
groups; the database user must be allowed to create schemas and must be able
to see locks of its own sessions. Use a user with privileges confined to
your lab. The script creates only uniquely named lab resources and drops them
when it finishes. If killed, it may leave its own schema, topic or group.

Follow the [local Kafka setup](handoff.html#run) through broker startup.
Leave Kafka running. Start an existing local disposable PostgreSQL 17
installation and create a database for the lab. If your local administrator
role has database-creation permission, e.g.:

```sh
createdb -h 127.0.0.1 -p 5432 -U YOUR_LAB_USER YOUR_LAB_DATABASE
```

Replace the user, database, host and ports with your lab values. Use the
normal PostgreSQL password file or local authentication method; do not
put real credentials in commands, reports or shared notes. The Kafka setup
uses an unauthenticated loopback listener for this isolated lab only.

Save [fenced_bill.py](fenced_bill.py) in a new directory. Its two drivers are
pinned for reproduction:

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install 'confluent-kafka==2.12.2' 'psycopg[binary]==3.2.10'
export LAB_KAFKA='127.0.0.1:9092'
export LAB_DSN='host=127.0.0.1 port=5432 dbname=YOUR_LAB_DATABASE user=YOUR_LAB_USER'
python fenced_bill.py
```

The SQL connection explicitly selects Read Committed isolation. The two
locks are observed from a third connection using `pg_blocking_pids`;
the returned process IDs are PostgreSQL server sessions, not Kafka client IDs.
A real blocking relationship is required before either transaction releases
its lock; timing alone is not taken as evidence.

The first wait is B's event update waiting for A's bill-row update. The
second is A's locking ownership read waiting for B's epoch update. In
Read Committed, the locking read waits for the competing change to finish
and returns the current matching row. Holding that lock through the receipt
insert and bill update makes the token comparison part of the same
transaction as the effect. Each new receipt records its writer and epoch.
If the pair differs, no effect is written and no Kafka offset is advanced.

A's max poll interval is 15 seconds; B's is 60 seconds. The client leaving
the group is expected in the test. The next assignment is observed, not
assumed after a sleep. The run verifies B owns both partitions, reads E7
at offset 1 and sees both saved offsets at 1. The elapsed time depends on
broker and client scheduling; it is not a production failover target.

## 3. Break it on purpose

```sh
python fenced_bill.py --mutate ignore-epoch
```

This changes one decision: the old worker still waits for the locking
read but ignores the mismatched token. Keep the receipt-ID uniqueness
constraint and the bill update in one SQL transaction. Does the final
bill reveal the error?

The broken run must exit nonzero with:

```text
FAIL: stale owner wrote E7 despite epoch change
```

The repaired run exits zero. It checks the exact receipts, intermediate
bill, ownership rows, new owner's result and saved offsets. Run the
normal command again to restore the check. Never disable Python assertions
with `-O`.

## 4. Compare the expected results

| Observation | Guarded | Ignore token |
|---|---|---|
| A's old write after epoch 2 commits | rejected | applied |
| Bill after A's attempt | 19 | 22 |
| B's E7 transaction | applied | duplicate |
| E7 receipt writer/epoch | B / 2 | A / 1 |
| Final bill | 24 | 24 |
| Final receipt IDs | E6, E7, E8, E9 | E6, E7, E8, E9 |
| Next offset (A's former, B's original) | 3, 1 | 3, 1 |

A duplicate receipt must match its original partition and amount. The
test fails rather than silently accepting a different payment as a replay.
The final total alone cannot identify the unauthorized writer: keep
provenance and the attempted action's result.

### Measured on 24 December 2026

Two normal runs and two deliberately broken runs on Kafka 4.1.1
(revision be816b82d25370ce), PostgreSQL 17.6, JDK 21, psycopg 3.2.10,
confluent-kafka 2.12.2 and librdkafka 2.12.1. Both servers listened on TCP
loopback. All four runs used fresh topics, groups and schemas; the two
normal runs exited zero, and both mutants exited 1 on the intended stale
writer assertion after completing the other checks.

| Run | B gets held record after (ms) | Bill after old attempt | E7 writer | Final bill | Exit |
|---|---:|---:|---|---:|---:|
| Guarded 1 | 16,630 | 19 | B / 2 | 24 | 0 |
| Broken 1 | 15,938 | 22 | A / 1 | 24 | 1 |
| Guarded 2 | 15,746 | 19 | B / 2 | 24 | 0 |
| Broken 2 | 16,323 | 22 | A / 1 | 24 | 1 |

All eight blocking observations identified the expected blocker in
PostgreSQL. For example, in guarded run 1, session 1619 waited for 1618 on
the bill; after A lost its partition, session 1618 waited for 1619 on the
ownership row. The [raw reports](fenced_bill_evidence.json) retain all four initial runs
and three final-runner cases below, both blocking relationships for each run,
intermediate and final receipts and both next offsets. The elapsed time is an observation of this configured
poll timeout and reassignment, not a latency or availability benchmark.

## 5. Explain the boundary

The ownership check protects SQL effects against a superseded database
token. The lab permits a trusted replacement to install epoch 2 after
Kafka has assigned the partition to it. Kafka does not update the database
row automatically. If A holds the row lock first, B cannot commit a new
epoch until A finishes. A SQL effect before the database ownership change
may therefore be valid even after Kafka has reassigned the partition.
The database and Kafka commits are independent; replay still needs the
receipt guard.

### Transfer: reverse the ownership lock order

In the first schedule, B installs the new epoch and A waits. Change just
that order. A still holds E7 after B receives the partition, but gets the
ownership-row lock while its database token (A, 1) is still current.
A's SQL transaction writes E7 and keeps the lock. B now tries to update
the ownership row.

Before running, predict which PostgreSQL session waits, whose token is
current while it waits, who writes E7, and whether B adds 3 again after
installing epoch 2. Compare the final record with the broken claim-first
case. Can the identical writer and bill tell you whether the order was valid?

```sh
python fenced_bill.py --old-first
```

The expected result is that B waits for A, not the other way around. The
database still reports A/1 and the committed bill 19 as B waits. A commits
E7 under the still-current token. B installs its new token and sees the
existing receipt, so its replay does not add 3 again. E7 has writer A/1,
the bill is 24 and the offsets remain 3/1. This is valid for this database
contract: the old write precedes the database ownership change even though
Kafka already gave the partition to B. The broken claim-first run instead
allows A to write after B's database claim commits. The same final receipt
cannot distinguish those two schedules without the locking order and
intermediate evidence.

**Verification, 24 December 2026.** The final runner was executed on a
newly initialized local Kafka 4.1.1 and PostgreSQL 17.6 pair. Normal and
mutant claim-first runs reproduced the first four results; the old-first
run passed too. Each used its own topic, group and schema.

| Final runner schedule | Ownership lock waiter | E7 writer | B's E7 effect | After old attempt | Final bill | Exit |
|---|---|---|---|---:|---:|---:|
| Claim first, guard | A | B / 2 | applied | 19 | 24 | 0 |
| Claim first, ignore epoch | A | A / 1 | duplicate | 22 | 24 | 1 |
| Old first, guard | B | A / 1 | duplicate | 22 | 24 | 0 |

In the old-first run, PostgreSQL session 1665 waited on 1664 in both
the first bill conflict and the later ownership conflict. The old token
and original committed bill were observed before releasing A's lock.
All six blocking checks passed. In the JSON report, the field
`stale_outcome` names the former Kafka member's attempted SQL effect:
under old-first it is not a stale database token, so `applied` is correct.
The schedule and actual blocker/waiter relationship distinguish this
valid A/1 receipt from the deliberately unauthorized A/1 receipt.

A real deployment needs an authenticated mechanism by which only the
legitimate owner can install or recover a token, crash-safe claim/retry
rules, short bounded transactions, and a strategy for effects outside
PostgreSQL. This lab has no broker or database failover, no multi-host
deployment, no multi-owner claim race and no external payment gateway.
It verifies a particular controlled overlap, not a general exactly-once
guarantee.

### References

- [Apache Kafka 4.1 consumer configurations](https://kafka.apache.org/41/configuration/consumer-configs/#max.poll.interval.ms) — maximum interval between consumer polls and group reassignment.
- [Apache Kafka 4.1 delivery semantics](https://kafka.apache.org/41/design/design/#message-delivery-semantics) — consuming records again when an offset is not committed.
- [PostgreSQL 17 Read Committed](https://www.postgresql.org/docs/17/transaction-iso.html#XACT-READ-COMMITTED) — waiting for concurrent updates and returning the updated matching row.
- [PostgreSQL 17 row-level locking](https://www.postgresql.org/docs/17/explicit-locking.html#LOCKING-ROWS) — row locks held until transaction end.
- [PostgreSQL 17 system information functions](https://www.postgresql.org/docs/17/functions-info.html) — `pg_blocking_pids` locates sessions blocking another session.
- Gwen Shapira et al., [*Kafka: The Definitive Guide*, 2nd edition, chapter 4](https://www.oreilly.com/library/view/kafka-the-definitive/9781492043072/ch04.html) — consumer groups and offsets. The stale-writer exercise and data here are original.
