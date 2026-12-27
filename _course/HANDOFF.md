# Course engineering handoff

## 27 December 2026 · Recover a claim, then stop a delayed duplicate

Starting at `d690bd7`, preserved Still Green and existing course progress. Appended [Kafka practice 13](../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-13) and the [group/SQLite lab](../labs/kafka-replay/claim-recovery.md). Worker A has left its Kafka group, but retains actual fetched work and the delayed original claim (expected epoch 0). B obtains a real assignment and exits on either side of its SQLite ownership commit. C sees the actual recovered epoch and obtains the group assignment; A's delayed claim encounters a real SQLite writer conflict while C's transaction is open. C deliberately waits before reading. A's old token fails. A retries its original claim with the captured epoch. If the check is removed, A obtains a fresh token, saves offset 1 and fences C's writes. The business outcome is 19 rather than 21. Neither claim advances the checkpoint by itself.

[Evidence](../labs/kafka-replay/claim-recovery-output.txt): three repetitions of four conditions on Apache Kafka 4.1.1 (release checksum checked), confluent-kafka 2.12.2, Python 3.12.16, SQLite 3.55.0. All 12 actual write conflicts, assignments, exact received offsets and reopened claim/write histories checked. Six repaired runs passed; six deliberately broken runs fail the final price assertion. No disposable topics remain. A single loopback bootstrap only; group metadata may remain on the disposable broker. Python 3.11+ prerequisite.

Two fresh learners independently predicted all four results (9/10 both); clarified vocabulary, token controls and the causally fixed order. Independent technical review confirmed the report and native mechanism, flagged Python compatibility, actual captured epoch and failure cleanup; all addressed. The report is a fixed-data SQLite model of ownership only; the native drill verifies actual price writes. The initial mobile report had squeezed headers; grouping the checkpoint fields fixes readability while preserving all values. One new progress key; every prior key/link identical.

Release checks: 42/42 targeted Kafka checkpoint, Kafka rebuild and practice progress browser tests across desktop and both mobile profiles; 320px compact report fits its 288px content area with intact headings. Build outputs, course lint, design, automation, brand, learning and link checks passed (375 pages, 177 exported practice lessons). Broader regression started on the final generated files. Current environment checks confirm no Docker binary/socket, no adb/emulator and no readable `cpu.max`; field gates remain explicit in the skills map.

Remaining: trusted claim issuer validation, multiple currently authorized competing claim requests, multi-partition recovery, broker loss, shared storage, sustained writes. AOSP on a real target, Docker Engine and Linux finite CPU-quota evidence remain open. No course is declared complete on the basis of this single experiment. Root agreements, sprint history and handoff read; this course entry is the continuation point.

## 27 December 2026 · Use the durable checkpoint on Kafka group assignment

Starting at `0a0056d`, appended [Kafka practice 12](../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-12) and the [group resume lab](../labs/kafka-replay/group-resume.md). Two partitions have opposite broker/database checkpoint differences: broker [2,0], SQLite [1,1]. A is a genuine group member and exits after fetching but before applying A=19. B joins the group, sees both partitions in its assignment callback and either starts at the group's checkpoints or explicitly supplies the saved SQLite offsets. B never commits progress back to the broker; the experiment observes the unchanged [2,0] again before close. A fresh SQLite connection checks final prices and positions. The transfer appends D=10 while A is gone.

[Captured evidence](../labs/kafka-replay/group-resume-output.txt): three full repetitions, 12 schedules on Kafka 4.1.1 (release checksum checked), confluent-kafka 2.12.2, Python 3.12.16 and SQLite 3.55.0. Six deliberately broken controls reached both broker ends but failed the same business assertion (A=17 instead of 19); six repaired cases passed. The intended failure was asserted, not a random process exit. The old price and exact offsets were checked before the failure. No group offset recommit, distributed storage durability or stale-owner fencing is claimed. The lesson query is a fixed-data receipt model, separate from the real Kafka program.

