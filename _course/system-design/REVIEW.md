# Distributed system design review

## 27 December 2026 · A stale price after a real Kafka restart

[Practice 11](../../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-11) starts with a checkout showing A=17 where 19 is expected. The independent reader scored the draft 8/10 and derived all three selected record sets in SQLite. The revision locates the durable price and position in the same file, and establishes the repaired transaction boundary before the query. The learner's direct-link recheck scored 9/10. The technical reviewer caught an overstatement about the empty range. The runner now checks the broker's bounds, and the text explains the decision to skip a partition already at the fixed end.

The [lab transcript](../../labs/kafka-replay/durable-restart-output.txt) captures the actual child exit before and after the SQLite commit. Partition 1 receives a new record while the reader is down. The deliberately split save preserves the advances to [2, 3] and [2, 4], yet fails the exact price check with A=17. The broker and SQLite are local and the reader uses explicit assignment. These schedules cover process restarts with a two-partition broker. Group rebalances during durable cache recovery and replication failures remain separate.

## 26 December 2026 · From cursor position to a repeatable download

[History](05-history.md) now distinguishes an unchanged ordering key from a promise to export the original content. Follow the [bookmark exercise](../../course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html) to compare a live cursor, a frozen view, a persisted copy, an HTTP retry and a client restart. The two existing SQL programs, diagram, quiz and progress slug remain in place. The reviewer asked for a clear distinction between the browser replay and actually closing both database connections. The link now identifies the Python experiment. See [the review and evidence](../backend-ops/REVIEW.md).

## 25 December 2026 · Does a 504 release a map slot?

Based on `185939f`. [Puzzle 19](19-map-deadline.md) extends the service in puzzle 18. The first 19 saved puzzle names are unchanged. The complete index matches the previous index with only `map-deadline` appended.

| Check | Result | Revision |
| --- | --- | --- |
| Learner | 8/10 → 9.5/10 | Start the independent task at 975 ms. Test the release instant. Move the late-reply case to 1,025 so Dan starts while the result travels. Explain the time units, field conversion and both names in the log. |
| Diagram | Mobile 7 → 9, desktop 9 → 9.5, explanation 8 → 9 | Enlarge the labels, align ticks, shorten the prediction, fit the code on a narrow phone and keep both navigation buttons together. The final wording asks for east’s remaining 200 ms, distinct from the 250 ms gap and 100 ms north read. |
| Technical review | 8.5/10 before corrections | Give the map’s own expiry a distinct 503 stopped response. Reserve 504 for the gateway. Report the next actual acquisition separately from the last clock check. Start the recording with Dan’s run. |
| Clarity and transfer | Clean lint | The main check changes the route, separates a sent limit from enforcement and revisits a second waiter. Optional answers are unnecessary for the three main questions. |

[Recorded experiment](../../labs/read-path/hop-deadline-output.txt) on Linux with Python 3.12.16 passed nine two-client schedules, three controls without Dan and rejected the missing header with exit 1. Python 3.13.5 passed all three two-client cases. The [browser checks](../../tests/read-path-limits.test.js) run the exported function at 108 positions and a return-time tie. New and existing read-path, workbench, practice progress and snippet tests passed 84 cases. Another 102 checks covered all system design diagrams without JavaScript, the five module chains, earlier saves and exports on desktop, iPhone-sized and Pixel-sized Chromium. Page, table, diagram and code also fit 320 and 360 CSS pixels. These are targeted suites.

[Limits and reproduction](../../labs/read-path/hop-deadline.md). The simulator uses idealized time. The HTTP run observes ordering under a bounded schedule on a single host. Keep cross-host deadline translation, an actual interruptible storage call across services and capacity under sustained load open.

## 25 December 2026 · A stale price at the end of the stream

Based on `935d746`. The [tenth Kafka lesson](../../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-10) follows the in-memory handover with a restart. A separate reader predicted all four outcomes, including the missed deletion, and rated the draft 9/10. The revised explanation states that each condition sees the row left by the preceding change and that each browser run starts fresh.

[Recorded runs](../../labs/kafka-replay/checkpoint-output.txt) and [instructions](../../labs/kafka-replay/checkpoint.md) cover six child exits per price. SQLite reopens at either the old or the new matching pair when both writes share a transaction. Saving the position separately leaves A at 17 or D still for sale. A deliberately split repair fails even with a final position of 9. The Python check compares every row and the list of replayed offsets. The browser test passed all three Chromium profiles, including SQL edits, original restore, changing the price to 21, progress across a reload and viewport width.

The browser models loss of unfinished work with rollback. Python actually exits the writer. Both use the same fixed input. A live consumer restoring the local checkpoint under reassignment, gaps in retained input and simultaneous owners remain separate checks.

## 25 December 2026 · Who can use the connection after a timeout?

