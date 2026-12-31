# Review log — Android from the foundation

## 31 December 2026 · Roadmap from foundations to field evidence

The [roadmap](ROADMAP.md) connects all 23 main puzzles and 39 practice lessons to ordered assessment, changed conditions and named evidence. It is not a new puzzle or diagram. Verified linked paths and kept the distinction between local fixtures, guided phone exercises and field checks. AOSP service registration/operation traces on a named build and CPU-quota evidence under a constrained runtime remain open; the roadmap does not claim either has been executed.

## 29 December 2026 · Will the same Parcel fit?

Two independent reviews of [puzzle 19](19-how-big-can-a-binder-call-be.md) each rated the first pass 8.5/10. The introduction now separates the impossible 3 MB message from two smaller calls. The comparison names the two occupancies. A different app needs permission to read the private file. The quiz checks that distinction and the possibility of a failed reply. Android's documentation is linked in the puzzle. The numerical model assumes one free region and ignores overhead.

A visual pass on eleven screenshots rated readability 9/10 and diagram accuracy 8/10. Moved the rejection cross clear of the Binder label, stopped the phone arrow at rejection, labelled the shared buffer and spaced the envelopes apart. Rechecked the rendered states and rebuilt the four-frame download. Both SVG titles leave the outcome to the learner.

[Browser tests](../../tests/binder-learning.test.js) check the hint, saved decision, exact fit, first failing increment, practice handoff, two review intervals and script-free fallback. A code review exposed the need to wake an open tab and close the answer after retry. The fix also moves focus to the next heading. Four pages passed the selected axe rules and width checks from 320 to 1440 px, including doubled text and adjusted spacing at 320. These are engineering and reviewer checks. The learning outcome still needs observation.

## 25 December 2026 · Shared first or apart first?