Fresh learner scored 8/10 and predicted all four results. Defined transaction, offset, producer and the two number order; distinguished worker A from item A; clarified the injected commit and reset between runs. Second independent learner scored 9/10, predicted all cases; fixed the remaining reset ambiguity. Independent technical review tested all four SQL reports and independently exercised the SQLite mutation function, confirmed callback behavior against the pinned client and requested explicit retained broker checkpoints, fresh reopen and stricter local bootstrap validation. All adopted. Earlier progress keys and URLs remain unchanged; one new practice key.

Release checks: final generated files match the source (371 build outputs). Link checker covers 375 pages and 176 exported practice topics. Course lint, design, automation, brand and learning checks passed. The new browser case passed on desktop, iPhone-sized and Android-sized Chromium, including all four reports at 320px and reload of both previous/new progress. A separate 360px direct-link screenshot and exact cell check found no horizontal overflow. An earlier Android practice-11 timeout passed after isolated rerun; an unchanged JVM diagram check failed in the broad parallel run and passed in isolation. No expectation was weakened. Broader regression was still running when preparing the release; no full-suite pass is claimed here.

Post-release check for `0913f76`: GitHub Pages deployment 52140495959 succeeded. All nine changed public files and the extensionless direct chapter URL match the committed bytes. A 360px Chromium context fetched actual same-site responses through the network proxy, ran the repaired SQL and preserved the new check after reload. The complete targeted suite finished 39/39: Kafka checkpoint, Kafka rebuild and practice progress across desktop, iPhone and Android Chromium profiles. The initial practice-11 Android timeout and two unrelated diagram failures (JVM desktop and backend-ops iPhone) passed their individual reruns. This is a targeted release check, not a completed full-portal suite.

Next: combine the recovered checkpoint with a real ownership token when an old worker is still alive after partition loss. Demonstrate a safe per-partition claim after a crashed claim and a concurrent claimant; retain row history and exact Kafka offsets. Broker failure, sustained writes, independent storage, AOSP device traces and Docker Engine evidence are still open. See [skills map](PROFESSIONAL-SKILLS.md). Root agreements, sprint history and handoff read; this entry is the course handoff.

## 27 December 2026 · Restore a price cache from real Kafka records

Starting at `51f8874`, [one appended lesson](../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-11) and [the lab](../labs/kafka-replay/durable-restart.md) fill the gap between the model in practice 9 and a real broker. Run the fixed command and the one with `--split-commit`. Compare the checkpoints and exact prices in [the transcript](../labs/kafka-replay/durable-restart-output.txt). Add `--append-c7` to change only the end of partition 1. Three complete repetitions on Apache Kafka 4.1.1 and Python client 2.12.2 matched byte for byte. All 18 cases reached their expected exit status, and no disposable topics remained. One new progress key was added. Every earlier key and reference matches the starting main.

Next test durable recovery while a different group member is assigned the partition. Decide which stored checkpoint belongs to its current assignment, show why an old writer cannot mutate the recovered state, and keep both the exact Kafka offsets and the exact database outcomes.

## 26 December 2026 · Restart a download when its file expires

