# Can a delayed ownership claim steal a recovered partition?

Continue from the [group resume lab](group-resume.md). The checkout should
have price 21 for item X. The durable checkpoint must make it possible for a
new group member to resume. A correct checkpoint is not enough if an older
request can acquire the database's right to write.

## Predict before running

| Kafka partition 0 offset | Price |
| --- | ---: |
| 0 | 17 |
| 1 | 19 |
| 2 | 21 |

The local SQLite row contains `(owner, epoch, next, price)`. `epoch` increases
with accepted claims. `next` is the next offset to apply. A token is the pair
`(owner, epoch)`; every price write must compare it to the row inside the
transaction that saves the price and position. A claim request carries the
epoch it expected when issued. That request does not acquire a new expected
value on retry.

1. A joins the group, claims the row from epoch 0 and saves offset 0. A fetches
   offset 1, closes its Kafka consumer (leaves the group), yet its application
   process still holds a fetched record and an intentionally delayed duplicate
   of its original claim: `(A, expected=0)`.
2. B receives a real group assignment and prepares claim `(B, expected=1)`.
   Predict the row when B exits before commit and when it exits after commit.
3. C is assigned by Kafka. C opens the same file, captures the actual current
   epoch and prepares a conditional claim. A's delayed claim tries to start a
   write transaction while C holds the write lock; the test observes SQLITE_BUSY.
   C commits; A retries the same delayed request. A first proves its old write
   token fails, then repeats the old claim. Predict its changed-row count.
4. Remove only the delayed claim's expected-epoch check. Can it issue a fresh
   token to A? Which worker saves offset 1, and does anyone save offset 2?

## Run on a disposable Kafka broker

Use Kafka 4.1.1, Java 21 and Python 3.11+ as described in the
[disposable broker setup](durable-restart.md#run-on-a-disposable-broker).
The script accepts a single loopback bootstrap address. The broker must also
advertise loopback listeners. Each scenario creates and removes a unique topic, uses a unique group name
and a fresh SQLite file. The broker may retain empty-group metadata until
its cleanup policy removes it; use a disposable broker. Do not use a shared or production broker.

In an active Python virtual environment, from the repository root:

```sh
python3 -m pip install confluent-kafka==2.12.2
python3 -u labs/kafka-replay/claim_recovery.py --crash before
python3 -u labs/kafka-replay/claim_recovery.py --crash after
python3 -u labs/kafka-replay/claim_recovery.py --crash before --allow-stale-claim
python3 -u labs/kafka-replay/claim_recovery.py --crash after --allow-stale-claim
```

The first two should exit 0. The last two intentionally exit 1 on the final
price assertion, after checking the exact wrong claim and write histories.
Stop your disposable broker when done.

The code uses real assignments through the consumer group's assignment
callbacks. A's process retains the actual fetched record while its consumer
is closed. B exits immediately inside its assignment callback, at the selected
SQLite commit boundary. C begins its own write transaction and waits until A's
zero-timeout SQLite connection has reported a real writer conflict. That
observes contention instead of inferring it from a sleep. C commits and waits before reading any further price records. A's old
write fails, then A's duplicate claim retries with the original expected epoch
and attempts the held price write if it obtains a token. Only then C passes the checkpoint's offset to the assigned consumer, reads exactly
records 1 and 2 and checks the result of each price write. A final fresh SQLite
connection checks the whole row and both history tables.

[Captured runs](claim-recovery-output.txt) compare the four schedules.

## Compare your answer

| B exit | Late claim condition | Reopened before C | C token | A's new token | Final row |
| --- | --- | --- | --- | --- | --- |
| Before commit | Present | A,1,1,17 | C,2 | None | C,2,3,21 |
| After commit | Present | B,2,1,17 | C,3 | None | C,3,3,21 |
| Before commit | Absent | A,1,1,17 | C,2 | A,3 | A,3,2,19 |
| After commit | Absent | B,2,1,17 | C,3 | A,4 | A,4,2,19 |

A's old token `(A,1)` fails even in the broken runs. The unconditional
claim manufactures a fresh token which then passes the token test. C has
actually received offset 2 but cannot save it. A safe claim requires the old
expected number to remain unchanged and to be checked inside the atomic
update. Saving a claim only changes owner/epoch; it never advances the
checkpoint. If B commits and exits before applying any price, C must still
resume at 1.

## What the proof does not cover

The fixture's controller issues claims after observed group assignments;
those requests are trusted inputs, not Kafka-issued cryptographic credentials.
An epoch comparison cannot prevent a stale worker from making up a fresh
expected number if arbitrary workers can submit claims. A deployed system must
validate who may issue them, capture the expected value at issuance, never
refresh it on a stale retry, and protect all effects with the token held
through the database transaction. A's consumer leaves explicitly; this
exercise does not reproduce a poll-timeout rebalance (see [the networked bill
lab](fenced_bill.md)). This is one partition, one local SQLite file, one
broker; broker failures, independent storage, conflicting *currently*
authorized claims, multi-partition ownership and sustained input remain open.
The dense offset check is specific to these records, not a general rule for
compacted Kafka logs.

## References

- [SQLite transaction control](https://www.sqlite.org/lang_transaction.html): a write transaction and contention on another writer.
- [Kafka 4.1 Consumer API — Storing Offsets Outside Kafka](https://kafka.apache.org/41/javadoc/org/apache/kafka/clients/consumer/KafkaConsumer.html): external result/checkpoint storage and resuming on assignment.
- [Confluent Python Consumer.assign](https://docs.confluent.io/platform/current/clients/confluent-kafka-python/html/index.html#confluent_kafka.Consumer.assign): explicitly supplying the assigned initial offset.
- Martin Kleppmann, *Designing Data-Intensive Applications*, first edition, Chapter 8 (fencing) and Chapter 11 (stream processing).
