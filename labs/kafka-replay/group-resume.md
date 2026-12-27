# The group's saved position is different from the database's

The checkout should charge A=19 and D=9. Reader A dies; reader B joins
its Kafka group. Which starting positions should B use? This extends the
[durable restart lab](durable-restart.md): there is now a real assignment
from Kafka, and two independent stores of progress.

| Offset | Partition 0 | Partition 1 |
| --- | --- | --- |
| 0 | A=17 | D=8 |
| 1 | A=19 | D=9 |

A reads and atomically saves both offset-0 records and their next positions
in SQLite. It also fetches partition 0, offset 1. We inject the mistake:
A explicitly commits Kafka positions `[2,0]` (including the deliberately stale
zero for partition 1), then exits before saving
A=19. SQLite still has positions `[1,1]` and the old prices. The values in
brackets are the next offsets in partition order, not the last applied ones.
The broker is still running and retains every record.

## Predict before running

1. If B uses the Kafka group's committed offsets, which records can it
   receive? Which was already applied? Which is missing? What are both
   final database checkpoints and prices?
2. If B instead uses SQLite positions, answer the same questions. Why does
   B reach both broker ends even in the first case?
3. Append partition 1's next record D=10 during the restart. Predict what
   changes and what stays wrong in the first case.

## Run the experiment

Use a disposable local Apache Kafka 4.1.1 cluster, Java 21 and Python 3.10+.
Follow the pinned archive/checksum and startup instructions in
[durable-restart.md](durable-restart.md#run-on-a-disposable-broker). With
ports 9092/9093 available, run the broker in the first terminal. From this
repository in a second terminal and an active Python virtual environment:

```sh
python3 -m pip install confluent-kafka==2.12.2
python3 -u labs/kafka-replay/group_resume.py --trust-broker
python3 -u labs/kafka-replay/group_resume.py
python3 -u labs/kafka-replay/group_resume.py --trust-broker --append-d10
python3 -u labs/kafka-replay/group_resume.py --append-d10
```

The two `--trust-broker` commands are deliberate failures (exit 1 from the
checkout price assertion). The two repaired commands must exit 0. Each
case creates its own temporary topic and database; stop your disposable
broker when finished. Do not run these commands against a shared or
production broker. The script accepts only a single loopback bootstrap
address; the broker must also advertise loopback listeners.

Read `old_reader` first: A subscribes, waits for its real group assignment,
saves the two baseline prices, fetches A=19, performs the injected bad Kafka
commit, checks it by asking the broker, then exits immediately. B starts
only after the child has exited. It subscribes to the same group; it waits
for Kafka's assignment callback. If it leaves the assignment unchanged,
the client library starts at the group's committed offsets. The repair
passes an explicit offset for every assigned partition to `assign`, using
that partition's SQLite position. B records actual fetched offsets, tests
each against the SQLite checkpoint, and waits for end-of-partition events
from both partitions. B does not commit offsets to Kafka; the script checks
that the broker checkpoints remain `[2,0]`. It reopens SQLite with a fresh
connection and checks the same saved rows. The test log sorts the observed records by partition
and offset; it does not claim the broker delivers partitions in that order.

[Captured runs](group-resume-output.txt) compare the four schedules.

## Compare your answer

| Starting source | B receives (p:offset) | SQLite next | Saved prices |
| --- | --- | --- | --- |
| Kafka [2,0] | 1:0 (skip), 1:1 (save) | [1,2] | A=17, D=9 |
| SQLite [1,1] | 0:1, 1:1 (save both) | [2,2] | A=19, D=9 |
| Kafka + D=10 | 1:0 (skip), 1:1, 1:2 | [1,3] | A=17, D=10 |
| SQLite + D=10 | 0:1, 1:1, 1:2 | [2,3] | A=19, D=10 |

In the faulty case B never gets partition 0 offset 1. The check for a
previously processed offset can skip a repeated record but it cannot
recover a record that was never delivered. Kafka's end indicates the
consumer read to the current end, not the database has applied every
record. With no new partition-0 record, even the dense-log gap check in
`apply` cannot detect the missing change. The final price assertion can.

The database stores the effect and its checkpoint together. It is the
chosen source of replay progress, not the group's broker checkpoint. In a
real deployment every new owner needs access to a consistent checkpoint.
The log may have gaps (e.g. compaction); the dense-offset equality check
here is deliberately specific to the test input. This exercise does not
establish that a stale owner cannot still write, nor that the handoff will
survive broker loss, multiple replacement contenders, inaccessible
storage or continuous changes. See the [fenced bill](fenced_bill.md) for
the separate old-owner problem.

## References

- [Kafka 4.1 Consumer API — Storing Offsets Outside Kafka](https://kafka.apache.org/41/javadoc/org/apache/kafka/clients/consumer/KafkaConsumer.html) explains why an external result and its checkpoint can be kept together and how to resume on assignment.
- [Confluent Python Consumer.assign](https://docs.confluent.io/platform/current/clients/confluent-kafka-python/html/index.html#confluent_kafka.Consumer.assign) accepts assigned topic partitions with initial offsets.
- [SQLite atomic commit](https://sqlite.org/atomiccommit.html) describes commit of multiple changes together.
- Martin Kleppmann, *Designing Data-Intensive Applications*, first edition, Chapter 11 (stream processing and fault tolerance).