On top of `8575d58`, [puzzle 18](18-waiter-deadlines.md) now separates the two-caller experiment from three [pool scenarios](../../course/system-design/18-waiter-deadlines.html#who-gets-the-only-connection). The second control uses the existing code component. Results have an independent status, table and reset. The original options and saved slug remain intact. The optional fourth case uses a real HTTP client that closes before reading a response.

The first independent reading scored 6/10. After definitions and a setup guide, the next reader scored 7/10. The next pass with the interactive rows identified an ordering problem. Splitting the browser exercises brought the browser part to 9/10. The side-by-side PostgreSQL runs and version checks lifted the whole puzzle from 7/10 to 9/10 on re-review. All three quiz answers were supported. The technical review caught a reset clock and a response drawn before pool return. Both are fixed. The trace now distinguishes a handler's decision from delivery.

[Commands and reference material](../../labs/read-path/http-cancel.md) and [measured output](../../labs/read-path/http-cancel-trace.txt) record three rounds of four schedules, an expected failing check when cancellation is removed, and four runs after changing Ben's short budget from 800 to 1600 ms. The two older PostgreSQL drills with and without rollback were also executed through the disposable server helper. The first run rejected Cara with 25P02 then returned west on process 38. The other returned west immediately on process 74.

Open. Carry a request's remaining time through another service, make the third arrival independent of the test gates, observe disconnects during the wait and handle network failure during cancellation. The current two clients have independent server-side waits and a shared test clock. The evidence says nothing about a native mobile lifecycle, production latency or automatic cancellation by a proxy.

## 22 December 2026 · Resale across two checkout processes

Base `988f652`. Puzzle 14 now links to the [concurrent resale lab](../../labs/parking-design/index.html#concurrent-resale)
without changing lesson IDs or the main quiz. The two HTTP servers run in separate
processes. Both read free, and the second must observe actual SQLITE_BUSY while
the first holds a write transaction. Both winner orders pass; five of six
intentional mutation schedules fail as predicted, and Ben winning masks the
wrong cancellation rule. Three final clean runs and the full result matrix
are in the [run record](../../labs/parking-design/README.md#resell-one-cancelled-ticket-from-two-checkout-processes).

The fresh learner rated the puzzle 9/10 and the initial lab 5/10: unclear HTTP
reply contract, ambiguous count and cancellation conditions, history versus
active IDs. Defined the reply and mutation rules before revealing the results,
added the actual insert and explained SQLite's write slot. A different blind
reader rated the puzzle 9/10 and revised lab 8/10 and predicted all requested
results (correct paths and mutations). Clarified that each schedule prints its
final history before checking the contract, added the one-order control, and
corrected “confirmations” to “inserts” in the earlier database-only exercise.
Expert review independently ran the fixture and all three mutants; no blocker.
No new diagram; existing diagram and progress keys unchanged. These are
simulated reader ratings, not independent human learner outcomes.

The full course build/lint, design, automation, brand, learning and internal
links checks are green (349 pages, 146 exported practice topics). Focused parking
browser suite passed 24/24 across desktop, iPhone-sized and Android-sized
Chromium profiles. Pinned Chromium download was denied; temporary Chromium 131
was used. No-JavaScript keyboard disclosure and width checks at 320, 390 and
1100 CSS px passed with no page overflow. The broad regression completed with 1,203 passes, three configured skips and zero failures (1,206 cases; Chromium 131, 7.7 minutes). It overlapped the last prose-only polish. On the exact final content, a separate rerun of the 24 parking cases passed. The pinned Chromium version is still unverified. GitHub Pages run [51071424089](https://github.com/trOnk12/Company-websites-/actions/runs/51071424089) deployed content commit `8c90af8` successfully. The public lab HTML, puzzle 14 HTML and downloadable Python runner were byte-identical to their locally checked counterparts. The root sprint and handoff updates were blocked by the publication control; the evidence is retained here, in the README and in the professional skills map.
Payment/refund reconciliation, cancellation during purchase, remote database
contention and interruption inside commit remain open.

## 20 December 2026 · Kafka prices and shipment charges

Blind text checks used the rendered practice chapter with answers closed.
The original price lesson scored 5/10 and the initial rewrite scored 7/10.
Both readers flagged missing background on SQL rollback and checkpoints.
A separate reader then scored the first four lessons 8, 9, 7 and 8.
A targeted recheck of the revised SQL exercise reached 8/10. These are
simulated reader judgments, not learner outcomes.

| Check | Finding and revision |
| --- | --- |
| Problem and prerequisites | Define producer and consumer through one shipment. Distinguish saving the next position from saving a bill. Explain a receipt row before the duplicate rule. |
| Mechanism and limits | The Kafka review distinguished never-written from empty, and a recorded price from the price served. The PostgreSQL review distinguished a known rollback from an unknown commit outcome on disconnect. Both edits are in the text. |
| Predict and change one condition | With the same keys C can be wrong. With the same final records its prior price can differ. With one receipt the bill can be wrong. Run details are in the [lab record](../../labs/kafka-replay/README.md). |
| Mobile and access | The 320 px table initially overflowed its container by 5 px. Shorter headers fit. Native disclosures work without script. No new diagram. The original five checkpoint identifiers match the base tree. |
| Checks and gaps | Clarity lint, build check, design and site links passed. A reader still needs local software to run the optional command-line work. The table and reasoning work without it. A live group writing to a shared SQL table is still open. |

## 18 December 2026 · Reuse the connection after stopping a PostgreSQL query

The first reader expected the next query to work as soon as the old one stopped. The revision identifies the failed transaction before the prediction, and a second reader then predicted both outcomes. The final prompt also makes the release of the lock explicit. The technical review confirmed the driver call, server evidence and same-session check. The optional exercise keeps the earlier three questions and both existing local drills.

## 13 December 2026 · Handoff on a real Kafka broker

The learner predicted all three deliveries and effect stores before looking at the answer and scored the lesson 8/10. The revised lab states what B does before asking for the final offset, explains the heartbeat and includes a sample console result. The technical review distinguished A's initial read from its explicit offset-0 commit. The revised fixture handles one record per poll and uses a pinned broker configuration bound to loopback. A failed trial may leave temporary groups on the disposable broker. No new diagram or progress migration was needed.

## 22 November 2026 · Course entry

Mateusz reported that the opening puzzles used vague language, introduced unfamiliar words before explaining them and left the first SQL example unclear.

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 00 | The first practice combined the booking rule, grouping, counts and SQL setup. The separate race also switched from B12 to interchangeable spaces. | Read two bookings by hand, then open an optional query with one filter. Change one space to isolate the result. Explain how the race counts accepted bookings. |
| 01 | The text switched between map reads and map requests. The storage extension assumed terms the main path had not covered. | Keep one name for the phone’s request, calculate the busy interval explicitly and use a hand tally before the optional code. |
| 02 | The title promised a winner, while the lesson demonstrated finding the saved result. The old code heading suggested a process restart. | Put reference 17 in the first request, follow the saved row across a lost reply, and describe the Python fixture as two connections. |
| 03 | The diagram assumed transaction vocabulary before it appeared in the text. | Explain transactions, the lock and both endings before the diagram. Ask the learner to distinguish a row containing zero from an update returning no rows. |

The fresh learner could answer all checks from the main path and identified the gaps above. The technical reviewer ran both inputs for each of the four code examples. The review covers puzzles 00–03. Later puzzles still need the same pass.

## 23 November 2026 · Lost reply and retry identity

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 04 | The lesson began with “stable identity”, “intention”, “arbitrates” and a large SQL block. It did not first show why one tap can become two bookings, and it used the word “idempotent” only indirectly. | Follow one tap and ID 17 through a lost reply. Compare four inputs in a table, show the duplicate-booking failure before the fix, name idempotency only after the behavior is visible, explain the handler line by line and move the minimal SQL proof into optional depth. |

Course lint passed. The targeted fresh learner scored the revision 8/10, answered all three checks with high confidence and found the simultaneous path causally complete. The four-frame diagram scored 8/10 in the visual pass: each frame changes visibly, the lost reply and same-ID retry remain readable, and no label is clipped. The correctness review first caught two real defects—the losing transaction was not implemented and the request ID was claimed after taking inventory. After the request row moved before booking creation, the reviewer passed the race, rollback, crash-recovery, retention, SQL and quiz claims with no blocker or major finding. The browser SQL check passed on desktop, iPhone-sized and Android-sized Chromium. Lessons 05 onward still require the same plain-language pass.

## 23 November 2026 · One exact position in history

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 05 | Cursor correctness, tuple comparison, indexing and query plans arrived in one dense block. The reader met database vocabulary before seeing the single page boundary it was meant to preserve. | Start with page one `9, 8`, insert session 10, and require page two to contain 7 without a repeat. Define a cursor before SQL, expand the two-field comparison into plain rules, explain the query line by line, and move index and plan work into optional depth. Keep the mutable-sort-field failure and add an explicit pass criterion. |

The fresh learner scored the final main path 9/10 and correctly predicted all three pages without reading the SQL result first. The visual review found no blocker or major issue on desktop or a 390 px phone; its wording correction now says the cursor value stays fixed while its record shifts on screen. The two SQL variants passed on all three Chromium profiles. The wider course and lesson-SQL run passed all 738 cases on desktop, iPhone-sized and Android-sized Chromium. Course clarity lint, both builds, 333-page/135-topic link verification and the 20,000-row Python measurement also passed. Lesson 06 onward still requires the same plain-language pass.

## 25 November 2026 · Read your confirmed write

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 06 | The old lesson mixed replica delay and cache age before showing how one confirmed booking could disappear. Its SQL measured cache age but did not let the learner reproduce a dependent read. The first revision also compared the required position with a row version instead of the replica's applied position. | Follow booking 301 from a primary at position 41 to a replica at 40. Carry `readAfter: 41`, choose primary, caught-up replica or bounded wait plus fallback, and keep failover durability separate. The runnable SQL now has a separate replica applied-position state; moving both apply statements repairs the read. Cache age remains optional depth and keeps the original observation time. |

The fresh-learner review passed after definitions moved before the diagram, the dependent-read term was explained, the ownership task became explicit and only the first of two diagrams received the lesson prediction. The correctness review passed the final primary/replica model, position gate, PostgreSQL version notes, routing choices and cache boundary. Course clarity lint, repeatable course/learning builds and the 333-page/135-topic link check passed. The two SQL programs were also executed directly with the vendored SQLite engine: the dependent read returned empty before replay, booking 301 after replay, and empty again when the required position was 42; the cache policies returned `show` versus `unknown` at age 33. After deployment, the public desktop render showed all four diagram states without the old overlap, and its browser SQL returned 1/0/1/1 rows by default and 1/0/1/0 when Result 4 required position 42. A fresh mobile screenshot remains unclaimed because the local Chromium payload was missing and the permitted browser download returned HTTP 403. Lesson 07 onward still requires the same plain-language pass.

## 25 November 2026 · One event through both crash windows

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 07 | The old lesson split the sender and consumer into “first puzzle” and “second puzzle”, introduced relay/consumer/trigger vocabulary before one complete trace and did not show the relay's unknown outcome. Its first revision also treated a dashboard commit as the acknowledgement behind a generic Kafka-style `published` marker. | Follow booking 301 and event 41 through one sender transaction, a direct dashboard acknowledgement lost before the sent mark, and a replacement delivery that adds zero rows. Define relay and consumer effect before use. Keep the two-commit failure and out-of-order state as optional depth. Explicitly separate direct receiver acknowledgement from Kafka broker acknowledgement and the consumer's own effect/position boundary. |

The fresh learner passed the final render and could predict every stored state, explain why delivery repeats and distinguish one consumer effect from exactly-once network delivery. The correctness review passed after the direct/Kafka acknowledgement distinction, authoritative per-booking version rule and two missing failure tests were added. The vendored SQLite engine produced `(1,1)`, `(1,1)`, `(0,1)`, `(1,1)` for the main trace; without conflict handling it raised a uniqueness error; the sender variants produced zero/zero after rollback, one/one after commit and one/zero for the broken boundary. Course clarity lint, repeatable builds and the 333-page/135-topic link check passed. The public browser reproduced the default trace, the premature-published state with one published marker and zero dashboard rows, and the uniqueness error without conflict handling. Its visual pass found and fixed a clipped Dashboard heading. Lesson 08 onward still requires the same plain-language pass.

## 25 November 2026 · One queue through overload and recovery

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 08 | The old lesson mixed an unlimited queue, a bounded queue, rate limiting and deadline admission without one continuous trace. Its first rewrite also said no capacity served old work, hid repeated assumptions inside recursive SQL and showed second 15 without proving it was the first full second. | Follow one 300-place queue from 120 arrivals/s through refusal and recovery. Count retries as arrivals, distinguish ongoing completions from zero net backlog drain, keep every model assumption in one parameters row, explain one repeated simulation step and query the earliest full second. Keep deadline admission as optional depth. |

The fresh-learner and technical reviews passed after the corrections. The vendored SQLite engine reproduced 300 queued and 900 refused at second 60, drainage to zero at second 75 without retries and a queue still at 300 at second 120 with 20 retries/s. Ending retries at second 70 produced 200 queued at second 75 and zero at second 120. Raising retries to 21/s added one refusal per recovery second; shortening the queue to 100 increased total refusals while reducing its drain time. Course clarity lint, repeatable builds and the 333-page/135-topic link check passed. Browser execution is recorded separately after deployment. Lesson 09 onward still requires the same plain-language pass.

## 26 November 2026 · One hot lot across sixteen owners

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 09 | The old lesson mixed table partitioning, distributed storage, hot keys, rights transfer, live movement and rendezvous hashing. The first rewrite also asked for a routing prediction before stating the rule and implied that request routing alone created duplicate state. | Follow one fixed workload: 1,000 equal-cost writes, including 700 for west, across sixteen owners of capacity 100. State the same-lot routing rule before prediction, calculate the hot owner's 600/s queue growth, and separately demonstrate the extra independent-copy assumption that makes balanced request routing unsafe. Keep PostgreSQL table pieces and local rights as explicit optional depth. |

The fresh learner scored the final lesson 9/10 and answered all three main checks with high confidence. The expert review first caught an assertion that blocked the repair mutation and incomplete transfer accounting; both were corrected, and the final review passed. The visual review first found stale hot-owner bars and a moving marker covering the duplicate state; the final four-state diagram scored 9/10 after isolating the final state and moving a stable west marker beside the bars. The Python fixture and nine automated runs reproduce 700/600, 63 and two unsafe grants by default; 32 owners leave west at 700; 100 west writes remove its overload; routing both last-space requests to the lot owner yields one grant. Clarity lint, repeatable builds and the 333-page/135-topic link check passed. Public verification after `dd034ca` confirmed the rewritten lesson and runnable output at the existing URL, all four mutually replacing diagram states and no desktop document or SVG-label overflow. Lesson 10 onward still requires the same plain-language pass.

## 29 November 2026 · One confirmed grant through a split

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 10 | The old lesson introduced a replicated log, election eligibility, old-term commit restrictions, CAP and linearizability before completing one client-visible failure. The first rewrite also counted mere reachability as commit evidence, allowed position 2 without a matching position 1 and hid Ada's confirmed prefix in the final diagram. | Follow Ada's decision 1 from durable majority copies and success, through isolated A's uncommitted Ben entry, to B and C's complete prefix and final repair. Count matching durable copies rather than reachable members, reject a skipped prefix and keep election and older-term rules in optional depth. |

The first fresh learner and visual reviews scored 6/10; the expert found three major model or presentation defects. After correction, the targeted learner scored 8.5/10, the visual review scored 9/10 and the expert passed with no blocker or major finding. The safe fixture retains only Ada's confirmation; the injected minority acknowledgement leaves confirmations for Ada and Ben while the repaired history contains only Ada and the no-op. The fixture also rejects position 2 until C receives position 1, and the five-member variants distinguish two from three matching copies. Twelve automated fixture runs passed across the three configured projects. Clarity lint, repeatable builds and the 333-page/135-topic link check passed. Browser SQL and screenshots remain to be checked after deployment because the pinned local Chromium payload is unavailable; direct SQLite execution returned deny, deny, grant. Lesson 11 onward still needs the same plain-language pass.

## 2 December 2026 · One late charge and one refund obligation

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 11 | The old lesson introduced sagas and compensation before one complete outcome. The first rewrite revealed its prediction in the diagram, failed to reread Ben's owner record after the late message and visually hid the provider's successful refund behind a lost reply. | Follow `hold-ada` from 10:00 through expiry, Ben's booking and `charge-91`. Preserve Ben, create one refund obligation, lose the refund reply and query the same refund identity. Ask the prediction before the outcome, assert `seat_owner=ben` after both deliveries and show provider success separately from the service's pending state. Keep saga vocabulary after the trace. |

The first learner scored 7.5/10, the first visual review 7/10 and the expert found one major test gap. The fixture now rereads Ben's ownership after the late message and its duplicate. The lesson states that its schedule is serial, scopes the smaller SQL exercise and explains the exact-deadline conditional-write requirement. Final learner 9/10, final visual 9/10 and the technical review passed without a blocker or major finding. The three fixture variants passed nine executions across the configured projects. Direct execution with the vendored SQLite engine retained Ada expired, Ben confirmed and exactly one pending refund row. Clarity lint, repeatable builds and the 333-page/135-topic link check passed. The deployed page then showed five steps with no document overflow, gated the outcome behind the step-two prediction and returned Ada expired, Ben confirmed and one pending refund row from browser SQL. Local Chromium remains unavailable. Lesson 12 is the next plain-language review.

## 3 December 2026 · One request split at the connection boundary

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 12 | The old lesson introduced an objective, budget burn, rollout comparison, percentiles and diagnosis policy before showing where one request spent its time. The first rewrite also called total request time driver wait, overstated returning one connection as a repair, rendered the fixture path as plain text and inherited unrelated prerequisite cards. | Follow one 950 ms request through pool acquisition, query completion and reply. Subtract adjacent timestamps, compare an equal-total slow-query trace, and reproduce both mechanisms with one actual SQLite connection. Put production metrics and the service objective in optional depth, make the fixture link public and keep the main path independent of cursor or Android-process vocabulary. |

The final fresh-learner, technical and visual reviews passed without a blocker or major issue. The visual review confirmed that the proportional 920 ms/12 ms diagram contributes information, the prediction gate hides the answer and no unrelated prerequisite card remains. The fixture asserts both timing-dominance conditions and exact stable output; its nine targeted tests passed across the configured desktop, iPhone-sized and Android-sized projects. Course clarity lint, repeatable builds and the 333-page/135-topic link check passed. The full local browser suite could not start because the runner lacks Playwright's pinned Chromium payload. The deployed page then showed the new summary and diagram without page overflow or prerequisite/GIF cards, opened step three only after the correct prediction and exposed the public fixture link. Production evidence remains open for correlating one trace across the real pool, driver and database wait state under concurrent load. Lesson 13 is the next plain-language review.
## 3 December 2026 · Restore the receipt that a bad release deleted

| Lesson | What the review found | Revision |
| --- | --- | --- |
| 13 | The old diagram revealed the prediction at the stop marker. The first rewrite still asked the learner to use recovery vocabulary before defining it, gave no controls for the editable SQL and drew later receipt 30 flowing out of the original log. | Follow receipts 10, 20 and 30 through a saved copy, a named stopping point and a separate sales journal. Reveal the recovered IDs after the prediction, show 30 coming from the journal, and use the exact SQL buttons and receipt pairs to explain the repair. |

The learner review improved from 6/10 to 8/10 after the explanations and controls were revised. The picture review improved from 7/10 to 9/10 after the arrows and final state were corrected. The technical review verified all quiz answers and all three SQLite states. It also prompted separate treatment of the time-limit example and an explicit gap between commit and log archival. Clarity lint, repeatable builds and the link check passed. The native PostgreSQL drill was verified earlier on 17.6 and lacks a new run here. The next professional test remains a production-sized remote restore, with independently verified later sales and interruption measured through reopening.

## 3 December 2026 · Protect Friday B12

Puzzle 14 used to switch between parking review, concert seats and social feed performance in the opening. The main path now follows Ada and Ben through the same Friday purchase under two rules. A separate feed section uses deadline math to transfer the method. The learner review improved from 6/10 to 8/10 after the data model, empty result and exact edit locations were explained. The picture review scored 8/10 and caught dark chair cells in the rendered export. The export now uses a light fill, and the final frame shows one sale. The technical review reproduced all four SQLite variants and verified the concurrent fixture. Five final native runs included wins by both buyers. A full HTTP purchase and payment drill under contention remains open.

## 3 December 2026 · From arrival to a map reply

The learner pass found that 15 needed one worked input pair, 16 needed an explicit boundary between pending and saved answers, and 17 needed concrete instructions for the two probe replies. The first 18 pass scored 7/10 because the schedule and output were difficult to reconstruct. It now has one start time, three observed schedules and a smaller HTTP explanation. All four scored 9/10 in the rendered-text re-review. The technical pass verified unchanged outputs for the 12 pre-existing model choices and found that the new two-timeout trace needed to expose pending membership. Its added column and native assertion now distinguish unfinished work from a reply the caller no longer awaits. Model tests, native HTTP, clarity lint and build checks passed.

## 3 December 2026 · Stop the old query and keep the new one

The depth exercise in puzzle 18 starts with a paused read and one remaining caller. The first learner review scored 7/10 and found the overlap and the expected failed check hard to reproduce. The revision specifies which query is paused at each step, the exact broken line, the expected assertion and the recovered result. The second review scored 9/10. The technical pass reproduced both orders and the broken case. It also prompted an immediate release of the paused replacement after the failed check, so the learner sees the assertion promptly. The original diagram and three quiz questions are preserved.

## 3 December 2026 · Read the first SQL query by hand

Puzzle 00 now shows the three-line question before the setup. A worked row connects each clause to the booking table. The learner predicts the result, changes the filter to the wrong column, restores it, then edits Ben’s starting booking. The learner scored 9/10 and answered the three main questions from the original path. Both reviewers reproduced the variants. The browser editor returned two, zero, two and one row; the last named Ada. The diagram and saved puzzle identity are unchanged.

## 4 December 2026 · A value of zero and an update of zero rows

The fresh learner scored puzzle 03 at 8/10 overall and the optional drill at 9/10. They predicted all four results and answered all three existing quiz questions. The review prompted explanations of the setup and result column names, an ordinary read during an unfinished write, and the alternative for the two-row duty check. The technical reviewer independently ran the exact SQLite worker and checked the edits, reset behavior and assertions. Their feedback qualified the warning about a separate count. The diagram, slug and main questions were retained.

## 21 December 2026 · Cancel one sale, preserve its replacement

The old seat test could pass while a stale cancellation removed a later
purchase. The new optional step compares the exact ID returned by the
update with the tickets still valid for entry. A test with Ben alone misses
the defect. The browser test changes the buyer, restores Ada and executes
the displayed repair verbatim. It also checks the previous completion list
after a reload. The chapter and local lab had no page-width overflow at
320, 390 and 1440 pixels. Inspected both 320-pixel views.

Three runs of all six [process exit schedules](../../labs/parking-design/README.md#which-ticket-did-the-retry-cancel)
produced identical output on Python 3.12.16 and SQLite 3.55.0. Replacing
the ID condition with the seat condition failed on the second schedule,
which expected zero changes and saw one. Clarity lint passed. No new
diagram, independent learner score, payment or mid-commit result.

## 21 December 2026 · Shared bill and an already active Kafka peer

The sixth practice lesson in the Kafka chapter extends the earlier receipt
and handoff cases. It begins with a three-charge bill and states the
expected total before introducing the two consumer processes. The learner
predicts each saved offset and amount, changes the insertion guard and
then moves A's offset commit. It provides the exact files and command to
reproduce the process failure. The table and native answer disclosure fit
a 320 px viewport with JavaScript disabled.
Two runs of all three real group handoffs passed on Kafka 4.1.1, JDK 21,
Python 3.12.16 and SQLite 3.55.0. Under the unsafe rule all receipts and both
offsets were correct, but the bill was 23 instead of 20. The guarded version
kept 20. A mutant shared_bill.py that always adds failed at B's replay of
E7 with insert/addition result 0/1 instead of 0/0. See the [run record](../../labs/kafka-replay/README.md#keep-the-bill-correct-when-an-active-peer-takes-over).
Clarity lint, links and generated pages passed. The 24 targeted Chromium
checks included the new exercise, the existing handoff and compaction
material, and both old and new practice progress on desktop and two
emulated phones. No independent learner score or production payment
result is claimed.

## 21 December 2026 · Deleted products after an outage

The seventh Kafka practice lesson starts from the same price-list model as
lesson 4. The example separates deletion-marker expiry from historical price
loss. It defines what the reader actually receives before asking for the
three maps, and the answer tests full key/value sets instead of offset
equality. The real broker experiment waits for observed disappearance
rather than treating a clock reading as evidence. The short expiry setting
applies only to a disposable topic. Current-state recovery while new writes
arrive and production cutover are not established by this test. No prior
lesson is reordered. See the [recorded runs](../../labs/kafka-replay/README.md#rebuild-a-cache-after-a-deletion-marker-expires).

## 21 December 2026 · A stale replacement after a live update

Lesson 8 keeps the same product and key model but changes the recovery
assumption: the old copy is still serving and updates continue. The
first decision compares the actual maps, not vocabulary. The second
shows why equality at offset 7 cannot justify a later unconditional switch.
The Java snippet explains the identity comparison and pairs the immutable
prices with their next offset. The browser covers four policies and the
real-broker trace covers three controlled runs plus a failing unsafe
switch. The response from an earlier request remains coherent.
[Run record and limits](../../labs/kafka-replay/README.md#replace-a-live-price-cache-without-regressing-its-position).
This is a local in-memory safety check; it does not claim independent
learner review, a durable checkpoint, a cross-partition cut or live
service availability under load. Existing identifiers were not reordered.

## 24 December 2026 · Refuse an old consumer at the database

Lesson 9 is appended after all eight existing Kafka practice lessons.
A strict learner (8.5/10) predicted the two final bills and writer tokens
before seeing the answer, but requested the partition for E9, the action
on mismatch and the stored writer/epoch. The expert (9/10) confirmed the
actual classic-group poll timeout and two PostgreSQL blocking PID edges,
identified the version-display bug and asked for full intermediate and
final receipt/ownership assertions. These corrections were made. A final
fresh learner (9/10) reproduced both final states and explained why the
transfer case serializes the ownership change; the token/epoch wording was
clarified. This is an appended practice exercise using existing controls,
not a new diagram. No previous lesson object, order, anchor or progress
key changes.

The [new lab](../../labs/kafka-replay/fenced_bill.md) connects actual Kafka
clients and PostgreSQL over TCP. Compare an unfinished live event write with
another writer waiting on the bill; then wait for the broker to reassign
A's partition, have the replacement install epoch 2 and reject the late
A/1 transaction after its blocking read. Both repaired and intentionally
broken runs retain the same final bill of 24, four receipt IDs and next
offsets 3/1. Only the broken run has E7 applied by A/1 after epoch 2 commits;
the repaired run shows B/2. Future work: trusted claim authorization/recovery,
competing claimants, broker/database failures and independent deployed
consumers. The exercise verifies the database ownership boundary, not the
exact instant of Kafka reassignment.

Final native fixture: two normal and two deliberately broken executions
on Kafka 4.1.1 (be816b82d25370ce) and PostgreSQL 17.6 over TCP. Four
unique topics/groups and schemas; both normal runs passed, both mutants
exited nonzero for exactly the stale-writer assertion. All eight real
blocking PID checks passed and all final offsets were 3/1. The
[raw run records](../../labs/kafka-replay/fenced_bill_evidence.json) retain
client versions, both locks, intermediate bill, full receipt provenance,
ownership rows and offsets. The observed takeover delays were 15.746–16.630
seconds under a 15-second max poll interval; this is not a failover SLA.

Portal checks: course build, clarity lint, generated course/design/automation/
brand/learning checks and link audit (349 pages, 148 exported practice
topics) passed. The focused Kafka, practice-chapter and progress checks
passed 42/42 across Chromium desktop and two mobile profiles. Verified
all old practice entries and order unchanged. The full 1,212-test run
using a temporary Chromium 131 binary and 120-second test limit was
stopped after 158 passes and one failure on the unchanged BLE timetable
diagram (a caption remained hidden in a 5-second assertion). The same
BLE case then passed independently across all three profiles (3/3).
A complete green full-suite run is still owed; no checked-in browser
timeout or test condition was weakened.

Published in `d2a95cc1679e` on main and the session branch. GitHub Pages
run 51598998665 succeeded. The live lesson HTML, first evidence guide,
Python runner, JSON evidence, progress index and offline vault matched
the committed bytes. The next agent should read the skills map and this
entry; root coordination files were read, not rewritten.

Follow-up transfer (same day): added `--old-first` to run the answer's
reverse lock ordering, rather than only reasoning about it. A receives E7
before losing its Kafka assignment and locks the database row while its
token is still valid. B's claim waits on A; the observer sees A/1 and bill
19 before A commits. B's update commits later, then B deduplicates E7.
The two final receipts A/1 (mutant and reverse schedule) are identical, but
only the mutant happens after the database claim. Independent expert
review 9/10 found no correctness blocker and requested clear wording for
the historical report field `stale_outcome`, now documented. Final runner
normal, mutant and old-first runs all reached the expected verdict and
all six blocking checks passed. The seven-run evidence is recorded via
the same link. All three new-lesson browser tests passed again after the
runner/guide update (3/3).

## 25 December 2026 · A cancelled command is not a returned connection

Based on main `dde1c01`. Added one lesson to *Choosing boundaries that
hold during overload*: [Why do new reads time out after an old SQL query
is cancelled?](https://pachulski.dev/course/system-design/chapter-choosing-boundaries-that-hold-during-overload.html#lesson-4).
The earlier three lesson titles, URLs and progress keys are unchanged.
The new lesson predicts the pool queue before showing the repair, gives
two hints, and changes the burst from two to four readers for transfer.
Read the [local experiment](../../labs/read-path/pool-cancel.md) and
[actual captured trace](../../labs/read-path/pool-cancel-evidence.txt).

- PostgreSQL 17.6 over TCP, Python 3.12.16, Psycopg 3.2.13 and
  psycopg_pool 3.2.6. Two reused pooled sessions, one holder, one observer.
- Final runner: three normal two-reader rounds, two normal four-reader
  rounds, two deliberately broken two-reader rounds and one broken
  four-reader round. Fourteen newcomer successes on the returned
  original session; eight acquisition timeouts before SQL in the two
  nonzero mutant runs. All eight rounds show lock waits, SQLSTATE 57014
  and zero available connections after rollback, with both original
  sessions usable again at the end. Actual client interval samples and
  commands retained; no production performance claim.
- Strict fresh learner **9/10**, correctly predicted all outcomes and
  transfer; clarified checkout, SQLSTATE, broken variant and the checked
  acceptance condition. Independent expert **9/10**, no correctness
  blockers; added the explicit zero-available assertion after rollback,
  bounded observation of B and a more precise fallback-timeout comment.
  Repeated every schedule and added the four-reader mutant evidence.
- Build, course lint/check, design, automation, brand, learning and
  site links passed (349 pages, 149 exported practice topics). All
  15 practice-chapter browser cases passed across desktop and both
  mobile Chromium profiles, including previous and new progress.
  This is targeted verification, not a completed full-suite claim.
- Next: a real HTTP service with independent client deadlines,
  cancellation propagation, production driver/pool trace correlation
  under sustained representative load and network-failure handling.
  Docker Engine and AOSP device evidence remain open: this environment
  has no Docker binary/socket, Linux capabilities or cgroup mount.
  See [six-area skills map](../PROFESSIONAL-SKILLS.md) and
  [coverage](../COVERAGE.md). Root coordination files were read, not
  rewritten; this note is the next-session handoff.

Follow-up broad browser pass on the same publication: the 1,215-case run
was stopped after 93 passes and seven failures at six workers. Six old
course-chain checks reached their default test timeout and one old
Android diagram step failed. All seven passed when rerun in isolation
with one worker (7/7); no test expectations were weakened. Full suite
completion is still open. The Pages deployment was checked against the
lesson, guide, program, retained evidence and progress index; all five
live files matched the committed bytes.


## 27 December 2026 · Which position should the replacement trust?

[Kafka practice 12](../../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-12) extends [practice 11](../../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-11) from manually assigned partitions to actual group reassignment. Review: fresh learner 8/10, second learner 9/10, both independently predicted all four results. Clarified offset numbering, the transaction promise, the old reader versus item A, explicit stale group commit, the producer, and resetting the initial checkpoint before the repair. Technical review reproduced all four query row sets and SQLite-level effects. The fixed consumer passes database positions in the group assignment callback. It does not update the broker's checkpoints; a real run checks them, the exact received records, and the reopened database. The local broker bootstrap address must be one loopback endpoint.

[Native evidence](../../labs/kafka-replay/group-resume-output.txt): 12 schedules (3 repetitions, 4 conditions), six expected failed business assertions and six successes, pinned Kafka 4.1.1 and Python client 2.12.2. The browser report is not a Kafka simulation; it models the starting-offset choice using exact records. The actual broker group test also verifies who was assigned and which records were subsequently delivered. A crashed claim, stale live owner, broker failure and continuous writes remain unqualified. Prior practice IDs and links preserved.

Final source/build check, lint, design and site links passed. The browser case passed on all three Chromium profiles at 320 CSS pixels, with all four result sets and preservation of the two practice saves after reload. A 360px direct-link inspection confirmed the explanation, SQL and result tables fit. Previous Kafka practice-11 Android check passed in isolation after its initial timeout. A wider regression run was still in progress at release preparation.


## 27 December 2026 · Recover an interrupted ownership claim

[Kafka practice 13](../../course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-13) separates claiming from applying an offset. Two fresh learners scored 9/10, independently predicting all four cases. Clarified group, partition, write-token condition, atomic price/next update and the exact schedule: C pauses after its claim until A's old write and delayed claim are attempted. Technical reviewer independently ran the four report statements in SQLite, identified Python 3.11+ for the error-code attribute, asked C/B to capture the actual row epoch and requested child cleanup before directory removal. All fixes adopted. A 360px mobile inspection caught squeezed result headers; the report now groups the four checkpoint values in one compact cell with its order explicitly defined.

[Actual recorded broker experiment](../../labs/kafka-replay/claim-recovery-output.txt) runs 12 schedules, six expected business assertion failures and six successful repairs. All 12 observe SQLite writer contention; the stale original write token never succeeds. The mutated claim yields a fresh token, preserves C's actual Kafka assignment, and prevents C from applying the final price. The test checks exact claim and write histories after reopening. Python 3.12.16; pinned Kafka 4.1.1 and client 2.12.2. The remaining production qualification is issuer validation, concurrent authorized claims, multi-partition ownership, broker failure and durable shared storage.


## 27 December 2026 · Reread all thirteen Kafka lessons

A fresh reader read the complete chapter and predicted every exercise outcome (9/10). Identified partition-local compaction, the reverse live publication race and the boundary of the claim-check guarantee. Revised lessons 4, 7, 8 and 13, without changing their titles or progress keys. The follow-up reader independently predicted both split-key replay orders, the old and empty-cache results, the reverse race, and both commit-then-claim results (9.5/10 for each revised lesson). One remaining micro-clarification was applied: token/next checks and price/position updates all belong inside the same write transaction. An active publisher that loses a comparison discards already-covered work or recomputes from the current view.

[Partition-scope experiment](../../labs/kafka-replay/partition-scope-output.txt): two different prices (11 and 12), each with same-partition and split-partition routing. Exact retained records from both partitions prove actual cleaning, using distinct control keys W and Q. Two successful repairs, two intentional failures. [Reverse race](../../labs/kafka-replay/live-rebuild-reverse-output.txt): two successful guarded Java runs, unsafe active writer rejected with next 10 and A=19, earlier unsafe replacement rejected with next 7. Kafka 4.1.1, client 2.12.2, Java 21.0.13.1; all disposable topics removed. The lesson 7 tombstone routing boundary follows the same partition-local guarantee, not a separate new broker trace. The native exercises are not a production failover, global ordering, authentication or durable multiprocess proof.

Phone delivery: the new partition-scope, claim-recovery and reverse-race exercises open as sections on the existing styled lab pages and link back to the exact lesson. The raw source and trace remain downloadable. All 45 targeted practice checks passed before the final link refinement; final navigation-specific checks are retained in the handoff.


## 29 December 2026 · A shard misses the deadline

A reader reviewed the lesson and standalone lab (8.5/10), then a second reader solved the four cases and transfer without the worked results (8.5/10). Defined exactness, why three candidates from each shard suffice under the common order, and the difference between a ceiling and an observed score. The second reader correctly predicted that missing coverage and exact ranking can coexist. Clarified that the transfer gives a bound on possible IDs rather than proof that an item exists. In the equal-score case only North's data and bound change.

[Five recorded cycles](../../labs/read-path/top-three-output.txt) on three real loopback listeners: 20 controls or repaired decisions and 10 intentionally false exactness claims. Each request carries the fixed dataset version. North's handler waits until the decision for late cases. The check compares exact ordered IDs against all shard rows and requires the missing-shard list even for the safe 91 bound. The 92 equality mutant misses oak, and the stale 91 mutant on version map-v2 misses an actual 99. Verified source-linked reading for partial results and scatter/gather. The executable uses precomputed bounds, held replies and immutable datasets. It does not derive distributed bounds or qualify production latency, cancellation, recovery or availability.


## 30 December 2026 · A sender resends E7 after broker restart

The first blind learner independently reached 1,400 / 1,400 / 2,100 cents but rated the framing 7/10 because the single partition, send order, durability assumption and agent making the offline attempt were implicit. The revision states those boundaries and names the store's separate durable marking operation. A second blind learner scored 9/10, correctly predicted all pending rows, journal positions and bills, and distinguished the amount and position transfer cases. Clarified when to inspect pending rows.

[Native evidence](../../labs/kafka-replay/broker-outbox-output.txt) records an actual Kafka 4.1.1 process killed and restarted on the same files, an offline timeout, and real producer subprocesses. Checked the release SHA-512. In the after-append case the initial process receives an acknowledgement for E7 at offset 0 and exits immediately before marking the outbox row. A new producer session appends E7 at 1 and E8 at 2. A SQLite receiver reopens the receipts and bill. It charges 1,400 cents with the insertion guard and 2,100 without it. Both cases retain E7 and E8 receipts. This verifies local broker process loss with storage intact and a fixed sequence of two events. Leader election with multiple replicas, actual disk loss, a concurrent sender, load and provider-side payment idempotence remain separate acceptance checks.


## 31 December 2026 · A leader without enough in-sync replicas

The first blind learner independently predicted the log and responses, but rated the framing 6/10. Defined offsets, named the threshold, specified that only the leader replies and all current in-sync copies have the record before an all-ack response. Made D a separate leader-only branch and stated the error is before append in the controlled schedule. The revised blind read scored 8/10. All predicted reads and offsets matched. Its remaining question prompted an explicit statement that the minimum applies to acks=all writes and leaves reads of committed records available.

The [fixture](../../labs/kafka-replay/replica_failover.py) uses a dedicated KRaft controller, three loopback brokers, one partition with replication factor three, and a topic minimum of two. It waits for the broker-reported ISR, kills the observed leader and then the remaining follower, verifies exact reads at ISR one and checks the concrete first refusal with producer retries disabled. In the repaired run C appends only after a follower catches up. The full log is A, B, C. In the leader-only run D is acknowledged with both other broker processes down. Its eventual propagation gives A, B, D. That run deliberately violates the two-copy rule and does not demonstrate loss. The [terminal record](../../labs/kafka-replay/replica-failover-output.txt) compares both variants. Host/storage loss, controller-quorum failure, supervision/alerting and sustained write load are separate field gates.
