# Backend operations review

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
