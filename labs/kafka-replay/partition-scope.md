# Which partition keeps the latest price?

[Return to lesson 4](../../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-4).
The shop sells item C for 9, then changes its price to 11. The checkout needs
to rebuild the current price list from the retained Kafka records. It should
get 11 whichever partition it reads first.

## Predict before running

Here are the original records, grouped by the partition they are written to.
Offsets number records inside that partition only. W and Q are unrelated
items, each with a price of 1 followed by 2. They are controls: if their old
prices disappear, we can see that the cleaner has worked in both partitions.

| Partition | Correct routing | Broken routing |
| --- | --- | --- |
| 0 | C=9, C=11, W=1, W=2 | C=9, W=1, W=2 |
| 1 | Q=1, Q=2 | C=11, Q=1, Q=2 |

Kafka compacts one partition at a time. Which C records can it remove in
each case? Starting with an empty map, read partition 0 in offset order,
then partition 1 in offset order. Replace a price whenever its item code
appears. Repeat with partition 1 first. Predict C in all four cases.

## Run on a disposable Kafka broker

Use the single loopback Kafka 4.1.1 cluster from the
[consumer handoff setup](handoff.html), not an existing data cluster.
Python 3.11+ and the pinned Kafka client are needed. Save
[partition_scope.py](partition_scope.py), [durable_restart.py](durable_restart.py)
and [group_resume.py](group_resume.py) in the same directory.

```sh
python3 -m pip install confluent-kafka==2.12.2
python3 partition_scope.py
python3 partition_scope.py --split-key
python3 partition_scope.py --new-price 12
python3 partition_scope.py --split-key --new-price 12
```

If your disposable broker uses a different port, supply
`--broker 127.0.0.1:PORT` to each command. The experiment sets the topic's
cleanup policy to compact, a one-second segment age and a low dirty ratio.
After writing the prices it waits briefly and appends a different marker to
each partition, which rolls the segment. It retries the scans until it
observes exactly the expected retained rows in both partitions. The
90-second cleaning wait (plus the final bounded scan) is a test deadline,
not a promise about how soon Kafka cleans in production. A timeout is a
failed experiment, not evidence that compaction occurred.

## Check the failure and repair

With both C updates in partition 0, the cleaner can discard C=9. Only one
C=11 remains across both partitions, so both replays give 11. With the key
split, C=9 is the newest C in partition 0 and C=11 the newest C in
partition 1. Both can survive. The broken run produces 11 reading 0 then
1, but 9 reading 1 then 0, because the later map assignment wins. Its final
business assertion fails on purpose. Look at the retained rows: W=1 and
Q=1 are absent, while C=9 and C=11 remain. That separates a split routing
bug from simply not waiting for cleaning.

Change only the new price to 12, and repeat: correct routing gives 12 in
both orders; split routing gives 12 and 9. The source checks the actual
broker offsets, retained records and both computed prices. Each run creates
a unique topic and attempts to remove it on exit.

This is a fixed, manually assigned two-partition fixture (no consumer group
handoff, no writes during the scan). It does not claim Kafka imposes a
global read order. In a real keyed state stream, keep updates and deletion
markers for each key in the same partition. Moving a key across partitions,
including after a partition-count change, needs a migration or versioning
policy that defines which value wins. An unrelated wall-clock timestamp
is not automatically such a policy. A deletion marker in one partition
cannot remove a value in another partition during compaction.

[Captured output for all four runs](partition-scope-output.txt) includes exact offsets, both replay results and the two intentional business assertion failures.

Reference: [Apache Kafka 4.1 design — log compaction](https://kafka.apache.org/41/design/design/#log-compaction).
