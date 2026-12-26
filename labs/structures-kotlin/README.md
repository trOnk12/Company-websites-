# Keep the parking app working offline

A driver extends a pass from minute 10 to minute 30. At minute 10 the app still says “expired”. The reminder was correct when the app scheduled it. What should the app check before acting on it?

Build the local logic for seven features in Kotlin. The code runs on the JVM with synthetic data. You can try it without an Android device, a server or a network connection once you have the files and compiler.

## Run one exercise

Put [Starter.kt](Starter.kt) and [Checks.kt](Checks.kt) in an empty directory. Open a terminal there with a JDK and the Kotlin command-line tools installed. The checks were verified with Kotlin/JVM 2.1.20 and JDK 21.

1. Read the five expectations in the `expiry` function in Checks.kt. Predict which call should first return pass 1.
2. Fill in the two `TODO`s in `Expiry` in Starter.kt. You can leave the other exercises unfinished.
3. Compile and run. Repeat both commands after each change.

```sh
kotlinc Starter.kt Checks.kt -d parking.jar
kotlin -classpath parking.jar ChecksKt expiry
```

You should see `PASS expiry (5)`. A `NotImplementedError` points to a remaining task. A failed check gives the situation, expected answer and actual answer.

Try breaking your fix. Accept any alarm whose pass still appears in the map. The first deadline now returns `[1]` instead of `[]`. Restore your check and explain why an alarm can be real but obsolete.

## Choose a challenge

Replace `expiry` in the run command with any topic below. Omit the topic to run all 57 checks. Add one example of your own for each feature before looking at the solution.

| Topic | What the driver needs | Implementation constraint |
| --- | --- | --- |
| `hash` | Updating pass 1 must leave pass 5 alone even when both use bucket 1. | Use the supplied fixed array of buckets. Match full IDs and replace in place. |
| `expiry` | Renewals must survive earlier reminders. | Use the heap and version map. Return all due IDs ordered by deadline, then ID. Emit each current expiry once, including deadlines equal to now. |
| `routes` | Show both the fewest steps and the shortest walking time, counting each directed edge as one step. | Use breadth-first search for steps and Dijkstra for nonnegative minutes. Return null if unreachable. |
| `range` | Find receipts from ID 5 up to, but excluding, ID 41. | Descend through the root once. Follow linked leaves. Separators belong on the right. |
| `merge` | A pass deleted yesterday must stay deleted when older files are read. | Merge two sorted runs in one pass. Each key occurs at most once in each run. Keep deletion markers because another older run may exist. |
| `bloom` | Skip unnecessary lookups without missing a stored pass. | Set both positions on insert. Check both on lookup. A positive means the app still needs an exact check. |
| `sync` | A removal on the phone must preserve a concurrent save from the tablet. | Merge histories by union. Remove only observed save tags. Replaying a save must reuse the same tag. |

## Compare with a worked implementation

Read [Reference.kt](Reference.kt) after your attempt. Compile it separately because it declares the same classes as Starter.kt.

```sh
kotlinc Reference.kt Checks.kt -d answer.jar
kotlin -classpath answer.jar ChecksKt
```

Passing checks establish the listed examples. For a code review, also point to the line that enforces each constraint and explain how the amount of work grows.

- **Hash table.** A scan takes time proportional to the bucket length. Fixed capacity lets a bad distribution or rising load turn lookup into a full scan.
- **Heap.** Insertion and each removal take logarithmic time in the number of pending alarms. Old alarms occupy memory until drained. The map tracks only the latest version per active pass.
- **Routes.** Breadth-first search visits each reachable vertex and outgoing edge at most once. Dijkstra can queue an entry per successful improvement. With a binary heap this costs at most O((V + E) log(E + 2)) for V vertices and E edges under expected constant-time map access.
- **B+ tree.** This two-level model uses binary search over the root separators, then examines keys in the visited leaves. It assumes sorted, consistent pages and omits splits, locks and disk I/O.
- **Sorted runs.** Each input row advances once. The result list can take as much space as both runs together. A real log-structured merge tree also needs durable writes and rules for retiring deletion markers.
- **Bloom filter.** Two probes use a fixed eight flags. The tiny grid makes false positives easy to reproduce. Its positions are a teaching example and give no production error-rate guarantee.
- **Observed-remove set.** Merging copies both histories. Removing or checking a garage can scan every save. The model retains old tags indefinitely and requires a fresh device and counter pair per save. Use it for preferences, never for awarding the last parking space.
