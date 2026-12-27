# Kafka consumer handoff evidence

The [lab on the portal](https://pachulski.dev/labs/kafka-replay/handoff.html)
contains the setup, prediction and worked check. It uses a single Apache Kafka
4.1.1 broker and a classic consumer group. The broker and filesystem remain up
when the Java worker exits. The files are the effects being verified.

A starts at the beginning, saves offset 0, and writes the E7 receipt. With
automatic commits disabled, the fixture varies when it stops A and how it stores
the receipt. B joins the same group after A exits. Its offset reset policy is
`none`, so a missing group offset would fail the run.

| Case | Offset B reads from the broker | Records B receives | Final effect store |
| --- | ---: | --- | --- |
| Append before saving 1 | 0 | E7@0, E8@1 | E7, E7, E8 |
| One file per event before saving 1 | 0 | E7@0, E8@1 | E7, E8 |
| One file per event after saving 1 | 1 | E8@1 | E7, E8 |

Each group ended at offset 2. B checked its assignment and the saved offset
before applying effects, then read the offset back after its commit. The entry
point checks the file contents after B closes. Both workers share the same
temporary receipt directory. Separate repetitions create fresh topics and groups.

On 13 December 2026, the supplied configuration and final Java fixture passed
three full repetitions on OpenJDK 21.0.13.1 and Kafka 4.1.1 (broker revision
`be816b82d25370ce`). All nine handoffs matched the matrix.
Listing Kafka topics and groups after these runs found no lab topic or group.

The repaired file case checks one local effect per event. In an application
that updates a SQL total, insert the unique event ID and update the total in
one transaction. Broker failover, competing members already active at the time
of failure, and rebuilding a multi-partition keyed view are separate exercises.

## References

- [Apache Kafka 4.1 design](https://kafka.apache.org/41/design/design/#message-delivery-semantics) explains that after a failure before a position commit, “the first few messages it receives will already have been processed.” The fixture holds the broker and filesystem up to isolate that interval.
- [Kafka 4.1.1 client source](https://github.com/apache/kafka/blob/4.1.1/clients/src/main/java/org/apache/kafka/clients/consumer/KafkaConsumer.java) documents the distinction between the current position and the broker’s committed position, and the delivery implications of manual commits.
- [Java SE 21 `Files.createFile`](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/nio/file/Files.html#createFile(java.nio.file.Path,java.nio.file.attribute.FileAttribute...)) specifies that the check for existence and creation are atomic.
- Gwen Shapira et al., [*Kafka: The Definitive Guide*, 2nd edition, chapter 4](https://www.oreilly.com/library/view/kafka-the-definitive/9781492043072/ch04.html), explains consumer groups and committed offsets. This exercise runs both crash boundaries against a pinned broker.

## Rebuild a dated price list

The [price lab](https://pachulski.dev/labs/kafka-replay/rebuild.html) has the setup,
expected observations and commands. The browser replays a fixed table. The two
Java programs use the disposable loopback broker from the handoff lab. Download
both sources into the unpacked Kafka distribution and run with JDK 21.

```sh
javac -proc:none -cp 'libs/*' Rebuild.java Compaction.java
java -cp 'libs/*:.' Rebuild
java -cp 'libs/*:.' Rebuild --same-count
java -cp 'libs/*:.' Compaction
java -cp 'libs/*:.' Compaction 7
```

On 20 December 2026 each of the four scenarios passed three times with fresh
topics on Kafka 4.1.1 (be816b82d25370ce), OpenJDK 21.0.13.1 and ECJ targeting
Java 21. The command above uses javac for learners. Read the ends in P0, P1,
P2 order. A dash in the table means the key is absent.

| Run | End offsets, exclusive | A | B | C | D |
| --- | --- | --- | --- | --- | --- |
| New ends used for noon | 4, 3, 1 | 15 | 5 | 11 | 6 |
| New ends, only C changed | 4, 2, 0 | 15 | – | 11 | – |
| Both repaired reports | 3, 2, 0 | 15 | – | 9 | – |

Each run asserted a second reader could start at 3, 2, 0 and recover the
matching live row. Changing the repair call to pass live instead of cut
produced `AssertionError: Wrong report {A=15, C=11}` with --same-count.
Restoring cut passed. The writer paused for capture, every key stayed in
one partition and the history was intact. This is a manually assigned
reader with one record per poll. Concurrent writers would need a separate
consistency argument. No SQL destination or group handoff runs in this test.

### Observe actual compaction

One fresh partition per trial. C is written at offset 1 and updated at 2.
The topic uses compact, segment.ms 1000 and min.cleanable.dirty.ratio 0.01.
D at 3 triggers a segment roll. The reader retries until offset 1 is gone,
with a 90-second wait budget and a separate bound on each read. A timeout
fails the run. Selected output from one run of each variant follows.

```text
Saved before cleaning, end 2: {0=A=15, 1=C=9}
After cleaning, end 4: {0=A=15, 2=C=11, 3=D=6}
Same end 2 after cleaning: {0=A=15}
PASS: saved copy still has C=9
Saved before cleaning, end 2: {0=A=15, 1=C=7}
After cleaning, end 4: {0=A=15, 2=C=11, 3=D=6}
Same end 2 after cleaning: {0=A=15}
PASS: saved copy still has C=7
```

The same retained records are compatible with two noon prices. The separate
copy survives only inside this process. A production archive needs durable
storage and a tested retention policy. Expiry of a deletion marker and
recovery from a durable snapshot remain separate checks.

## Repeat a shipment charge in PostgreSQL

Use the [guided SQL exercise](https://pachulski.dev/labs/kafka-replay/receipt.html)
and [receipt.sql](receipt.sql). With a fresh connection to a disposable database
run `psql -X -d course_lab -f receipt.sql`, substituting the database name.
Three final runs on PostgreSQL 17.6 with psql 17.12 each gave these six checks.

| Trial | Bill | Receipt rows |
| --- | ---: | ---: |
| A. Repeat an unguarded addition | 16 | 0 |
| B. Save the ID alone, then retry | 10 | 1 |
| C. Discard the unfinished receipt | 10 | 0 |
| C. Retry the pair | 13 | 1 |
| D. Deliver E7 again | 13 | 1 |
| E. Deliver E8 for the same amount | 16 | 2 |

Removing the WHERE EXISTS condition failed B with 13 and one receipt instead
of 10 and one. The script asserts the wrong intermediate outcomes too, so a
broken demonstration fails. The paired statement and the database are real.
ROLLBACK models lost uncommitted work. Delivery order is scripted. No Kafka
group or network failure is part of this SQL run.

Sources for the two labs include the Apache Kafka 4.1 consumer, design and
topic configuration documentation linked in the price lab, Shapira et al.,
*Kafka: The Definitive Guide*, 2nd ed., chapter 4, and PostgreSQL 17's
transaction and INSERT documentation linked from the SQL lab. The prices,
bills and experiments are original examples.

## Keep the bill correct when an active peer takes over

The [sixth Kafka practice lesson](https://pachulski.dev/course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-6)
asks for predictions. Follow the [active-peer lab](handoff.html#active-peer)
to start a disposable local Kafka 4.1.1 broker, then copy both
`ActivePeer.java` and `shared_bill.py` into the unpacked Kafka directory.
JDK 21, Python 3.9+ and SQLite 3.24+ are required. No extra SQL driver is needed.

```sh
javac -proc:none -cp 'libs/*' ActivePeer.java
java -cp 'libs/*:.' ActivePeer
```

The optional argument is the local broker port. Each case creates a new
two-partition topic, group and temporary SQLite database. A is a separate
Java process. B joins the group while A is alive. The code waits until they
each own one partition before publishing. E8 adds 5 in B and commits offset
1 before A adds E7's 3. A halts after the SQL transaction, on either side of
its Kafka offset commit. Kafka reassigns A's partition to the already active
B, which keeps polling. B checks both checkpoints before replaying E7 or
reading E9. The original partition numbers may change. The event IDs and
amounts do not.

| Rule | A's checkpoint at exit | B's received IDs | Final bill | Final offsets (A, B) |
| --- | --- | --- | --- | --- |
| Add regardless of receipt insert | 0 | E8, E7, E9 | 23 | 2, 1 |
| Add only on new receipt | 0 | E8, E7, E9 | 20 | 2, 1 |
| Add only on new receipt | 1 | E8, E9 | 20 | 2, 1 |

All three runs retain the same receipts: E7=3, E8=5, E9=2.
In the first run the count of three receipts and both final offsets conceal
the extra addition. The SQL writes commit together, but the unsafe version
ignores the result of the receipt insert. Here is a trace from the safe run:

```text
Both active: A=0 B=1, checkpoints 0/0
B partition=1 offset=0 id=E8 receipt/new-addition=1 1
A partition=0 offset=0 id=E7 receipt/new-addition=1 1
A exits after SQL commit, offset checkpoint 0
Same B now owns both partitions; A checkpoint=0 B checkpoint=1; total=18
B partition=0 offset=0 id=E7 receipt/new-addition=0 0
B partition=0 offset=1 id=E9 receipt/new-addition=1 1
B received [E8, E7, E9], final checkpoints A=2 B=1; E7=3 E8=5 E9=2; total=20
```

On 21 December 2026, two complete runs passed using Kafka 4.1.1, OpenJDK
21.0.13.1, Python 3.12.16 and SQLite 3.55.0. The mutated program failed
on the guarded run with "incorrect receipt/addition for E7" (0 new
receipts and 1 addition).

Test the guard by replacing the `added = ...` line in a copy of
`shared_bill.py` with `added = 1`. The repaired case must reject E7's
second addition. Restore the code. The run deliberately orders application
writes and uses a single broker on loopback. A networked SQL database with
concurrent writers, stale ownership of work during a rebalance and broker
failure require additional tests. This is a local SQLite effect, not a
payment processor or a distributed exactly-once transaction.

- [Kafka 4.1 delivery semantics](https://kafka.apache.org/41/design/design/#message-delivery-semantics).
- [SQLite transaction](https://www.sqlite.org/lang_transaction.html) and [UPSERT](https://www.sqlite.org/lang_upsert.html).
- Martin Kleppmann, *Designing Data-Intensive Applications*, first edition, chapter 11, stream processing and fault tolerance.

## Rebuild a cache after a deletion marker expires

[Lesson 7](https://pachulski.dev/course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-7)
and the [expired-deletion exercise](rebuild.html#expired-delete) reuse the
price-list model from lesson 4. With the disposable broker started, compile
`TombstoneExpiry.java` with the Kafka 4.1.1 libraries and run it without
arguments, then again with argument `7`. A second argument optionally selects
a different local broker port. Each run creates and deletes its own topic.

The program proves that a reader saved A=15, B=4 at next offset 2, reads
the B deletion at 2 before cleaning, and later sees neither B record in a
complete scan from 0 to a captured exclusive end. The writer is idle during
each scan. Short segment rolls plus repeated C=6 updates let the real cleaner
revisit the earlier records. A timeout is a failed observation, not proof.

| Original B | Resume when deletion still readable | Resume after disappearance | Empty rebuild from 0 |
| --- | --- | --- | --- |
| 4 | A=15 | A=15, B=4, C=6 | A=15, C=6 |
| 7 | A=15 | A=15, B=7, C=6 | A=15, C=6 |

In three runs on 21 December 2026 (Kafka 4.1.1, JDK 21, local KRaft
broker), every run observed the old value disappear before the marker did.
Both B records were absent by the scan ending at 8. This end is observed,
not guaranteed. Starting with an empty map at the saved offset 2 also
skips A. The code asserts the full contents of all three reconstructed maps.
The deliberately unsafe resume advances to the same end as the repair.

This is not a live-service cutover protocol. A topic that also deletes by
time or size may no longer cover every live key. A rebuild that overlaps
cleaning might read an older value and miss its deletion. Production needs
a bounded, validated rebuild or an authoritative snapshot plus sufficient
retained changes, a consistent handover of state with offsets, and coverage
of live writes. Kafka does not promise deletion exactly at the configured
retention time. See the [compaction guarantees](https://kafka.apache.org/41/design/design/#what-guarantees-does-log-compaction-provide)
and [topic configuration](https://kafka.apache.org/41/configuration/topic-configs/#delete.retention.ms).
For broader log-based recovery reasoning, see Martin Kleppmann,
*Designing Data-Intensive Applications*, first edition, chapter 11.

## Replace a live price cache without regressing its position

[Lesson 8](https://pachulski.dev/course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-8)
and the [live rebuild exercise](rebuild.html#live-rebuild) continue the same
price history. With the disposable broker started, compile and run:

```sh
javac -proc:none -cp 'libs/*' LiveRebuild.java
java -cp 'libs/*:.' LiveRebuild
java -cp 'libs/*:.' LiveRebuild 21
java -cp 'libs/*:.' LiveRebuild 19 9092 --unsafe-switch
java -cp 'libs/*:.' LiveRebuild 19 9092 --unsafe-writer
```

The program creates and removes its unique temporary topic. It pauses a
replacement reader after offset 0, waits for a separate worker to write
and apply offsets 4–6 to the active view, then finishes the initial
four-record replay. It next catches the candidate up to 7, deliberately
writes and applies offset 7 before the comparison, and tests the result.
Both readers fetch actual Kafka records. The serving state is a Java
reference to an immutable map and its matching next offset, not a network
service or disk database.

| Point | Active view | Candidate |
| --- | --- | --- |
| First replay finished | 7: A=17, D=8 | 4: A=15, C=6 |
| Attempted switch | 8: A=19, D=8 | 7: A=17, D=8 |
| Retry caught up | 8: A=19, D=8 | 8: A=19, D=8 |
| After D removed | 9: A=19 | Installed view at 8 remains immutable |

On 21 December 2026 three executions on Kafka 4.1.1 and JDK 21 passed
(19, 21, 19 as the late price). In the 21 case the final price is 21.
The unsafe switch failed with
`AssertionError: Stale cutover accepted: 7 {A=17, D=8}`.
The program also asserts that an earlier request's view remains unchanged
after later updates. The browser model separately tests the mixed
map-from-7/checkpoint-8 failure. It is not a second broker run.

The two readers deliberately retain every record for a short test, and
the scan rejects missing offsets. Valid compaction gaps require a different
reader, and expiry concurrent with scanning must be addressed separately.
The schedule proves one coordinated, in-process handover with a real
partition, not durability, fault tolerance under process death, availability
under sustained load, or cross-partition consistency. A production candidate
needs independently verified state against a trusted boundary, bounded
comparison retries, and either a durable transaction coupling the state and
checkpoint or an explicitly recoverable snapshot scheme. The same guard
must govern every publisher; another process cannot coordinate by using
this Java object.

- [Kafka 4.1 compaction guarantees](https://kafka.apache.org/41/design/design/#what-guarantees-does-log-compaction-provide).
- [Java 21 AtomicReference](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicReference.html).
- Martin Kleppmann, *Designing Data-Intensive Applications*, first edition,
  chapter 11, stream processing.

### Reverse race

At next 9 the installed view has A=19. The active reader fetches B=4 at
offset 9 and prepares a view with next 10, A=19 and B=4, but a latch holds
that publication. The replacement reads the same record plus A=23 at
offset 10 and installs next 11, A=23 and B=4. Release the active writer.
Predict what it will publish if it uses an unconditional set and if it
compares against the exact reference from next 9.

The unguarded writer overwrites the newer view with next 10 and A=19.
The guarded writer cannot replace it, because the reference no longer
matches. The current view already includes its offset 9, so the active
reader discards that pending publication. If it had a higher end to reach,
it would read from the newly installed view and try again. A request
holding a previous immutable view may finish against that view; it must
not publish that view as new state.

Repeat with 21 as the late price. The guarded next 11 remains A=23, B=4;
a stale next 10 would have A=21, B=4. The latches force the two schedules
without relying on sleep timing. This is still one JVM with a fixed
history and a disposable broker; disk persistence and concurrent broker
failure are separate tests.

[Captured run on 27 December](live-rebuild-reverse-output.txt): both late
prices (19, 21) passed, the unsafe writer failed with next 10 and A=19,
and the earlier unsafe switch still failed with next 7. All temporary
topics were removed.

Now [stop the writer between the position and price saves](checkpoint.md). Then [restart against a live two-partition broker](durable-restart.md) and check which offsets the new process actually applies.
Reopen the SQLite file and predict why two of six runs reach position 9 with the wrong prices.

## Refuse a stale owner at the networked database

Continue the live-peer example with the [fenced billing experiment](fenced_bill.md).
On Kafka 4.1.1 and PostgreSQL 17, two independent clients contend on a
shared bill row; after a poll timeout, the surviving client changes a
partition's database ownership token while the old client waits for the
row lock. Removing only the token check leaves the correct final bill but
the wrong writer for E7. The guide contains the exact schedule, prediction,
repair and repeatable commands.

## Resume a group from the database, not the broker

The [group resume exercise](group-resume.md) extends the durable two-partition
restart with an actual Kafka group. Two opposite checkpoint errors in the
broker cause the replacement to skip a new price and receive an old one.
Predict both deliveries, then give the consumer SQLite’s saved starting
positions in the assignment callback. The lab checks the actual received
records, the unchanged broker checkpoints and exact reopened SQLite rows.

## Recover an interrupted claim and reject a delayed old one

The [claim recovery exercise](claim-recovery.md) combines actual group
assignment, a durable SQLite checkpoint, process exit before or after a claim
commit, and a real competing writer. Predict the two recovered epochs and
check why an old request that makes a new token can defeat a correct token
check. Run the four cases and compare the raw histories. The trusted issuance
and single-partition scope are explicit; this is not a broker failure test.
