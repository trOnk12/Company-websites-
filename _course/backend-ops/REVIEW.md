# Backend operations review

## 2 January 2027 · Can a correct feed still exceed its read budget?

[Lesson 8](../../course/backend-ops/chapter-reading-production-evidence.html#lesson-8) and [standalone lab](../../labs/sql/bookmark-feed-contention.html). Independent fresh reader 9/10, technical 9/10: predicted exact rare/common/global IDs, both blocked/committed revisions, final revision 242 and checkpoint invariance before seeing the full measurements. Corrected four points: only common/global readers can see changing revision of bookmark 200,000; persistent sessions issue new statements each round; global time-first is an efficient access choice, not a correctness prerequisite; budget is checked with separate post-workload plans, not every concurrent SELECT. No new diagram.

The [three recorded reports](../../labs/sql/bookmark-feed-contention-evidence.json) use PostgreSQL 17.12 (Debian 17.12-0+deb13u1, package SHA-256 computed locally but not verified against signed metadata), psycopg 3.2.10, local TCP, shared_buffers 64MB, fsync and full_page_writes on. Normal both pass, time-only deliberately fails the plan/budget (not row correctness), both with midpoint CHECKPOINT passes. Each run checks 360 ordered pages, 240 committed increments and 200,000 exact final rows. Rare post-run visits 2,025, 4, 4; rare p95 111.233, 10.838, 14.430 ms; cluster WAL 163,800, 191,456, 246,192 bytes. Separate executed UPDATE WAL 215, 295, 295 bytes. These timings and WAL deltas are not causal estimates of an index's marginal production cost. First/repeat shared reads do not prove physical cold storage. Comparisons are not repeated matched samples. Explicit checkpoint occurs between rounds, not inside a concurrent statement.

Primary sources: [multicolumn indexes](https://www.postgresql.org/docs/17/indexes-multicolumn.html), [EXPLAIN](https://www.postgresql.org/docs/17/using-explain.html), [row-level locks](https://www.postgresql.org/docs/17/explicit-locking.html#LOCKING-ROWS), [Read Committed](https://www.postgresql.org/docs/17/transaction-iso.html), [blocking processes](https://www.postgresql.org/docs/17/functions-info.html), [WAL configuration](https://www.postgresql.org/docs/17/wal-configuration.html), [Kubernetes probes](https://kubernetes.io/docs/concepts/workloads/pods/probes/). New transfer cases on existing lessons 1–3 retain their titles, IDs and position. Their separate fresh-reader scores were 9, 8.5 and 8/10, all predictions correct; clarified loops, inner output versus final results, shared-buffer accesses, and the pod/probe/kubelet vocabulary before the question.

Browser regression: 48/48 selected cases on desktop, Pixel 5 and iPhone 13 Chromium emulation before final wording fixes, followed by 9/9 focused checks on the reviewed version. Tests verify prior checkboxes after navigation, the exact recorded reports, all three new transfer panels and 320px no-script behavior. Static lint, generated pages, design, learning and internal links pass (394 pages, 211 exported topics). Full suite not run.

## 31 December 2026 · Why an old read prevents row-version cleanup

[Lesson 7](../../course/backend-ops/chapter-reading-production-evidence.html#lesson-7) and [lab](../../labs/sql/bookmark-vacuum.html) use a two-ID worked example, transfer to 200 IDs and change the isolation level. First independent reader scored 8/10 and predicted the outcomes; revised to separate a logical row from its physical versions, define the visibility horizon and explain why an obsolete version may still be needed. Moved the disabled-truncation qualification next to the file-size observation and separated the maintenance counter from the underlying retention. Added a possible bounded file-export design explicitly outside the tested scope. Second independent reader: 9/10 on the second blind read; all predictions correct. Clarified eligibility versus actual removal in the next maintenance pass and excluded other cleanup blockers from the controlled experiment.. No new diagram.

Native evidence: [fixture](../../labs/sql/bookmark-vacuum.py), [output](../../labs/sql/bookmark-vacuum-output.txt). PostgreSQL 17.12 (Debian 17.12-0+deb13u1, package SHA-256 computed locally but not verified against signed metadata), psycopg 3.2.10, local TCP, shared_buffers 64MB, fsync on. Two sizes, two isolation levels, two repeats; 8/8 pass. Initial Read Committed assertion expected `removed=rows`; actual pass reported `removed=0`, `remain=rows` and zero dead-but-not-removable. Changed the test to check what remains. The exact ordered ID/revision assertions passed; no production duration, latency or disk-shrink claim.

Sources: [PostgreSQL 17 isolation](https://www.postgresql.org/docs/17/transaction-iso.html), [routine vacuuming](https://www.postgresql.org/docs/17/routine-vacuuming.html), [VACUUM](https://www.postgresql.org/docs/17/sql-vacuum.html), [monitoring](https://www.postgresql.org/docs/17/monitoring-stats.html). Browser evidence: 39/39 selected Chromium checks passed across desktop, iOS-sized and Android-sized profiles (vacuum, previous snapshot, catalogue and progress); the full portal suite was not run.. Existing saved progress identifiers and all prior entries match the base; one practice entry added.

## 26 December 2026 · Five different IDs can still be wrong

Based on `4024d2f`. [Lessons 8–9](../../course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html#lesson-8) use the same positions and files in the explanation, SQL and local run. Read the timeline before revealing the answer. The first test changes the file at the expiry boundary. The second keeps the position but changes which file is allowed to supply a queued page.

The independent learner scored the drafts 8/10 and 8.5/10. The technical review scored the draft 8/10. The wording now identifies both retries and explains why following the rest of the pages matters. The short response now passes through the same receive path as a full one and the server explicitly uses HTTP/1.1. The clarity pass defines `Content-Length` and explains what the single-row `CROSS JOIN` contributes. It checks every answer from the two fixed lists with optional panels closed. The changed-assumption drills cover a successful retry before expiry and identical IDs with a changed title. The browser variants accept the old page, reject it and confirm the positive case for file 43.

The [HTTP run](../../labs/sql/export-expiry-output.txt) sends a real short body and receives 410 at the expiry boundary. Reuse of the old rows yields 9, 8, 7, 5, 4. Accepting a late old page yields 10, 9, 7, 6, 4. Both have five distinct IDs. The repaired result is 10, 9, 7, 5, 4. Application of the late reply is delayed by the harness. A real device restart, database-backed client staging and concurrent reaping of expired files are still open.

## 26 December 2026 · Five bookmarks, three different failures

Based on `4b1bd77`, brought forward onto `6c25361` before publication. In [one chapter](../../course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html) the same final IDs 9, 8, 5 can follow a changed list, a lost reply or a split client transaction. The original task is to preserve one ordered download. A live list with different product requirements can legitimately show newer data.

| Review | Draft | Changes |
| --- | --- | --- |
| Fresh Kotlin reader with no SQL assumed | 9, 9, 8, 8.5, 9, 9, 8.5 out of 10 in reading order | Explain time ties, the missing source row, what closing a connection loses, what an uncommitted reader can see, ascending order, account selection and the meaning of the final response. |
| Pictures without the lesson | List 8 mobile and 9 desktop, retry 9 on both | Shorten the first question, show the saved count, limit diagram width, move the retry arrow to the boundary after 2 and fit the phone controls. |
| Technical review | 8.5 for the first four, 9.5 for the HTTP and local save checks | Place the offline data before the prediction. Explain the controlled gap before page one. The HTTP run tests the very first page against a live title change. An empty page or a null next key cannot prove that every item arrived. |

### Reproduce the evidence

- [Changing list](../../labs/sql/feed-changes.md) uses two connections in WAL mode. After updating 7 and deleting 6, the next page is 5 on the new view and 7, 6 in the old one. A control keeps the time of 7 unchanged. Reopening the file exposes why even ordered IDs lose one row and a title.
- [HTTP recording](../../labs/sql/download-restart-output.txt) checks that the old server has exited, the new one sees file 42, the first reply for page two is absent and the same retry returns 7 and 6. A second test account receives 404 with no row data. The test supplies fixed identities. It does not implement login.
- [Client recording](../../labs/sql/client-checkpoint-output.txt) distinguishes an exit before the insert, an exit inside one uncommitted save and an exit after the final commit. A fresh connection checks both the saved position and the rows. The client uses fixed pages. The separate HTTP run uses a Python client on loopback.
- The three normal programs exit 0. With `--mutate ids-only`, `--mutate advance` and `--mutate split`, respectively, each exits 1 on the intended assertion. Tested on Python 3.12.16 with SQLite 3.55.0 and Python 3.13.5 with SQLite 3.46.1. Each pair of versions ran each mode five times and once with Python optimization enabled. The linked text files capture the first environment.
- [Browser checks](../../tests/bookmark-download.test.js) cover all 20 SQLite queries, both diagrams and their alternatives, wrong answers, progress after reload and the written route without site scripts. Mobile checks use Chromium emulation. The standalone ZIP includes both decision prompts and all SQL variants.

Still open are real Android process restoration and Room, concurrent downloads, service authorization under account changes, export expiry, a partial response and PostgreSQL update/delete measurements under load.

## 25 December 2026 · What can one saved receipt prove?

Base `8d9a318`. The [sixth Docker lesson](../../course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-6) introduces an attempt only after the learner sees a retry inherit the right job number. A fresh reader scored the draft 9/10. The revision distinguishes an earlier recorded job from a new write, puts the request and file together in the results, and explains why accepting an interrupted attempt should make the test fail.

Reproduced both [the original worker output](../../labs/docker-runtime/worker-output.txt) and [all three new transcripts](../../labs/docker-runtime/attempt-output.txt) byte for byte. The shell checks the last log line, exit and independent file read. The job comparison credited run 2 and the attempt comparison credited run 3. Checking both kept only 1 and 4 until run 2 reused the pair. Both deliberate faults exited 1. This uses separate Linux processes in a temporary directory. A printer’s own output and a container replacement need independent evidence.

The browser test checks the actual SQL inputs against the recorded pairs, including the two captured rows before the reuse fault stops the experiment. It checks all four reports, the learner’s edit, reset, reload and earlier progress. At 320 CSS pixels the result shows both pairs together. The written exercise still gives the full sequence and answers.

## 25 December 2026 · A refund changes the reported sales

Base `615df8e`. [The fourth report](../../course/backend-ops/chapter-build-a-sql-report-that-survives-awkward-data.html#lesson-4) follows two equal payments and two partial refunds. A fresh reader predicted the four pairs, both halfway totals and the third-refund case, scoring the draft 9/10. Line counts are unreliable on a phone, so the final instructions name the SQL boundaries. The query selector loads each version without running it. It keeps drafts separate while the page is open. An edit clears the old output. Written steps remain available without JavaScript.

- Python 3.12.16, SQLite 3.55.0 and PostgreSQL 17.6 passed all 24 row sets in [the checker](../../scripts/check-report-sql.py). Equal payments remain distinct even though both are 500. A third refund of 50 changes the correct refund total from 150 to 200 while payments stay at 1000. Browser and vault versions matched and all six examples produced the expected rows on both engines.
- [The snapshot lab](../../labs/sql/report-snapshot.md) ran twice under psycopg 3.2.13. Both sets of eight schedules matched byte for byte. Committing between two Read Committed statements produced 900 or 800 depending on the order. The repair gave 850 in all four cases. Moving the second statement to a new transaction failed the first Repeatable Read comparison as predicted. No test schemas remained after both paths.
- The [query source](https://www.postgresql.org/docs/17/queries-table-expressions.html) explains joined rows and grouping. Kimball and Ross, *The Data Warehouse Toolkit*, third edition, page 61, discuss separate aggregation. The [isolation rules](https://www.postgresql.org/docs/17/transaction-iso.html) and Kleppmann, *Designing Data-Intensive Applications*, first edition, chapter 7, motivate the follow-up.

These checks use one server, one customer for the correction and a controlled order. Feed updates under sustained load, multiple replicas and real accounting policies require separate evidence.

## 25 December 2026 · Which job wrote the file?

The [fifth Docker diagnosis exercise](../../course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-5) adds job 42 on the same volume. A reader initially scored 8.5/10. Clarifying the job variable, signal timing and selected columns lifted the review to 9.5/10. The reader predicted that matching a repeated job number still fails to identify the writer.

[Worker checks](../../labs/docker-runtime/test_worker.py) exercise the actual shell program from [verify.py](../../labs/docker-runtime/verify.py) under Debian sh with a temporary directory. The [trace](../../labs/docker-runtime/worker-output.txt) shows four stops, two additional reads and two rejected changes. Removing the receipt too early hides the stale result. Always writing job 41 fails on the last retry, even after a successful exit. The browser rows are predictions for Docker. They are consistent with this shell run. The dedicated GitHub Actions job 160116904979 had zero steps and no runner. Keep the Engine check open.

## 25 December 2026 · Check a report one row at a time

The new SQL controls reuse the puzzle SQLite worker and run against a fresh database. Try a change, inspect every output row and restore the starter. The three chapter anchors and saved IDs match the earlier version. A separate progress slug preserves the second ID after correcting its title. Only order 10's contribution doubles. The total rises by half.

Fresh beginner review scored the first lesson 8/10. A later combined read scored the second 7/10 for a misleading title and early use of EXISTS. The next reader scored the three 8/10, 9/10 and 10/10 and correctly predicted all the main outcomes. The final edit moved dot notation and AND before the questions and named the two result columns after inspecting a phone rendering.

Run `python3 scripts/check-report-sql.py` from the repository root. Add `--postgres "$LAB_DSN"` with psycopg 3 installed and a disposable database for a second implementation. SQLite 3.55.0 and PostgreSQL 17.6 both passed these 16 checks on the chapter text.

| Query change | Result |
| --- | --- |
| Join all, filter late, allow missing order numbers, filter in the join, pay 11 | 4, 1, 2, 3 and 4 rows. The third result lacks customer 2. |
| Count tag pairs and compare sums, then list each pair | 3, 1500 and 500. Two matches for order 10 and one for 11. |
| Test for a tag, add another to 11, move it to 12, exclude all orders, supply a fallback | 1000, 1000, 1700, NULL and 0 cents. |
| Tie on day, order by entry, make the frame explicit, move the deposit first | The two day-2 balances go from 100/100 to −200/100, stay −200/100 and become 800/100. Account b stays at 50. |

The examples build on [OpenStax, Introduction to Computer Science §8.3](https://openstax.org/books/introduction-computer-science/pages/8-3-relational-database-management-systems), [PostgreSQL 17 joined tables](https://www.postgresql.org/docs/17/queries-table-expressions.html), [EXISTS](https://www.postgresql.org/docs/17/functions-subquery.html) and [SQLite window frames](https://www.sqlite.org/windowfunctions.html). The SQLite default is “RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW EXCLUDE NO OTHERS”. See [the standalone introductory drill](../../labs/sql/paid_orders.py).

Still open. Have an independent learner produce the report for a new schema with partial refunds and prove the row meaning. Do not infer performance from these tiny tables. The mixed-feed workload qualifications below remain open.

## 14 December 2026 · Check a slow 20-row feed

The newcomer scored the first lesson 8/10 and predicted both row counts and the unchanged result. The revised lesson keeps the count out of the title, gives the time-first index columns and explains the difference between an index condition and a filter. The technical review prompted exact row-count assertions, an option to print the full plans and a clearer account of what the elapsed-time budget measures. The global feed is a separate transfer question with a fourth verified plan.

## 23 December 2026 · Compare the cost of a second index

Lesson 5 is appended without changing any prior lesson title, anchor or
progress key. The first strict learner review (7/10) reproduced the
predictions but found an ambiguous statement snapshot, unexplained page
visits and a misleading implication that the plans were measured on every
round. The expert review (8/10) independently identified the statement-start
snapshot, non-guaranteed server overlap, statement-only WAL accounting and
fixture-specific thresholds. Revisions define the fixture and terms before
the exercise and separate pre-round plans from concurrent output checks.
The fresh learner then scored 9/10, independently predicting both poor
access paths, storage tradeoff and the exact boundary IDs. Minor follow-up
moves the first inserted ID into the example and clarifies shared buffer
visits. This practice addition uses the existing lesson component without
new diagrams. Course clarity lint is clean.

[Native experiment and evidence](../../labs/sql/bookmark-feed-mixed.md):
PostgreSQL 17.6 with four independent TCP clients, three permanent table
layouts, 216 exact read results and 72 committed write batches. Time-first
only: 12,047 rare-owner visits; both: 4; owner-first only: 8,460 global
visits. The missing-owner-index mutant retained correct rows but failed its
access budget. Index-size and statement WAL results are recorded rather
than extrapolated into production throughput. Remaining: sustained arrival
rates, update/delete workloads, actual owner distributions and repeated
cache/checkpoint-controlled measurements. The cross-course skills map and
coverage record retain these acceptance gaps and the system-design roadmap
links the exercise.

Verification after publication: a second normal run and a second deliberate
missing-index run on PostgreSQL 17.6 produced the same structural results,
including identical shared visits, index sizes and statement WAL bytes.
The [raw four-run reports](../../labs/sql/bookmark-feed-mixed-evidence.json)
retain the plan summaries and measured latency variation. All previous
practice lesson objects, order and keys were checked unchanged. Static build,
course lint, design, automation, brand, learning and internal-link checks
passed (349 pages and 147 exported practice topics). The new practice
interaction passed on desktop, mobile iOS and mobile Android profiles in
Chromium, then the focused practice/progress/workbench suite passed 21/21.
The full 1,209-test suite was stopped after 56 passes and seven 30-second
timeouts on unchanged desktop paths; all seven passed on an isolated rerun
with a 120-second limit. A complete green full-suite run is still owed;
timeouts were not waived in the checked-in suite.

Published in `02c0e347ccd2` on main and the session branch. GitHub Pages
run 51343787492 succeeded. The lesson HTML, Python runner, first evidence
guide, progress index and offline vault matched checked-in bytes on
pachulski.dev. The next session should start from the updated skills map:
prioritize a real Docker/AOSP target where available or overlapping Kafka
consumers writing to networked PostgreSQL with explicit stale ownership.

## 25 December 2026 · A three-boundary Docker diagnosis

Based on main `34433b8`. Added one lesson to *Diagnose a running Docker
container* without changing the three previous lesson titles or progress
keys. [Practice](https://pachulski.dev/course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-4)
and [disposable lab](../../labs/docker-runtime/README.md) connect three
existing lessons to a pinned, self-checking Python runner. The learner
predicts each failure, checks a page or exact job receipt, and transfers
the diagnosis to existing volumes and old receipts.

Independent strict beginner review **8/10**: correctly predicted each
failure and changed-condition reasoning but needed the default volume
initialization rule, an explicit receipt definition, the exit-code
convention and precise page content. Added all four before the exercise.
Independent technical review **9/10 pending actual engine execution**:
confirmed the immutable base manifest, case isolation, ownership-scoped
cleanup and least-privilege workflow; noted one-second scheduling
sensitivity and mutable action tags. Final manual-only workflow pins
both action commit IDs and does not change the tutoring workflow or
any schedule.

The [separate branch run](https://github.com/trOnk12/Company-websites-/actions/runs/51792494146)
failed before a runner started (runner ID 0, no steps, no artifact).
The local environment lacks Docker CLI and daemon. Verified Python
syntax and the explicit missing-CLI diagnostic, not container behavior.
**Do not mark Docker field evidence complete.** Next: an eligible Linux
Docker Engine, retain the actual command output and run one changed
condition without rewriting the image. No account or payment changes
were made.

The system-design latency regression exposed a scheduler-sensitive
intermediate-state capture in the older SQLite drill. Replaced its
observer sleep with a bounded event gate inside the actual SQL
function; the observer records the pending request before releasing
the query. The pool wait is deliberately held longer, and the original
assertions and expected output are unchanged. Thirty combined runs
with six concurrent workers returned the exact original output.

Final checks: build, lint, consistency, design, automation, brand,
learning and link checks passed (349 pages, 150 exported practice
topics). The 69-case practice/read-path/latency suite across desktop
and both mobile Chromium profiles reached 67 passes and two
timing-sensitive failures in the old latency fixture. After the final
event gate and wider controlled timing separation, all nine latency
cases passed (9/9) and the separate 30-run six-worker repetition passed
on the final source. Existing expectations were not relaxed. All three
new Docker practice navigation/progress cases passed. A comparison of
the original and final progress indexes confirmed that all old main,
practice and legacy keys remain in order. The full portal suite
remains open; see the linked system-design review for its partial run.


## 28 December 2026 · Follow a bookmark across a page boundary

A fresh reader predicted both export modes for B=35 and B=25 and the new reader's first page. Initial clarity 8/10. Clarified the strict composite cursor, both modes' read-only transaction, the third eligible row excluded by LIMIT in the transfer, and the difference between a global commit and a changed page for this owner. Revised lesson and lab scored 9/10. The reviewer caught a workload that updated only page-one membership. The final script modifies the row immediately below the cursor and requires a separate latest-snapshot read to disagree with the export at least once per owner, using that very cursor. Both the export and the latest observation are checked against the exact tuple order for their respective observed versions.

[Native evidence](../../labs/sql/bookmark-feed-snapshot-output.txt) uses a disposable, loopback PostgreSQL 17.12 server with 64 MB of shared buffers and fsync on. The recorded cluster used autovacuum off, a 15-minute checkpoint interval, an explicit initial checkpoint and warm-up reads, and start-to-finish scheduled writes of one commit every 50 ms. The two forced failure runs return the wrong ordered IDs, even with four distinct IDs in the transfer. Four paced runs use 120 and 600 commits for each distribution and check one insert, sort-key update and delete per commit. The tests deliberately vary owner distributions; the active workload still uses two owners and short in-process exports. Production throughput, latency, buffer and WAL costs, longer snapshots and storage retention remain open.
