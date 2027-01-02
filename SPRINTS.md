# Sprints: pachulski.dev courses

How we work: short sprints, each with one goal. Every sprint runs the same loop:

**plan → build → check (lint, tests) → review (fresh learner + picture reviewer) → fix → ship → log**

## Definition of done (every sprint)

- `npm run lint:course` clean; `npm test` green.
- Fresh-learner review: every new or changed puzzle ≥ 8/10, no unsupported answers, no contradictions across puzzles.
- Picture review: every new or changed diagram ≥ 8/10.
- Facts checked against a primary source, quoted under "Sources".
- Scores and findings logged in the course's `REVIEW.md`; this file updated (done / next).
- Deployed, and the live URL checked.

## 2 January 2027 · A correct feed with an expensive lookup

Added [backend lesson 8](course/backend-ops/chapter-reading-production-evidence.html#lesson-8) and its [PostgreSQL contention lab](labs/sql/bookmark-feed-contention.html). Two competing database writers update one real row; a third connection proves which writer blocks the other. The three recorded runs each verify 360 exact ordered pages, 240 committed updates and 200,000 final rows. The time-first-only layout exits 2 because its rare-owner page exceeds 64 shared page visits (2,025); the repaired layout and a changed checkpoint run both use 4. Each run lasts about one minute; the first/repeated plans retain shared reads and the raw record keeps WAL, index bytes and client timings. Added three existing-lesson transfer checks (tie boundary, loop counts and a process-local failure versus shared dependency failure). No new diagram. See [review](_course/backend-ops/REVIEW.md) and [skills map](_course/PROFESSIONAL-SKILLS.md). Next: a longer independent-arrival workload, varied cache sizes and distributions, mixed update/delete traffic, and repeated comparisons; do not mark the field gate complete.

Independent reviews: new lab 9/10 learner and technical, existing transfers 9, 8.5, 8/10. 48/48 adjacent Chromium tests before final wording refinements; 9/9 focused checks afterwards. Static checks pass for 394 pages and 211 practices. Full suite not run.

## 1 January 2027 · Repair QUIC evidence and finish the roadmap inventory

Restored five malformed coordination documents from the verified parent of the transport commit and regenerated the XML sitemap. The [transport lab](labs/transport/quic-flow-control.html) now has five real deterministic fixture cases instead of a mislabeled unchanged order; it is discoverable in the course directory. Added five missing assessment roadmaps and revised transport: [coverage](_course/COVERAGE.md) is now 16 of 16 roadmaps. Independent reader predicted every byte outcome; clarified the transfer premise, BLE platform qualifier and Perfetto evidence scope. New checks in `scripts/check-site.py` require valid Markdown coordination docs, roadmap existence and internal roadmap links. Evidence is not a real QUIC implementation or a device/production qualification. The six professional field gates still need actual runs.

Browser regression: 33/33 selected Chromium cases passed across desktop, iPhone-sized and Pixel-sized profiles, including direct access at 320 px without JavaScript, catalogue navigation, and existing practice progress reload/restore. Static course, design, learning and internal-link checks passed (393 pages, 210 practice topics). The full browser suite was not run for this repair.

## 31 December 2026 · Keep an export snapshot until it is no longer needed

Added two missing assessment roadmaps ([Android](_course/android/ROADMAP.md), [backend operations](_course/backend-ops/ROADMAP.md)). The [row-version lab](labs/sql/bookmark-vacuum.html) reproduces and repairs a maintenance blockage with PostgreSQL 17.12. The changed case switches isolation and tests both 200 and 2,000 IDs, twice per level; all eight correct assertions passed. The first draft assumed the wrong meaning of the maintenance pass's removed counter; revised it against the actual recorded outcome. No new diagram. Course clarity lint, generated course/design/learning checks and internal links (388 pages, 198 practice topics) passed. Browser evidence: 39/39 selected Chromium checks passed across desktop, iOS-sized and Android-sized profiles (vacuum, previous snapshot, catalogue and progress); the full portal suite was not run.. Fresh-reader review: 9/10 on the second blind read; all predictions correct. Clarified eligibility versus actual removal in the next maintenance pass and excluded other cleanup blockers from the controlled experiment..

Next: six roadmaps still missing. Extend the SQL workload to longer mixed traffic and retain exact row checks. Do not equate this local evidence with passing the remaining six field gates.

## 31 December 2026 · Audit course completeness

The [inventory](_course/COVERAGE.md#31-december-2026--catalog-completeness-audit) distinguishes authored coverage from operational evidence. All 215 main puzzles and 16 project entry paths passed the selected browser checks, but only eight courses have dedicated roadmaps and 66 of 197 practice lessons have both structured hints and transfer answers. The next documentation tasks are the Android and backend operations roadmaps, followed by practical gates and course-by-course clarity and depth review.

## 31 December 2026 · Follow a Kafka write through leader failover

The [replica exercise](course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-15) compares three, two and one in-sync replica, then a repaired two-replica run. The [standalone lab](labs/kafka-replay/replica-failover.html) verifies the broker reply and exact log, including a leader-only acknowledgement. See the [review](_course/system-design/REVIEW.md) for the read/write distinction and remaining independent-host and controller-quorum checks.

## 31 December 2026 · A coding agent and the first paid second

Prepared two articles and four LLM practice chapters. Start with a proposed Kotlin change, predict its result at 901 seconds and review it against a requirement. The worked case links to the existing testing lessons, runnable ZIP, [course design](_course/llm/ROADMAP.md) and [review log](_course/llm/REVIEW.md). The field guide ends with review questions, prompts and a spoken rehearsal. The next learner check is whether a reviewer can justify leaving the $50 shipping calculation unchanged and show why $50.01 needs a different comparison.

## 30 December 2026 · Resend a pending Kafka event after restart

The [new exercise](course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-14) follows a message across a stopped broker, a reopened outbox and a new producer session. Compare raw offsets with event IDs and both bill totals. The [system design review](_course/system-design/REVIEW.md) records the learner predictions and links to the executable evidence. Next qualify replicated leader failover and storage loss under a controlled workload.

## 29 December 2026 · Predict before the Binder call

Audited 215 generated puzzles in 16 courses. The pilot takes diagrams with an embedded prediction from 29 to 30. There are 163 more with “Predict” in a caption and no embedded choice. All 1,082 wrong quiz options have an existing feedback target. Of 179 practice tasks, 48 now have hints and 48 have a changed case. See [Android review](_course/android/REVIEW.md). Next, observe whether a learner can explain a different request after two days and distinguish a current photo record from a saved version. Decide whether to extend the pattern after that check.

## 27 December 2026 · Two taps, only one mug

Added a voluntary test after the Mileage review. Players try three ways to assign an ID and see each request change the cart by +1 or +0. The first review found the second scenario implicit and the touch highlight hard to read. After both changes a fresh pass rated clarity 10/10 and mobile presentation 9/10. These are reviewer scores. Checked all six outcomes against SQLite 3.54.1 and adjusted the narrowest table headings. A keyboard pass caught the focused option scrolling off short screens. A regression test covers landscape at 740 × 320 and text enlarged to 125% on a narrow phone. Next, compare round entries with first test attempts, and check whether players who try the bonus can explain why a new tap needs its own ID.

## 27 December 2026 · A visible next step after the mileage prediction

A reviewer flagged that the explanation looked like the end of the game. Marked the retry comparison as optional and named the second round in the primary button. A second review found the action and all three subsequent choices visible at 360 px. The new browser test failed on the previous label and passed after the change. Verified both paths through the comparison in Chromium and ran 222 browser checks. Next, ask fresh players where they stopped without telling them how many rounds to expect.

## 27 December 2026 · From the wrong count to a failing test

Show the original and checked replies alongside the log for all six trips. The Mileage game now compares the same storage check before and after the database rule changes. Reran the Python MCP and cache examples and the Playwright/SQLite experiment. All three recordings matched. A reader review rated clarity and layout 9/10 for the six replies, and 8.5/10 and 9/10 for Mileage. The review caught an ambiguous PASS label. The question now names the exact one-row expectation. These are review scores. A next learner check is whether someone can explain why rejecting Tuesday’s answer still leaves Monday’s count unknown.

## 27 December 2026 · What can the phone prove?

Replaced the Mileage multiple-choice edit with a prediction from two recorded requests, followed by a comparison of the saved rows. Orders now lets players change the first question while keeping the final question fixed. Reviewers found that changing the retry label left the new rows invisible, so the replay now shows the actual labels and distances. Next, check whether a reader can explain why two legitimate drives of the same length need separate IDs.

## 26 December 2026 · Parking decisions in Kotlin

Built the planned [data structures course](course/structures/) with nine two-case diagrams, seven Kotlin problems and a restart assignment. The next investigations are in the [roadmap](_course/structures/ROADMAP.md).

## 26 December 2026 · Direct arrivals and mobile navigation

- Reviewed the CV, course entry paths, Measured, service and tutoring routes. Moved experiment links above methods, named the testing path and fixed local menu dismissal and nine narrow layouts.
- Added browser checks for menu dismissal, navigation coverage and narrow lessons. See HANDOFF.md for validation scope. Next compare actual inquiries and lesson starts after the changes.

## 26 December 2026 · A short body, an expired file and a late reply

- [x] Record a real short HTTP response and a successful retry before expiry. Test 410 at the expiry boundary and compare the exact replacement against two deliberately broken downloads.
- [x] Append the new drills and their SQL variants without moving any of the earlier practice IDs.
- [ ] Repeat with Room on a device and restart between staging the new copy and making it visible.

## 26 December 2026 · Keep slow loading separate from slow SQL

- [x] Reproduce the false timeout in the new download lesson, then [test startup, cancellation and retry](tests/sql-startup.test.js) in the shared runner used by 34 exercises on 18 pages. The [handoff](_course/HANDOFF.md) records the before and after results.
- [ ] Verify the status announcements with a screen reader on a physical phone.

## 26 December 2026 · One incomplete download, three diagnoses

- [x] Add seven linked [practice lessons](_course/backend-ops/REVIEW.md) with two interactive diagrams and 20 SQL runs. Preserve existing course and practice keys.
- [x] Reproduce the missing rows in SQLite, across an HTTP server restart and after a client exits while saving a page. Show that the tests reject all three deliberately broken versions.
- [ ] Repeat on an Android device with Room and process restoration. Verify behavior during an interrupted response and when an export expires between two requests.

## 21 December 2026 · A live Kafka peer and a shared bill

- [x] Run a real two-member group on Kafka 4.1.1. B handles E8 while A is alive, then B takes over after A stops.
- [x] Check both partitions' offsets and the exact SQL receipts and total under three schedules. Reject the removed receipt guard.
- [x] Add an optional local lab and append the sixth Kafka practice lesson with its own progress ID.
- [ ] Repeat under overlapping writes and stale ownership, then with networked SQL and broker failure. Reproduce expired deletion markers in a separate exercise.

## 21 December 2026 · Retried cancellations and socket activation

- [x] Repair a cancellation by sale ID in puzzle 14. Force a disconnect before or after commit, repeat with another buyer and verify all ticket IDs after restart.
- [x] Add an eighth Linux resource exercise. Compare two activation modes and prove the replacement serves a request. Preserve the earlier practice IDs.
- [x] Rebuild the course and vaults. Check both drills, links, presentation, progress and the local snippet-script restriction.
- [ ] Obtain independent learner evidence, test concurrent resale with payment reconciliation and repeat the socket check under a deployed unit's stop policy.

## Code presentation (21 December 2026)

- [x] Reuse Highlight.js at build time for course and learning fences; readable plain text fallback.
- [x] Shared snippet styling, language label, accessible copy action and local horizontal scroll.
- [x] Preserve source text and interactive SQL / read-path controls; regenerate pages and check links.

## The principle every sprint serves

Deep content, built from small blocks, like mathematics: no idea before the ideas it stands on.
Every puzzle shows its **building blocks** (computed from the glossary, so they can't go stale) and the
shortest path to it from zero. Beginners walk the chain; people who know the basics jump in and check
only the blocks they're missing.

## Planned: hands-free course navigation and tutoring on a phone

Start with the portal open in the foreground. The learner taps **Start voice session** once and grants microphone access. From there they can browse, choose a lesson, ask a follow-up, interrupt the answer, go back or end the session by voice. Everything is in English, spoken and written: navigation commands, explanations, course text and exercises (owner's decision, 21 November 2026).

**First journey on a phone**

1. “Show all courses.” Open the actual catalog, show every published course and say how many there are. Read a few titles at a time. “Read on” reads the next group. “Open the second one” selects the second item in the group just spoken.
2. “Open system design.” If mobile and distributed system design both match, name both and wait for a choice. After navigation succeeds, speak the title of the course now on screen.
3. “Find the lesson on Kafka offsets.” Open the matching published section. “Explain that with the shipment example” answers from that section and displays its source link. If the material cannot support the answer, say so and offer the nearest published lesson.
4. “Stop. Say that again, slower. Back to the courses.” Interrupt playback immediately, replay the current passage more slowly on request, then return to the catalog. “End the session” closes the session and releases the microphone.

**Implementation sequence**

- First connect a text-driven command prototype to the existing catalog, lesson identifiers and progress data. Define a small set of validated actions for listing, opening, reading, going back and resuming. The portal executes each action against its own index and reports the resulting screen and heading. The assistant speaks that result. Opening or reading a lesson leaves completion under the learner's control.
- Then add live, two-way speech in a persistent player. Course navigation must keep the conversation alive across the site's static pages, for example by rendering the selected section within the player and synchronizing browser history. Keep a visible listening/speaking/paused indicator, captions and a touch stop control. Remember the last section locally so an interrupted session can resume.
- For the first private pilot, evaluate a realtime provider with WebRTC and short-lived browser credentials. Keep the long-lived provider key in a small server-side session service. Restrict session creation to the pilot user, enforce a session duration and usage budget, and disclose that live audio goes to the selected provider before enabling the mic. Send the selected lesson excerpt and action result as needed. Keep raw audio and transcripts out of portal logs. Select the provider after measuring recognition of spoken English commands and technical names, interruption latency and cost per completed journey.
- Verify on a physical Android phone, first through its speaker, then with a Bluetooth headset. From one initial tap, complete the journey above with no further touch. Check ambiguous titles, an unsupported question, a dropped connection, denied microphone permission and stopping mid-answer. Compare spoken confirmations with actual browser state. Record screen-lock and background behavior separately before promising either mode.

Technical references: [browser microphone access](https://developer.mozilla.org/en-US/docs/Web/API/MediaDevices/getUserMedia) and [one candidate provider's WebRTC session flow](https://platform.openai.com/docs/guides/realtime-webrtc).

## Sprint 1: Building blocks (done 2026-11-16)

- [x] Compute each puzzle's direct building blocks from the glossary (`blocks()` in `lint-course.js`).
- [x] "Builds on" panel on every puzzle: each block's takeaway, ✓ when passed, the path from zero.
- [x] Overview: "Builds on 4, 6" under every puzzle.
- [ ] Review round on the 47 rewritten quiz questions and the BLE fixes (running).

## Sprint 2: Test out of a module (done 2026-11-16)

- [x] `check-N.html` per module: one question per puzzle; a right answer marks that puzzle passed, a wrong
  one names the puzzle to start with. Linked from each module on the overview ("Know this already?").
- [x] Test: the check marks passes and the overview shows the first missed puzzle as next.

## Sprint 3: Kotlin Multiplatform, module 1 (done 2026-11-16)

- [x] Course "Kotlin Multiplatform, from the compiler up": targets, source sets, expect/actual, the framework and its
  Objective-C header, what's lost in translation. Facts from kotlinlang.org, quoted.
- [x] Review round (text 6–8, pictures 6–7) and fixes. Re-score next sprint.

## Sprint 4: Encryption, module 1 (done 2026-11-16)

- [x] Course "Encryption, from the ground up": read/change/pretend, AES, key exchange, hashes, signatures and
  certificates, TLS. Facts from RFC 8446, NIST FIPS 197 and FIPS 180-4, quoted.
- [x] Review round (text 5–8, pictures 4–8): correctness fixes to TLS order, AEAD, signatures, AES modes. Re-review running.

## Sprint 5: iOS for Android developers, module 1 (done 2026-11-16)

- [x] Course "iOS for Android developers": suspended apps, the run loop, GCD, async/await and the main actor, ARC.
  Each puzzle starts from the Android block. Facts from Apple's documentation and the Swift book, quoted.
- [x] Cross-course building blocks: a puzzle that builds on another course says so, with a link.
- [x] Review round (text 6–8, pictures 5–7): actor reentrancy, await, background sessions fixed with sources.

## Sprint 6: KMP module 2, memory, threads, shipping, Compose Multiplatform (done 2026-11-16)

- [x] Five puzzles: a tracing GC meets ARC, Dispatchers.Main on iOS and cancellation from Swift, one umbrella
  framework, what Compose Multiplatform shares, how it draws on iOS (one canvas, the accessibility tree, UIKitView).
  Every claim quoted from kotlinlang.org, the kotlinx.coroutines API, the Skiko README or SKIE's docs.
- [x] Review round (correctness 6–9, clarity 7–9): ten fixes, all applied. Skills updated with the lessons.
- [ ] Module 3 (touch, scrolling, text input on iOS, SwiftUI interop, resources) stays in the course's upcoming list.

## Sprint 7: Take it with you (done 2026-11-16)

- [x] Obsidian vault per course (`course/<id>/<id>-obsidian.zip`, built with the pages): a course map, one note per
  puzzle linked to its building blocks (the graph view is the course map), the diagram as a GIF, every question
  as a `Question::Answer` flashcard for the Spaced Repetition plugin, and a glossary of flashcards.
- [x] "Continue with Claude": a button on each overview that builds a tutor prompt in the browser from the course
  (every puzzle's takeaway, the words taught, what's coming), your progress and your weak spots (questions you
  first got wrong, now remembered locally). Copied to the clipboard; nothing is sent anywhere.
- [x] Tests: the zip is real and has a note per puzzle; the prompt carries progress and weak spots.

## Sprint 8: Performance, under the hood, module 1 (done 2026-11-16)

- [x] New course, six puzzles: samples vs method tracing vs trace sections; call chart vs flame chart, self vs total;
  thread states (why slow isn't busy); FrameTimeline's expected vs actual; ART's TLAB, Concurrent Copying and young GCs;
  heap dumps, shallow vs retained size, GC roots and Activity leaks. Sources: simpleperf, Android Studio, AOSP ART
  and Perfetto docs, quoted.
- [x] Review round (correctness 6–9, clarity 8–9): twelve fixes applied. Home page now lists all six courses.
- [ ] Module 2 (Macrobenchmark, baseline profiles, startup end to end, Perfetto SQL) and module 3 (memory pressure).

## Sprint 9: Mobile system design, module 1 (done 2026-11-17)

- [x] New course, six puzzles: round trips vs bandwidth, handshakes and connection reuse (HTTP/2, one OkHttpClient),
  the radio's states and tail time (batching), HTTP caching (Cache-Control, ETag, 304), offline-first with the
  database as the source of truth, idempotency keys with backoff and jitter. Sources: High Performance Browser
  Networking, Android docs, MDN, RFC 8446/9110, OkHttp, Stripe, AWS.
- [x] Review round (correctness 6–9, clarity 8–9): eleven fixes applied.
- [ ] Module 2: push vs polling (FCM, WebSocket/SSE), pagination with cursors, sync conflicts, safe rollouts.

## Sprint 10: LLMs for mobile engineers, module 1 (done 2026-11-17)

- [x] New course, six puzzles: tokens and next-token prediction, streaming and time to first token, the stateless API
  and the context window, sampling and temperature, the API key on a proxy backend, on-device Gemini Nano via AICore.
  Sources: Anthropic docs, Android and ML Kit GenAI docs, Google Cloud key guidance.
- [x] Review round (correctness 6–9, clarity 8–9): fixes applied, Gemini Nano limits verified.
- [ ] Next puzzle: what a call costs and how it fails. Module 2: tools and agents.

## Sprint 11: No hidden gaps (done 2026-11-17)

- [x] Strict learner "gap hunt" on KMP: five new building-block puzzles, iOS-course references replaced, 3 modules.
- [x] Lint: `_course/jargon.json`, cross-course check (a baseline word another course teaches must be linked with
  glossary `from`, shown on the puzzle as "New to these?"), homonyms. Every course fixed to pass.
- [x] System design: new puzzle 0, What actually travels (packets, IP, TCP, TLS, HTTP), before TCP is used.
- [ ] KMP splits: lost in translation (3 ideas), whose thread (dispatch vs cancellation), one framework, one canvas.
- [x] Gap hunt and fixes: system design (DNS, HTTP, TLS, timeouts: 11 puzzles), LLM (what a model is, your first
  call: 8), security (XOR toy cipher, man in the middle, MAC: 9), perf (threads take turns, what a trace is, who puts
  pixels on screen, what garbage is: 10 in 2 modules).
- [x] "Your learning" page: progress per course, weak spots, what to learn next, export/import, no login.
- [ ] Same gap hunt for Android, BLE, iOS.
- [ ] Splits of overloaded puzzles: sysdesign 5, 8, 10; LLM 03, 07; security 08.

## Sprint 12: Ready to self-study (from the strict-learner gap hunts of Android, iOS, BLE)

Verdicts: Android can be started today (puzzles 0–12 read alone, 8–9/10); 13–14 and 18–19 stall (4–5/10).
iOS is a good runtime-model bridge but can't start iOS work (no Swift, no app structure, no screen).
BLE is a sound primer but can't build a feature (no scan, connect, callback, permissions or parsing).

Done in this sprint:
- [x] Progress saved by puzzle slug, not number (inserting puzzles scrambled it); old saves migrate via
  `_course/progress-legacy.json`; test.
- [x] BLE: Heart Rate Measurement isn't readable (Notify only, HRS 1.0): the read example is now Battery Level
  (2A19); P00 sleep-length contradiction, title, truncated diagram label.
- [x] Android: "a dialog pauses the Activity" corrected; Android 12 Back on the root Activity (moves to background,
  not destroyed) noted in 18 and 19 with the source; 15 Q1 explanation; 14 "from step 3".
- [x] iOS: "every thread has a run loop" → "can have"; 03 Q1 explanation narrowed; two hint pointers.

To do, in order:
- [x] Android: new puzzles 03 "Threads share one house" (shared memory, race condition, lock vs one owner,
  thread-safe) and 13 "When memory runs out, who goes" (importance, foreground vs cached, low-memory killer);
  16 (main thread's queue) unloaded: windows and input channels now taught in 17, broken ActivityThread sentence
  rewritten; 22 puzzles. Android's old order added to progress-legacy.json so saved progress maps correctly.
- [x] Android: 18 "Slow work off the main thread, and back" (worker thread, post back, runOnUiThread; coroutines
  named as the same trip); the ViewModel puzzle's code now points to it. 23 puzzles.
- [ ] Android, still: "Objects live at addresses; only bytes travel" (before 15); split 15, 20, 21; teach Intent extras before 18. (Was: Android: new puzzles "Threads share one house" (02→03), "When memory runs out, who gets ended" (before 12),)
  "Objects live at addresses; only bytes travel" (before 13), "Windows and the touch line" (split from 14),
  "Slow work off the main thread, and back" (before 18). Split 13, 18, 19; teach Intent extras before 16.
- [ ] iOS: "Swift for Kotlin developers" (before 00), "Your app's front door: @main, scenes" (before 00),
  "A screen: UIViewController and SwiftUI View" (before 02), "Two meanings of async; Task { }" (split 03),
  "Value types are copied" (before 04). Clean the glossary baseline (no Swift whitelisting).
- [ ] BLE: "What's in a shout" (advertisement contents, ScanFilter), "Ask first" (permissions),
  "Can I read it?" (properties: split P03), "Bytes to a number" (parsing 2A37 flags, uint8/16, bits),
  "The Android call chain" (connectGatt → callbacks → close; one operation at a time). P04 API-33 note.
- [ ] Quizzes everywhere: replace the "What's the difference between X and Y" template where it only tests recall;
  no two-option questions; applied/numeric questions.

## Sprint 13 (planned): Depth, and KMP first

Owner's priorities (2026-11-18): KMP really deep, then a Compose Multiplatform course, then iOS (KMP needs it);
BLE paused; then UX and UI designer reviews; content first, UI after.

### The depth ladder (design)
Every course stays a straight path of puzzles, but any building block can open a floor below it.
- A puzzle can list **"Go deeper"** blocks in its frontmatter (`deeper: [cs/what-a-compiler-does, …]`), rendered as
  an optional box after the takeaway: never required to pass, never gating, tracked like any other puzzle.
- The floors live in foundation courses, written the same way: **"Computers from the ground up"** (bits and
  bytes, how a CPU runs instructions, memory and addresses, the stack and the heap, caches) and **"How code
  becomes a program"** (source → tokens → tree → bytecode or machine code, JIT vs AOT, linking, what LLVM is).
  The kernel, processes and threads already live in the Android course's module 1.
- The building-block graph gets a direction: "builds on" points down, "go deeper" points further down.
  "Your learning" shows depth reached per topic, not only puzzles passed.
- Rule: the main path must stay complete without the floors (no puzzle may need a floor to be understood); the
  floors answer "but how does *that* work?" for whoever asks.

### KMP deep: modules to add after module 3 (no renumbering of existing puzzles)
4. The build: the `kotlin { }` block and targets; the default hierarchy template and intermediate source sets
   (appleMain, iosMain); what commonMain can see; klibs and how a library publishes per-target variants.
5. Kotlin/Native under the hood: from IR to LLVM to a binary; framework vs XCFramework, static vs dynamic;
   debug symbols, crash reports and symbolication; build time and binary size.
6. Across the boundary: Objective-C export limits (generics, sealed classes, default arguments), `@Throws` and
   exceptions, suspend functions and Flow from Swift (cancellation, threads), SKIE and Swift export.
7. Shipping it to iOS: SPM / CocoaPods / direct integration, embedAndSign, versioning a shared module.
8. The common stack: Ktor engines, kotlinx.serialization, SQLDelight, settings/DataStore, Koin; ViewModel
   in commonMain (lifecycle-viewmodel KMP); testing in commonTest and on iOS.
Deeper floors to link: what a compiler does, what LLVM is, linking, ARC vs tracing GC (exists in KMP module 2).

### Compose Multiplatform (new course `cmp`, assumes KMP)
1. Compose underneath: compiler plugin, composition and recomposition, runtime vs UI vs Material.
2. CMP on iOS: Skia via Skiko, ComposeUIViewController, one Metal canvas, frame scheduling.
3. Living with UIKit: interop both ways, text input and the keyboard, accessibility, look and feel.
4. Shared app plumbing: resources, navigation, lifecycle/ViewModel; performance on iOS; testing; CMP vs SwiftUI.

### iOS (feeds KMP)
Swift for Kotlin developers; your app's front door (@main, scenes); a screen (UIViewController, SwiftUI View);
split the main-actor puzzle (async/await + Task; actors); values are copied; fixes listed in sprint 12.

### Then: UX and UI designer reviews of the course section (overview, tracking, path across courses, visual design)

## Backlog, in order

1. **Sprint 9: LLMs for mobile engineers.** What happens when your app calls a model: tokens, the context window,
   prefill vs decode (time to first token vs tokens per second), the KV cache, streaming and cancellation in the
   UI, cost, on-device models. Notes: the AI and AI-engineering tracks.
2. **Encryption module 2.** Keys on the phone: Android Keystore, encrypted storage, pinning.
3. **BLE module 2, fast and reliable.** MTU and the 20-byte payload, Data Length Extension, 2M PHY, throughput math;
   Android's one-GATT-operation-at-a-time rule and status 133.
4. **Android module 4, continued.** Context and why it leaks; tasks and the back stack.
5. **The map.** One page per course drawing the blocks as a graph, coloured by what you've passed.
6. **Quiz quality.** Done in part: two new lint rules (no "X; Y" shape only on the right answer, no "Because" only on the wrong ones; 64 questions fixed). Still: the right answer is the longest option too often.
7. **Later:** system design, data structures, as the sessions behind them land in the notes repo.

## Why these, for whom

Anthropic's own posts explain AI very well, once, for reading. What this site adds: a path with no gaps (building
blocks, mastery checks, test-out), the mobile engineer's angle across platforms (Android ↔ iOS ↔ KMP, block by
block), every fact proved from source code or a spec, and material you can take with you (Obsidian, flashcards, a
Claude tutor that knows what you've passed). And it improves from real learners: anonymous wrong-answer counts
show which puzzle is broken.

## Next stage: an AI engineering lab and verified learning log

The public learning log will publish small experiments about new AI tools, chat integrations and repeatable agent workflows. Each article starts from an engineering question, gives the reader the same inputs and a rerun command, reports what actually happened, and names what still needs testing.

1. **Text and evaluation.** The first lab compares TF-IDF and a pinned MiniLM model on the same synthetic help articles. The experiment records exact rankings and feeds two LLM course puzzles on retrieval and evidence. Extend it with exact identifiers, unseen cases, and unanswerable questions before generalizing.
2. **Chat and tool use.** Connect a chat to a read-only search tool in a disposable support workspace. Compare a chat using search manually, a chat using a typed tool call, and a repeatable skill that makes the full workflow explicit. Give the setups the same corpus and permissions. Record tool calls, evidence, answer support, errors, latency and visible costs. Use fixed expectations for tool call inputs and outputs. Test missing evidence, tool errors, and instructions embedded in retrieved text as inputs to ignore. Gate any write behind explicit user approval.
3. **Android and KMP.** Build a small shared Kotlin chat feature. Use fake tool and model adapters for deterministic shared tests, then compare streaming and cancellation in the real client. On Linux install an Android SDK and verify the build and JVM tests. Run Android device checks where a device or supported emulator is available. Use a macOS runner with Xcode for Apple-target builds, Simulator checks and iOS-specific behavior. Mark each result with the platform actually tested.
4. **Publishing threshold.** Keep test data synthetic or public. Pin tool and model versions, save raw outcomes and publish a source or replay wherever permissions permit. For a new tool version, rerun the same cases before updating the claim.

Implementation discussions can refer to the public articles. Credentials, real user data and paid services belong behind explicit access and scope decisions.

## JVM and backend practice — concurrent edits

Added a deterministic Java 21 shared-counter exercise and a Python/SQLite HTTP exercise for two editors. Each course now has a linked lesson, a four-step diagram and three prediction checks. The graduation extension asks learners to defend the same invariant across two service instances.

## Backend system design in English

Published a 15-lesson path through a parking reservation service, with three transfer cases, a Java/JDBC concurrency and restart lab, a queue model, module checkpoints and an offline vault. The design exam requires a capacity estimate, a failure timeline, reproducible evidence and a revised decision after an assumption changes.

### System design · PostgreSQL concurrency lab

Linked the conditional-write puzzle to four executable two-writer experiments. The runner observes an actual lock wait before releasing the first writer, checks both committed tables, reproduces write skew and retries the decision after SQLSTATE 40001. The adjacent-seat exercise transfers the reasoning to a two-row reservation. Verified the four schedules on PostgreSQL 17.6.

### Site review · From course discovery to a running experiment

Reviewed the home page, course catalog, lessons, learning log and practice tools on narrow and desktop layouts. Main problems were repository links at the point of practice, a missing catalog route for general system design, overflowing long quiz answers and inconsistent navigation between sections. Primary lab actions now open English activities on the site. Native project files remain available for deeper practice. Checked real browser database transactions and four PostgreSQL schedules separately. Tested lab variants, navigation, keyboard controls and narrow-screen layout.

### Independent practice in every published engineering course

The 13 course outlines and their final lessons lead into a course-specific investigation with stated prerequisites, a concrete fixture, evidence to collect, a worked review and a changed assumption. The same projects ship with the offline vaults. All 38 lessons in the Backend, JVM and general System Design path received a separate content review. Planned modules remain identifiable on their course outlines.

### Published topic chapters across all 13 courses

Replaced the previously announced Android, BLE, iOS, LLM, performance, security and mobile system design topics with English teaching material. Added advanced topics to the other six courses. Each lesson contains a worked case, a transfer question, a reasoned solution and a source. Chapters are reachable from course outlines, catalog search, the final puzzle and the offline vault.

### Curriculum and repeat-visit verification

Reviewed all 136 published puzzles, 116 practice topics and 13 projects. Corrected overbroad technical claims, updated stale sources and reproduced the incident lesson's false-green readiness condition against the native service. Added persistent, reversible self-checks for practice and project work, a crash/redelivery exercise, a two-server PostgreSQL promotion fixture and a repeatable release check. Track the remaining assessment gaps in `_course/COVERAGE.md`.

### Deferred learning-method research

After the portal meets its agreed maintenance and multi-session learning goals, review the evidence for delayed recall, corrective feedback and transfer in technical education. Compare an in-portal prompt, one HTML email question and a separate app. Evaluate retention after a delay and the ability to solve a changed case alongside maintenance effort. Email delivery and application development require a later product decision.

### Platform internals, operations and distributed data · 21 November 2026

Added six English practice chapters with worked investigations and independent checks. Android follows an AOSP service through startup, HAL discovery and framework/vendor compatibility, then uses Linux memory, CPU and pressure data. Backend operations adds Docker runtime diagnosis and SQL reporting with adversarial data. System design adds Kafka record ownership, replay and compaction, plus scatter/gather ranking and partial-result contracts inspired by Brendan Burns. The mobile design puzzle now links to a two-client IndexedDB experiment with reversible arrival order, a lost reply and retained drafts.

Remaining assessment work includes running the Android investigations on a target emulator, exercising Kafka group reassignment on a real broker, and implementing explicit conflict resolution across networked clients. See _course/COVERAGE.md for the broader audit.

### Verifiable skills map · AOSP, Linux, Docker, Kafka, SQL and system design

The cross-course map in `_course/PROFESSIONAL-SKILLS.md` names the taught path, runnable failure, professional acceptance evidence and remaining environment-dependent gap for each requested area. The first closed Linux gap follows a removed log through its still-open descriptor and proves the release boundary with a standard-library fixture. Continue by choosing the next **Field evidence open** row and retaining the actual run rather than promoting an explanation to completed evidence.

## Distributed system design · read-path puzzles

The core path now has 19 puzzles. Each diagram asks for a prediction before the decisive step and gives a reason to continue to the next problem. In puzzles 15–17 the learner runs the displayed routing, shared-read and circuit-breaker implementations with controlled inputs. Puzzle 18 changes the lifetime of one waiter on a shared read and reproduces both routing cases over loopback HTTP. The final project asks for a probe policy with a missing reply. The [roadmap](_course/system-design/ROADMAP.md) distinguishes those exercises from production qualification.

## Distributed system design · one confirmed grant through a split

Puzzle 10 now follows Ada's confirmed grant through a three-member network split before naming consensus. Its deterministic fixture refuses Ben on the isolated former leader, injects an unsafe minority acknowledgement, elects the member with the eligible history, backfills the missing prefix and replaces the uncommitted conflict after reconnection. The next production step remains automatic fencing of an old writer during a real promotion; the teaching fixture does not claim that evidence.

## Distributed system design · one late charge after expiry

Puzzle 11 now follows one five-minute hold through expiry, a replacement booking, a late provider success, duplicate delivery, a lost refund reply and authoritative reconciliation before introducing saga terminology. The Python/SQLite fixture asserts that Ben remains the seat owner, one charge creates one refund obligation and local completion waits for the provider result. The next production extension is a concurrent expiry/payment run against a sandbox provider with retained request and webhook identities.

## Distributed system design · one request before and after acquisition

Puzzle 12 now starts with four timestamps from one 950 ms request. The learner calculates 920 ms waiting for a pooled connection, 12 ms executing SQL and 18 ms of response work, then compares a second 950 ms trace whose query occupies 930 ms. A standard-library Python/SQLite fixture uses one real pooled connection to reproduce both sides of the acquisition boundary. The verifiable-skills map records the runnable transfer and keeps real pool/driver/database correlation under load explicitly open.

## Distributed system design · recover one deleted receipt

Puzzle 13 follows receipts 10, 20 and 30 through a saved copy, a mistaken deletion and a separate recovery copy. The diagram asks for a prediction before revealing the recovered receipts. The editable SQLite check detects missing and unexpected ID-and-amount pairs, then clears both differences after repair. The optional native PostgreSQL drill compares both stop points and restores a confirmed later sale from independent evidence.

## Distributed system design · one chair, two purchase attempts

Puzzle 14 separates the assigned-seat guarantee from the optional feed deadline exercise. The learner predicts the duplicate, sees the failure in editable SQLite, then checks the event-and-seat rule under cancellation and a different show. A two-connection command-line drill starts both buyers together and compares their recorded outcomes with the committed tickets.

## Distributed system design · follow one read from dispatch to reply

Puzzles 15–18 now build from assignment to shared work, failure admission and caller deadlines. The practice map covers every puzzle in the course with a changed condition and observable result. The revised final project asks for routing, storage-call and deadline evidence alongside the booking outcome.

## Distributed system design · stop an abandoned query

Puzzle 18 adds a local SQLite drill with both orders of a replacement caller arriving. The learner predicts which query survives, compares a stop request with the database's stop result and breaks the cleanup rule to remove the new pending read. The final project asks for both the database result and the survival of a later read when the learner adopts this policy. The professional check still requires a networked driver, concurrent traffic and a connection that can be reused after cancellation.

## Distributed system design · the first SQL question

Puzzle 00 follows one row through table selection, filtering and the displayed column. The learner reproduces a misleading empty result with a wrong-column filter, restores the query and compares it with a genuinely changed input.

## Distributed system design · one returned zero and zero changed rows

Puzzle 03 adds an optional SQLite exercise. The learner predicts the matched row count, the update result, the affected row count and the saved value. Removing the guard drops free capacity to −1 while the count stays zero. Restoring it and starting with one space produces one changed row whose new value is zero. The same browser engine reproduced the four runs. The production-sized SQL assessment remains open.

## Linux resource evidence · close the last socket descriptor

The Android practice chapter now asks learners to predict two TCP bind outcomes, match a process's descriptor links to the old listener's inode and verify a successful replacement after the last close. The drill tests both close orders with real loopback sockets on Linux. A multi-process service and a constrained container remain open in the skills map.

## Linux scheduling · explain elapsed time without more CPU work

Added a chapter lesson and a [self-checking scheduler drill](labs/linux-scheduling/README.md). Two processes sharing one logical CPU delayed a 200 ms CPU workload to roughly 400 ms. Moving the competing process reduced the measured job's ready-to-run wait. An intentional sleep then brought elapsed time back near 400 ms with little ready-to-run wait. The service-thread and CPU-quota assessment remains open.

## Kafka · recover the saved position after a consumer exits

Added a [real-broker exercise](labs/kafka-replay/handoff.html) with a pinned Kafka 4.1.1 setup. Changing how the worker stores a receipt prevents a repeated effect when the same record is delivered twice. Changing when the worker exits determines whether the replacement begins at offset 0 or 1. The skills map keeps the active-peer, SQL and multi-partition checks open.

## SQL · equal result sizes, unequal work

The [million-row feed lab](labs/sql/bookmark-feed-plan.md) checks two owners against the same time-first index. The rare owner's query rejects 990,000 rows. The owner-first index keeps its exact 20 results and fits a 64-block budget. The global feed still uses the time-first index. Measurements under concurrent reads and writes remain open.

## Distributed system design · check a connection after stopping a query

The [PostgreSQL drill](labs/read-path/postgres-cancel.md) observes the lock wait, reports the cancelled query and checks reuse of the same connection both before and after rollback. Integrating a real pool and measuring capacity under load remains open.

## Linux · find a listener that outlives its parent descriptor

The [socket drill](labs/linux-open-file/README.md#the-helper-still-owns-the-listener) compares a helper that inherits a listener with one that starts without it. It checks the namespace, two process IDs, descriptor links and actual bind outcomes. A container or service-manager run remains open.

## Distributed system design · reconstruct the price at noon

The [three-partition exercise](labs/kafka-replay/rebuild.html) starts with
the customer's disputed price. Reproduce the wrong value, repair all three
ends and verify resumption. [Two compacted histories](labs/kafka-replay/README.md#observe-actual-compaction)
show why a saved offset can outlive the evidence. Next test an already active
group member taking over a transactional SQL effect.

The [SQL companion](labs/kafka-replay/receipt.html) now reproduces a duplicate
charge and a lost one on PostgreSQL 17.6. The four introductory lessons keep
their original keys. Diagnosis, routing, shared reads and circuit breaking
now name the prior knowledge they use so readers can reopen those lessons.
