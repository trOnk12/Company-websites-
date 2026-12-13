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
