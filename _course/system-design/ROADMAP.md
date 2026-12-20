# Distributed system design learning path

The published order is in [course.json](course.json). Each puzzle poses one decision. Make the prediction in its diagram, inspect the outcome, change one assumption in the exercise and answer the three checks. Each closing question introduces the next puzzle. The numbered steps below identify what a learner should be able to demonstrate at each stage.

The [practice map](PRACTICE-MAP.md) gives one concrete transfer check for every puzzle.

| Stage | Puzzles | Demonstration |
| --- | --- | --- |
| State the contract | 00–02 | Distinguish a green map pin from a durable grant. Measure a burst and retrieve a decision after the handler's connection closes. |
| Protect a single decision | 03–04 | Predict both outcomes of a row lock. Return an earlier grant for the same intention and report a changed request as a conflict. |
| Read changing data | 05–06 | Page through tied records after an insertion or a correction to an unseen row. Make Ada's next read include her confirmed write. Compare the same page under three index choices and enforce an age limit inherited from the original observation. |
| Coordinate independent work | 07–10 | Follow event 41 through the sender transaction, a lost relay acknowledgement and a duplicate delivery; prove that one booking leaves one consumer effect. Reproduce a queue that retries keep full. Route 700 equal lot keys to one hot owner. Then split three log members, compare safe refusal with an unsafe minority acknowledgement, and prove that repair retains every confirmed grant while replacing an uncommitted conflict. |
| Operate and challenge the service | 11–14 | Resolve a late charge, separate queue time from execution and compare restored receipts in both directions. Reproduce duplicate claims on Friday B12, repair the rule and test Saturday, cancellation and simultaneous claims. Use the same review method on a feed deadline. |
| Serve a busy read path | 15–18 | Route four jobs with uneven costs, including a tie with unequal remaining work. Share overlapping reads by key and expose failed-entry cleanup. Recover a stuck probe with a deadline. Verify three wait schedules over real HTTP. Interrupt a running SQLite query after the last caller leaves and preserve the next caller's new read. |
| Independent assessment | [Final project](practicum.json) and [practice chapters](topics.json) | Defend an invariant, support a throughput estimate with units, inject a failure and reconcile every externally confirmed operation. |

## Open evidence for production depth

- **Recovery and reconciliation.** Restore a production-sized backup and its log files from remote storage, then check recovered receipt IDs and amounts against the confirmed sales record. Stop the old writer, reconcile through its last confirmed sale and measure interruption through safe reopening.
- **Pool and database attribution.** Correlate one application trace with the real connection pool and database under concurrent load. Retain acquisition time, active and waiting pool counts, database session state and wait event before changing query or pool capacity. The SQLite fixture isolates the two mechanisms but does not reproduce driver, network or multi-process behavior.
- **Routing and overload.** Replay a measured request distribution through a real proxy and compare waiting time, rejections and service time by worker. The browser routing lesson uses one slot per worker and complete local visibility.
- **Shared reads and deadlines.** The local HTTP fixture demonstrates separate caller deadlines. The SQLite fixture tests replacement-read cleanup. The [PostgreSQL drill](../../labs/read-path/postgres-cancel.md) confirms query exit over TCP and checks reuse of the same connection after rollback. Next connect the caller deadline to that driver path through a real pool and measure usable connection capacity under load.
- **Distributed ownership.** Promote a replica under a controlled partition, fence the previous writer and verify every acknowledged identity. The current isolated PostgreSQL experiments cover selected schedules.
- **Live partition movement.** Move one hot key while writes continue, retain the before/after owner map and prove that the previous owner refuses stale routes before the new owner confirms writes.
- **Kafka consumer handoff.** The [one-partition lab](../../labs/kafka-replay/handoff.html) follows an abrupt exit through a saved offset and verifies the replacement's effects. The [price lab](../../labs/kafka-replay/rebuild.html) now checks an exact keyed rebuild at three saved ends and a second reader resuming from them. Compare two histories that become indistinguishable after compaction. The [SQL drill](../../labs/kafka-replay/receipt.html) checks repeated delivery separately. Next, repeat the handoff with another member already active and a SQL transaction for the effect.
- **Feed query plans.** The [million-row PostgreSQL lab](../../labs/sql/bookmark-feed-plan.md) isolates the effect of owner and time skew. Compare the candidate indexes again under a representative read/write mix and retain results for both scoped and global feeds.
- **Mixed deployments.** Run old and new readers and writers concurrently during a data change. Establish the last point at which rollback remains safe with real persisted data.
- **Independent transfer.** Use an unfamiliar workload, keep the first design and its predictions, then compare them against the trace. Passing the course checks alone does not provide field evidence for these production decisions.
