# The price is wrong after restarting the Kafka reader

A checkout expects **A=19 and C=6**, with D removed. The price reader stores
its small catalogue in SQLite. Kafka still has the change to A after
the reader's process dies. Why would the replacement skip it?

| Partition | Offset 0 | Offset 1 | Offset 2 |
| --- | --- | --- | --- |
| 0 | A=17 | A=19 | |
| 1 | D=8 | Remove D | C=6, written while the reader is down |

The reader first saves both records at offset 0. Its local positions are
`[1, 1]`, ordered by partition number. A position names the **next** record
to read in that partition. The crash happens while saving partition 0,
offset 1. Partition 1 is left alone until the replacement starts.

## Predict the restart

For each case, write the two positions and the two prices a fresh connection
will see. Then list every partition and offset the replacement will apply.
Keep the same broker records for all cases.

1. The reader saves position 2 for partition 0, commits, then exits before
   writing A=19.
2. The reader saves position 2 and A=19 in one transaction, then exits before
   committing.
3. The reader commits the same transaction, then exits.

All three runs eventually reach positions `[2, 3]`. Check which one still
charges 17 for A and explain why completing partition 1 cannot fix it.

## Run on a disposable broker

Download the Apache Kafka 4.1.1 release archive, compare it with the published
checksum, and extract it. Run the following in a fresh extracted directory
on a machine with Java 21 and ports 9092 and 9093 free. Copy
[course-broker.properties](course-broker.properties) into that directory. Its
data directory is relative to the current directory and must be fresh.

```sh
bin/kafka-storage.sh format --standalone -t "$(bin/kafka-storage.sh random-uuid)" -c course-broker.properties
bin/kafka-server-start.sh course-broker.properties
```

From the repository root in another terminal, with an active Python 3.10+
virtual environment:

```sh
python3 -m pip install confluent-kafka==2.12.2
python3 -u labs/kafka-replay/durable_restart.py
python3 -u labs/kafka-replay/durable_restart.py --split-commit
```

The program creates and removes a unique two-partition topic per case. It
creates a fresh SQLite file, starts a child reader, and uses an immediate
process exit at the selected point. The broker stays up. The parent is a
new consumer with an independent SQLite connection. It takes each
partition's starting offset from the committed SQLite rows. It asks the
broker for the offset bounds. If the saved position equals the test's end,
it skips the empty range. For a nonempty range it assigns the partition at
the saved offset. Automatic broker commits are disabled.
The retained records are tiny and bounded for this drill.

[Recorded terminal run](durable-restart-output.txt). The fixed cases exit 0.
The deliberate split exits 1 on the assertion for the **prices**, even
though the assertion for the final **positions** passes. Stop the
disposable broker from its terminal once you finish.

## Check the evidence

| Crash point | Reopened positions and prices | Records applied by replacement | Final prices |
| --- | --- | --- | --- |
| Split save | 2, 1 · A=17, D=8 | p1:1, p1:2 | A=17, C=6 |
| Before atomic commit | 1, 1 · A=17, D=8 | p0:1, p1:1, p1:2 | A=19, C=6 |
| After atomic commit | 2, 1 · A=19, D=8 | p1:1, p1:2 | A=19, C=6 |

The critical decision is the starting position the reader passes to
Kafka. Position 2 means partition 0's record at offset 1 is already
reflected in SQLite. The split save makes that statement false. The
atomic transaction keeps the row and its corresponding position in step.

## Change one assumption

Suppose partition 1 also has a later record setting C=7. Which offset
does that record get? Which final position changes? Can that extra record
fix the missing A=19? Add `--append-c7` to each command to check your answer.

The lab tests a local process exit on either side of commit. A broker restart,
ownership changes in a consumer group, OS or power loss, gaps from compaction
and sustained writers need their own tests.

## References

- [Apache Kafka 4.1 consumer API](https://kafka.apache.org/41/javadoc/org/apache/kafka/clients/consumer/KafkaConsumer.html) discusses saving offsets with results in a separate store.
- [Confluent Python Consumer.assign](https://docs.confluent.io/platform/current/clients/confluent-kafka-python/html/index.html#confluent_kafka.Consumer.assign) documents explicit starting offsets.
- [SQLite atomic commit](https://sqlite.org/atomiccommit.html) explains the rollback journal used by SQLite's standard rollback mode.
- Martin Kleppmann, *Designing Data-Intensive Applications*, first edition, Chapter 11, describes recovery of stream processing state.