Starting at `4024d2f`, [two appended practice lessons](../course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html#lesson-8) extend the bookmark download. The [recorded run](../labs/sql/export-expiry-output.txt) contains a truncated response, an expiry at test time 100, a replacement and a complete old page held until after the replacement starts. Run `python3 -u labs/sql/export_expiry.py`. The two deliberate faults, `--mutate reuse-position` and `--mutate accept-late`, return status 1 and show different wrong sequences.

Nine loopback runs matched the captured trace. A wire probe received 19 of the promised 38 bytes after HTTP/1.1 status 200. All 39 targeted browser checks passed on desktop and both mobile profiles. Link and archive checks covered 353 pages and 167 practice topics.

The first seven lesson anchors and all prior progress IDs are preserved. In the next device test, store staged rows and position in one Room transaction. Kill the app just before promoting the new file and after promotion. After startup, check which complete file is visible, the saved position and whether a late old reply can still alter the result.

## 26 December 2026 · When a short query seems to hang

[Pages deployed](https://github.com/trOnk12/Company-websites-/actions/runs/51866107682) the bookmark chapter at `4708b96`. All 24 changed public resources matched that revision byte for byte. The canonical chapter URL returned 200. A mobile Chromium replay of the public resources checked both choices after a lost reply and restored progress after reload. The first cold run produced no table. With the verified worker and engine files already downloaded, the three local save queries rendered in 166–204 ms in that run. Those times describe this test environment only.

Reproduction in [lesson 6](../course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html#lesson-6) used the same SQL in two fresh Pixel 5 browser profiles. Hold the worker script for 17 seconds. The client from `4708b96` blamed the query at 15 seconds. The updated client displayed position 4 with IDs 9 and 8. This isolates a timing bug without treating the first network delay as a measured visitor experience.

The [shared runner](../labs/sql/lesson.js) now gives startup 60 seconds. [The worker](../labs/sql/worker.js) sends a ready message once the in-memory database exists, starting a separate 15 second execution budget. Keep the unversioned worker URL compatible with open tabs. The same button stops either phase and restores the editor. [Regression tests](../tests/sql-startup.test.js) check both limits, keyboard focus, draft retention, late replies, retry and the original worker protocol. 183 targeted browser checks passed on three Chromium profiles. Static checks covered 353 pages and 165 exported practice topics. Remaining checks include a physical phone on a slow connection and screen reader announcements during startup and cancellation.

## 26 December 2026 · Five bookmarks, three places to look

Started at `4b1bd77` and integrated the independent website update `6c25361` without replacing its files. The preceding `e10fa08` release had 15 public resources verified byte for byte. The new [chapter](../course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html) is also reachable from [system design 05](system-design/05-history.md) and [the findings page](../measured/findings/index.html#missing-bookmarks). The [review](backend-ops/REVIEW.md) records independent reviews, local evidence and failure commands. The [professional map](PROFESSIONAL-SKILLS.md) retains work requiring a device, live infrastructure or a production workload.

For the next run, start with file 42 and interrupt the client after receiving only part of page two. Find out which position can safely survive. On Android verify that the remote key and items share a Room transaction and test a real process restart. Keep the existing exercise keys and the earlier seven lesson anchors. The synthetic identities used in the Python run are a data access check only.

Verified all seven new keys against the earlier progress index. Removing those seven from the comparison leaves the original index identical. The browser run passed 1,413 tests with three viewport-specific skips. After integrating the parallel change, 75 targeted tests of its articles, attribution and interactive examples passed. The static checks covered 353 pages and 165 exported exercises. The three recorded failure commands returned status 1 and the three repaired checks returned 0.

## 25 December 2026 · Could the comparison be backwards?

Based on `bf5fd0d`. The previous Docker update passed 63 browser checks. GitHub Pages deployed it and all 11 selected public resources matched that revision byte for byte. The shell trace still needs a separate Docker Engine run.

[Linux lesson 11](../course/android/chapter-read-linux-resource-evidence.html#lesson-11) now tests whether the report reads the placement or just assumes the first timing is the reference. Reproduce the [order change](../labs/linux-scheduling/service-wait.md#reverse-the-order) with `python3 -u labs/linux-scheduling/service_wait.py --rounds 3 --reverse`. Run `python3 labs/linux-scheduling/test_service_wait.py` for the threshold cases. See the [review](android/REVIEW.md) for contrasting measurements. Interleave both orders with verified CPU topology, a known finite group budget and ancestor limits before drawing a deployment conclusion. Retain the client’s full request time alongside the worker timings.

Static checks passed for 350 pages and 158 exported practice lessons. Compared with `185939f`, the progress index adds system design 19, Linux 10–11 and Docker 6. Every earlier entry matches, including the legacy mapping. The Android, backend and system design archives passed integrity and content checks. The [six-area map](PROFESSIONAL-SKILLS.md) keeps platform and production checks open.

## 25 December 2026 · Two workers can claim job 41

Based on `8d9a318`. GitHub Pages deployed Linux lesson 10. All 11 selected public resources matched that revision byte for byte and the broader integration run passed 117 cases. The manual [Docker run](https://github.com/trOnk12/Company-websites-/actions/runs/51850414315) ended before any steps ran. No Engine evidence was captured. Run the existing three-case check on an eligible Linux Docker Engine and retain the output and one changed condition.

[Docker lesson 6](../course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-6) follows the earlier job check with two failed attempts. Run `python3 -u labs/docker-runtime/attempt.py` on Linux. Try `--job-only` and `--reuse` separately. Each should fail on run 2. See the [review](backend-ops/REVIEW.md) and [skill map](PROFESSIONAL-SKILLS.md). The old progress index from `185939f` is unchanged after removing the three additions for comparison. Static checks covered 350 pages and 157 practice lessons.

## 25 December 2026 · Is the saved time visible to the caller?

Based on `5728700`. GitHub Pages deployed system design 19 and 14 fetched resources matched that commit byte for byte, including the code, styles, index, lab files, sitemap and archive. [Linux lesson 10](../course/android/chapter-read-linux-resource-evidence.html#lesson-10) now connects the fixed CPU exercise to fixed arithmetic and the map deadline. Preserve the earlier progress keys. The [review](android/REVIEW.md) covers the two captures, deliberate wrong-thread failure and browser checks. The site check saw 350 pages and 156 exported practice lessons.

Run `python3 labs/linux-scheduling/service_wait.py --rounds 3`, then use `--wrong-tid` instead to see the rejected sample. A drop in ready wait passed the lab check in all six pairs. The elapsed target passed only twice. Keep both captures. A preset with constant CPU cost is explicitly hypothetical. Before attributing the result to placement alone, reverse the trial order and verify a known finite group budget and ancestor constraints. The [skill map](PROFESSIONAL-SKILLS.md) retains the other field criteria, including actual platform service and container runs. The daily task is independent of these changes.

## 25 December 2026 · Two timeouts, one empty slot

Started from `185939f`. [System design 19](system-design/19-map-deadline.md) adds the twentieth main-path puzzle. Keep 18’s two controls intact. Puzzle 19 adds a slider to the existing code runner and preserves prior IDs. [Review and evidence](system-design/REVIEW.md) include 186 focused browser passes and the Python fault check. The site check saw 350 pages and 155 exported practice lessons. The progress index changed only by one appended puzzle. Regenerate the sitemap with `npm run build:learning` after adding pages.

Run `python3 labs/read-path/hop_deadline.py --next --rounds 3`. Add `--break-repair` for a deliberate failure. The [two-process run](../labs/read-path/hop-deadline-output.txt) connects an actual 504 to two different outcomes on a second phone client. Both programs use one machine’s monotonic clock. For the next transfer, test different host clocks and the return trip, then query completion racing cancellation under real load. Do not copy the raw clock header across machines. The [six-area map](PROFESSIONAL-SKILLS.md) retains the device and Docker Engine criteria.

## 25 December 2026 · Partial refunds and consistent reads

Based on `615df8e`. The two Linux and Docker exercises passed 15 browser tests. Compared 14 deployed files with the release, including three offline archives. See the [SQL review](backend-ops/REVIEW.md) for the next lesson. A phone reader can switch between six queries. The editor keeps drafts during the current page visit. The [two-session experiment](../labs/sql/report-snapshot.md) changes the bill between reads. Run `python3 scripts/check-report-sql.py` and add `--postgres "$LAB_DSN"` for a disposable database. Use the same environment variable for `python3 labs/sql/report_snapshot.py`. The intentional `--split` failure must report (1000, 100) instead of (1000, 150).

The broad Chromium run at `7178eb3` recorded 1223 passes, three layout skips by viewport and seven timeouts. Six occurred in two catalog-wide loops. The seventh was the KMP 27 diagram on the Android profile. Navigation now shares a visit for previous, next and prerequisite links and runs by module. Reject missing destinations, including unrecognised cross-course links. Each course has its own final project check. Follow-up runs passed all 117 module checks and all 51 project and diagram checks (15 projects, Docker 11 and KMP 27 across three profiles). These were focused reruns, not another end-to-end pass over the whole portal.

The final targeted Playwright run passed 75 checks across the desktop, iPhone-sized and Pixel-sized Chromium profiles. It covered SQL, progress export and import, scanner, checkout, Linux and Docker exercises. Widths 320 and 360 both fit the page. The static check found 349 linked pages and 155 exported practice lessons. Comparing the complete progress index with `8575d58` found five added practice entries and no earlier ID or target losses.

The [six-area map](PROFESSIONAL-SKILLS.md) remains open. Prioritize evidence from a real Android build and a local Linux Docker Engine when available. Further local work can measure the impact of corrections and deletions on the PostgreSQL feed or propagate an absolute deadline through a second service. Do not equate example traces with passing the remaining deployment criteria.

## 25 December 2026 · Identify the open socket and the completed job

The Kafka release `f4ca4d7` matched six public files including its archive. Follow the [Linux review](android/REVIEW.md), [Docker puzzle review](docker/REVIEW.md) and [worker evidence](backend-ops/REVIEW.md) for the next pair of investigations. Run `python3 labs/linux-open-file/activation.py`, `python3 labs/linux-open-file/socket_owner.py --move-in-helper` and `python3 labs/docker-runtime/test_worker.py`. The latter runs under a local shell only. Run `npx playwright test tests/diagnose-runtime.test.js` for the two browser chapters and the Docker course link. The [six-area map](PROFESSIONAL-SKILLS.md) keeps the container, cgroup and managed-unit gates open.

## 25 December 2026 · Reopen checkout prices

The AOSP release at `935d746` matched five served files including its archive. [Kafka lesson 10](../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-10) adds one practice item to the existing chapter. See the [review](system-design/REVIEW.md) and [failure matrix](../labs/kafka-replay/checkpoint.md). Run `python3 labs/kafka-replay/checkpoint.py` and repeat with `21`. Adding `--split-commit` must reproduce a failing comparison. Run `npx playwright test tests/kafka-checkpoint.test.js` for the phone exercise. For the next broker run, retain the assigned partition, its saved next position and all prices on recovery. Replay on a real reassignment and compare against a trusted rebuild.

## 25 December 2026 · Follow a platform service

Based on `7178eb3`. The previous release was verified against 12 live files including the HTTP and SQL pages, scripts and both offline archives. See the [AOSP review](android/REVIEW.md) for the next iteration. The scanner lesson uses the practice SQL runner to filter observations, and [trace.py](../labs/aosp-service/trace.py) replays exact-name lookups with functions. The first three practice IDs remain stable. The fourth is a new, optional exercise. Next capture real evidence using the [device checklist](../labs/aosp-service/README.md). A simulated result cannot close that gate.

## 25 December 2026 · One borrowed connection and three reports

Started from `8575d58`. The [six-area skills map](PROFESSIONAL-SKILLS.md) tracks practical acceptance separately from topic coverage. Use [COVERAGE.md](COVERAGE.md) and each course's review to choose the next gap.

- The [SQL reporting chapter](../course/backend-ops/chapter-build-a-sql-report-that-survives-awkward-data.html) has three in-browser SQLite exercises. The existing runner now supports an optional SQL field in practice chapters. Editing and executing a query never mark the lesson complete. Preserve lesson 2's explicit progress slug. The title changed because one order's contribution doubles while the total grows by half.
- [System design 18](system-design/18-waiter-deadlines.md) has two independent controls. Keep the two-caller cases and the one-connection cases separate. The [trace](../labs/read-path/http-cancel-trace.txt) shows a service handler selecting a status for a client that has already closed. Never count that as delivery.
- The feedback link in every generated puzzle points to the home contact section. No direct email address belongs in the course generator. Preserve this across rebuilds.

The [SQL review](backend-ops/REVIEW.md) records 16 matching checks on two engines. The [system design review](system-design/REVIEW.md) records 12 HTTP schedules, four longer-wait schedules and a rejected removal of cancellation. The focused Playwright run covered 129 tests on desktop and two mobile profiles in Chromium. The all-portal run is separate. Its first pass hit timeouts in catalog traversal and final project navigation. Do not treat the focused pass as a complete site pass.

For regression checks, run the following from the repository root.

```sh
npm run build:course
npm run lint:course
npm run check:course
python3 scripts/check-site.py
python3 scripts/check-report-sql.py
npx playwright test tests/report-sql.test.js tests/read-path-cancellation.test.js tests/read-path.test.js
```

Next, make east arrive independently of the test clock and carry an absolute deadline through a second service. Test the order where west finishes normally during cancellation. For SQL, try a customer report with partial refunds and two equal payment amounts. Keep the AOSP target build and Docker Engine runs open until actual traces exist.