Base `bf5fd0d`. [Linux lesson 11](../../course/android/chapter-read-linux-resource-evidence.html#lesson-11) asks whether switching CPU placement saved 8.9 ms. The SQL exercise mixes the first pair from lesson 10 with three [apart-first pairs](../../labs/linux-scheduling/service-wait-reversed.txt). Row 4 lost 8.9 ms. The worker waited 112.6 ms less and used 121.4 ms more CPU time. The recordings alone cannot explain the change in CPU cost.

The fresh learner scored the draft 8.5/10 and caught a question that expected the reader to know NULL. The revision asks what can be inferred first, introduces column naming and CASE, and connects row 4 to round 3. The technical review scored the draft 9/10. Clarified rounding, recovery of a missing label and the handling of small wait changes. One review run stopped early when the wait reduction missed the threshold. The revised script retains small differences and completes the remaining pairs. It still rejects invalid measurements immediately. A [deterministic test](../../labs/linux-scheduling/test_service_wait.py) checks both orders with synthetic reductions of 29, 30 and 40 ms.

Rechecked the final script with [both orders](../../labs/linux-scheduling/service-wait-both-orders.txt) during a browser test run. Both series exited 0 and all six elapsed reductions exceeded 30 ms. Sampling the wrong thread with reversed order exited 1. Keep all recordings. Neither the order nor the background workload was isolated across runs.

The focused browser suite passed 105 cases across three Chromium profiles. The new test reconstructs each placement from the two CPU numbers and compares all six SQL versions with the saved readings. It verifies the unknown result, manual repair, reset and earlier progress after reload. Inspected the editor and table at 320 CSS pixels and checked page width at 320, 360 and 1280. No physical phone test is implied.

## 25 December 2026 · Does less waiting meet the target?

Based on `5728700`. [Linux lesson 10](../../course/android/chapter-read-linux-resource-evidence.html#lesson-10) fixes the amount of arithmetic, building on lesson 6’s fixed CPU cost. [First run](../../labs/linux-scheduling/service-wait-output.txt) and [repeat](../../labs/linux-scheduling/service-wait-repeat.txt) distinguish time spent running from ready wait and elapsed time. The same worker served six requests in each run. Each pair kept the worker eligible for the same CPU and changed the competitor’s CPU. The observed elapsed savings were 4.1, 3.5, 4.2, 31.2, 51.7 and 0.5 ms. Only two met the 30 ms goal. The wrong-thread case exited 1 in both checks.

Independent learner review scored 9/10. Technical review scored 8.5/10 on the draft. Explain the sign reversal between the recording and the report, distinguish two requests from two program launches, show the order effect and separate a successful measurement from meeting a latency goal. The [notes](../../labs/linux-scheduling/service-wait.md) explain the missing quota evidence and why the observations cannot establish the cause of the increased CPU cost.

Clarity and static checks passed. The focused run passed 87 cases covering the Linux and Docker exercises, AOSP model, Kafka checkpoint, SQL editor, chapters and saved progress on three Chromium profiles. The 18-case runtime rerun after final formatting includes all five query choices, edits, restore, progress across reload, linked puzzles and phone fit. The [test](../../tests/diagnose-runtime.test.js) now compares query inputs directly with both recordings. The editor fits 320 px without clipping the first line. The final index differs from `185939f` only by the two additions. No actual device, Docker daemon or fixed CPU quota was available here.

## 25 December 2026 · Trace the listener across two processes

From `f4ca4d7`. In [Linux lesson 9](../../course/android/chapter-read-linux-resource-evidence.html#lesson-9) the [actual activation output](../../labs/linux-open-file/activation-output.txt) gives the worker and launcher different sockets for descriptor 3. Read the observations in time order. Matching the port alone or the local descriptor returns both PIDs. The listener inode returns 10. The extra browser row for 18 is hypothetical. [Move the inherited descriptor](../../labs/linux-open-file/README.md#one-socket-under-two-descriptor-numbers) to reproduce that mechanism with two live processes.

On Linux 6.18.64 with Python 3.12.16 and systemd 257.13, both activation modes answered a request and the replacements read a byte. Three runs each of `socket_owner.py` with no argument, `--duplicate-first`, `--with-helper`, `--without-passing` and `--move-in-helper` passed. Changing the helper assertion to demand the original descriptor failed in the last case. The first independent review scored 7/10 for a missing socket explanation. After identifying the two socket roles before the query, the next reading scored 9/10. The exercise now distinguishes accepting a new connection from reading more requests on one existing connection.

The host supplied a launcher. A managed systemd unit or restricted container and scheduler observations with a controlled cgroup quota remain separate field checks.

Every course-clarity run adds a row: what changed, the lint result, and the fresh-learner scores
("a beginner can follow this without outside help", 1–10). Newest last. Pass bar: lint clean and every
puzzle ≥ 8.

| Date | Version | Lint | Fresh-learner scores | What the review found → what changed |
|---|---|---|---|---|
| 2026-11-13 | v1: 7 puzzles, boxes-and-text diagrams | (lint didn't exist) | not scored | "process", "kernel", "page", "fork" never defined; puzzle 0 contradicted puzzle 5 (letter straight to the main thread vs Binder thread); 7 clashing analogies; strawman questions. → One world (house, town hall, post office, clerk), moving diagrams, misconception questions. |
| 2026-11-13 | v2: 7 puzzles rewritten | 65 → 0 (structure rules only) | 6 · 6 · 5 · 5 · 6 · 6 · 7 | Every subtitle used words explained later; "framework", "lifecycle", "permission", "driver", "the system" never taught; puzzles taught 7–8 concepts; answers copied from captions. → Glossary + vocabulary lint (36 problems found); course-author skill; module 1 rebuilt. |
| 2026-11-14 | v3: rebuilt, 16 puzzles in 3 modules | clean | 9 · 8 · 8 · 7 · 8 · 7 · 7 · 7 · 8 · 7 · 7 · 8 · 8 · 6 · 7 · 8 | "Linux", "service", "view" undefined; captions used terms the section below defined; P5 said "four characters" for five and hid its simplification; P11 seemed to contradict P0. → Linux taught in P1; captions define inline; P5 flags the simplification; P11 resolves sharing vs privacy. |
| 2026-11-14 | v4 | clean | 9 · 9 · 9 · 8 · 9 · 9 · 7 · 9 · 9 · 9 · 8 · 9 · 8 · 7.5 · 8 · 8 | "Linux user" read as the phone's user (clashes with P7); "buffer" undefined; "the system" as a vague actor. → Accounts vs people; buffer defined; system_server named everywhere. |
| 2026-11-14 | v5 (targeted re-review of P6, P13) | clean | P6: 9 · P13: 8 | All puzzles ≥ 8. → Avoid-list added to the lint ("the system", "views", "simply"…); shots:course for visual checks. |
| 2026-11-14 | v6 (first picture review) | clean | text: 9 · 8 · 9 · 8 · 9 · 8 · 8 · 8 · 8 · 9 · 8 · 8 · 8 · 7 · 8 · 8 — pictures: 7 · 6 · 6 · 4 · 7 · 7 · 5 · 6 · 3 · 3 · 5 · 5 · 4 · 4 · 7 · 6 | Text was nearly there; the pictures weren't: the town hall, post office and kernel looked different in every diagram, 08/09 relied on text, things were left over from earlier steps. → `course-shapes.js`: one picture world drawn by the build (town hall, post office in the ground, kernel ground, clerk, machines); `hide-N`; every diagram redrawn. |
| 2026-11-14 | v7 | clean | text: 9 · 7.5 · 8.5 · 7.5 · 9 · 8.5 · 7 · 8 · 8 · 8.5 · 9 · 9 · 8 · 7 · 8 · 8.5 — pictures: 8 · 7 · 7 · 6 · 8 · 7 · 6 · 6 · 7 · 5 · 7 · 6 · 6 · 6 · 7 · 6 | Messages flew past the post office; "CPU" never defined; P6 step 1 packed five ideas; "transaction" defined then never used. → Every message goes through Binder; P6 split into accounts → UID → key → sandbox; glosses for CPU, instructions, main(). |
| 2026-11-14 | v8 | clean | text: 9 · 9 · 9 · 8 · 8 · 8 · 8 · 8 · 8 · 8 · 8 · 9 · 7.5 · 6 · 8 · 8.5 — pictures: 8 · 7 · 7 · 7 · 8 · 8 · 6 · 6 · 7 · 6 · 7 · 6 · 7 · 5 · 8 · 6 | P13 taught 7 terms in 7 steps. → Split: P13 the call itself; new P16 "How big can a Binder call be?" (buffer, 1 MB, TransactionTooLargeException), placed at the end so no puzzle number changes. |
| 2026-11-14 | v9 | clean | text: 9 · 9 · 9 · 8 · 9 · 8 · 9 · 8 · 8 · 9 · 8 · 9 · 8 · 7 · 8 · 9 · 6 — pictures: 9 · 8 · 6 · 7 · 8 · 8 · 7 · 7 · 7 · 6 · 8 · 6 · 7 · 6 · 8 · 7 · 6 | P16's units (MB, KB, ID) unexplained; P13 had two calls in one strip; P11's houses stacked. → Units defined where used; one call per strip; P11 on one street; moving things drawn moving. |
| 2026-11-14 | v10 | clean | text: 9 · 9 · 9 · 9 · 9 · 8 · 9 · 7 · 8 · 9 · 8 · 9 · 9 · 8 · 8 · 7 · 7 — pictures: 8 · 7.5 · 6.5 · 7 · 7 · 8 · 7 · 7 · 7 · 7 · 7 · 6 · 7 · 7 · 8 · 7 · 7 | Real logic bugs: P7 checked the camera permission on the app that only opened the camera's screen; P15 tapped a screen still in onCreate(); P16's "save a file" seemed to break the sandbox. → P7 rebuilt on ACTION_CALL / CALL_PHONE (checked in the docs); P15 sleeps in a click handler; P16 says it's within your own app; "Binder" label inside the post office. |
| 2026-11-14 | v11 (published) | clean | text: 9 · 8 · 9 · 8 · 9 · 9 · 9 · 7 · 8 · 8 · 9 · 9 · 8 · 7 · 7 · 8 · 8 — pictures: 8.5 · 8 · 7.5 · 7.5 · 8 · 8.5 · 7 · 6.5 · 7 · 7 · 7.5 · 7 · 7 · 7.5 · 8 · 7.5 · 7 | P7, P13, P14 at 7: permission defined two ways, Looper only in the text, code vs objects mixed. → One permission definition (granted at install, or by tapping Allow); Looper named in the diagram's step 3; P13's extra code names moved to a "for the curious" line; "Binder" moved onto the post office's sign so letters never cover it. Not re-scored after these fixes. |
| 2026-11-15 | v12: module 4 begins (P17 configuration changes, P18 ViewModel and ViewModelStore) | clean | text: P17 9 · P18 7 (rest 7–9) — pictures: 07 6 · 11 6 · 15 7 · 17 7 · 18 7 | P18: `by viewModels()` and "extends" unexplained, download not on the page (Q1 unsupported), promised a puzzle that doesn't exist; pictures: the phone never visibly turned, 17 and 18 drew the new Activity differently, Game never visibly sent its letter. → Glosses and the download in the ViewModel's code; phone drawn turning; wide new Activity in both; Back ends 18 in grey, not red; Game's letter drawn in Game. Facts checked in AndroidX ComponentActivity (`if (!isChangingConfigurations) viewModelStore.clear()`) and AOSP ActivityThread (`retainNonConfigurationInstances()` → `attach()`). Not re-scored after these fixes. |
| 2026-11-15 | v13: P19 process death and saved state; full re-review of 20 puzzles | clean | text: 9 · 9 · 9 · 8 · 9 · 8 · 9 · 9 · 8 · 8 · 8 · 9 · 8 · 7 · 8 · 9 · 9 · 9 · 7 · 7 — pictures: 8.5 · 8 · 7.5 · 7.5 · 8.5 · 8.5 · 7.5 · 7 · 6 · 6 · 7.5 · 6.5 · 7.5 · 7.5 · 8 · 8 · 7 · 8 · 7.5 · 6.5 | All 60 answers supported. Text: later puzzles quietly contradicted earlier ones (P18 "a ViewModel lives as long as the screen" vs P3 "a screen is an Activity"; P19 never said how the draft gets into the Bundle; P13 cited P0 for "objects"). Pictures: 08 and 09 carried their idea in labels, 11's lines tangled, 19 never showed what was saved. → Each contradiction resolved where it's made; 08 redrawn (DEX blocked at the CPU, ART feeds it chip by chip); 11 shows "the same page" by colour; 19 puts "Hi Ana" on the Bundle and crosses out the ViewModel with the process; course page numbering fixed (each module restarted at 0). Not re-scored after these fixes. |
| 2026-11-16 | Outside-visitor peer review of the whole site (3 personas) | clean | — | Right answer was the longest option in 62 of 75 questions (guessable); the gate's primary button had invisible text; quiz questions ran over their box; code was cut off; diagrams unreadable on phones; courses ended in a greyed-out button; everything on the roadmap said "coming next"; no way to report an error; the method was only in a grey footer. → New lint rule (right answer must not be much longer than every wrong one): 0 flagged, 48 of 75 still longest (was 62). Gate/quiz/code CSS fixed; diagrams scroll inside their frame on phones; finish screen with what's next; "Tell me" link on every puzzle; one "next", the rest "later"; soft gating ("every puzzle opens"); new page "How these courses are made"; courses on the home page; nav "Courses". |

## Known limits

- Both reviewers are AI. The picture reviewer sees still frames (every step after its motion settles), not the
  motion itself, and each round is a fresh reviewer who finds new nits, so picture scores move slowly.
  Real learners are the real check: GoatCounter counts puzzles mastered, skips ahead, and every wrong answer
  (puzzle, question, option), so the misconceptions people actually hold show up in the dashboard.
- Not yet at the bar: pictures are mostly 7–8 (07 is 6.5), text has three puzzles at 7. Next round: redraw 07 with
  three equal houses and the refusal travelling back to Game; frames on a timeline in 15; Zygote's fork in 12's cold start.
| 2026-11-17 | gap hunt (strict learner) | clean | see SPRINTS.md sprint 12 | Fixed now: accuracy and quiz bugs (listed in the sprint log). Still open: the missing building-block puzzles and splits in sprint 12. |
| 2026-11-17 | v-next: 22 puzzles | clean | — | Two new building blocks from the gap hunt: 03 Threads share one house, 13 When memory runs out, who goes. Puzzle 16 unloaded (windows and input channels moved to 17, where they're used). Not re-scored by a fresh learner yet. |
| 2026-11-17 | 23 puzzles | clean | — | New 18 Slow work off the main thread, and back (the ViewModel puzzle's "on another thread" now has a building block). Not re-scored yet. |

## 11 December 2026 · Trace the owner of a listening socket

The fresh learner predicted both conflicts and successful replacement. The first review scored 7/10 and caught an ambiguous restart and missing visible TCP-row evidence. The revised explanation keeps the process running, defines the listener, and connects state 0A to the diagnostic with an inode shown at each stage. The generated exercise and its answer use the same two close orders as the Python drill. The re-review scored 8/10 with no blockers.

## 12 December 2026 · Find out why a short job finishes late

The first reader scored the scheduler exercise 4/10. The exercise did not say when the elapsed clock started around the sleep, and the equal-turn assumption appeared after the prediction. The revision specifies the boundaries, explains the allowed CPU set and states the assumptions before the exercise. A fresh reader predicted all three outcomes from the new lesson and scored it 9/10. The final edits explain what an inconclusive run prints and distinguish ready-but-waiting time from running time. Clarity lint passed. The drill uses the existing chapter template and adds no diagram.

## 19 December 2026 · Trace an inherited TCP listener

The fresh reader scored the exercise 8/10 after seeing the lesson with its answer. The final wording names the descriptor explicitly, asks for the ownership and bind result in each run, and says which original processes still hold the socket. Five runs in each mode verified the prediction, and both of the earlier close-order exercises passed.

## 21 December 2026 · A worker exits but the port stays busy

Practice chapter 7 now ends with a separate activation check. It builds on
the existing shared-descriptor drill. The learner compares the two socket
numbers and proves who handles a second call before stopping the test
launcher. A descriptor number alone would be ambiguous. The [run record](../../labs/linux-open-file/README.md#who-accepts-calls-when-the-worker-is-gone)
contains the two observed handoffs and limits. Desktop and both mobile
Chromium profiles exercised a hint and both answer paths and progress across
reload for the last two activities. Clarity lint passed. No independent
learner score or deployed system service result is claimed.

## 25 December 2026 · FieldLog from startup to a returned sample

Base `7178eb3`. Reworked the first three AOSP exercises around one fictional scanner. The fourth [report exercise](../../course/android/chapter-inside-aosp-follow-a-platform-service.html#lesson-4) appends a distinct ID. Existing titles and practice IDs remain unchanged.

A fresh reader scored the first pass 9/10, 9/10, 6/10 and 8/10. The third exercise gave the old manifest but omitted the name the process actually registered. Stating that the program registers only backup before and after the edit lets the reader predict a declaration match and a missing runtime instance. Re-review scored it 9/10. Clarified the final transfer prompt, the shortened names and the difference between an absent reply and a failed operation.

The [lab notes](../../labs/aosp-service/README.md) use the declaration-reading approach in Yaghmour's Embedded Android, chapter 6 and appendix D. Modern Android behavior is grounded in the linked init, service manager, VINTF and AIDL sources. The init reference warns that a start request “is not synchronous”. FieldLog's commands, names and results are invented. The separate AOSP vibrator declaration is real source evidence. No boot, hardware or Binder result is inferred from reading it.

Python 3.12.16 passed all four tests in `python3 labs/aosp-service/test_trace.py -v`. The two bad rules exited 1 with two and one false claims respectively. The operation check exited 0. Two fake providers exposed the difference between using a complete lookup name and selecting the first available entry. Repeat with an authorized platform test on one named emulator or device. Save the two names, one failed lookup, its recovery and a supported operation for the same client.

The browser test passed in desktop, phone-sized iOS and Android profiles in Chromium. It ran the three filters, changed C's reply to NULL, verified an empty result, restored the fixture and preserved the third exercise's earlier save before and after reload. The complete export index retains all previous IDs and targets, adding only the fourth exercise. The previous full-portal run found timeouts on two long catalog traversals. Both desktop checks passed with more time. Live Android evidence is still separate.
