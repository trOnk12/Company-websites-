# Catalog lesson review, 19 December 2026

## Follow-up · Guided practice

The JVM retry queue lesson received 9/10 from a fresh learner. It teaches arrival order, due time,
and breaking ties using the same three jobs. Java 21 independently reproduced the expected order.
The Perfetto learner review improved from 7/10 to 9/10 after the text taught the interval boundary.
Perfetto v60 produced both worker results and the edge case at exactly 23 ms. The transport fixture
reproduced one reused connection, two fresh connections and a measured response delay on loopback.
Android BLE distinguishes accepting the descriptor write, confirming it and receiving a measurement.
The Android APIs were reviewed against the documentation. A run with a physical strap remains open.

Baseline: main at `0c10389f37511c59f1d7984228acda1bcdaaf6b0`. Three independent reviewers read
every practice lesson and the opening and mandatory quiz of every main-path puzzle. The editor used the
findings to prioritize incorrect answers, lessons that contradicted themselves, missing premises, and
instructions that could not demonstrate their stated result. The opening and quiz pass covers each puzzle.
Reading every explanation, checking every source claim, and watching each diagram step are separate reviews.

| Course | Puzzle openings and quizzes | Practice lessons | Verified finding or next depth check |
|---|---:|---:|---|
| Android | 23 | 34 | Fix quiz feedback on shared counters and finishing an Activity. Make the R8 exercise verify the reflective path before proposing a performance comparison. Verify ANR timing and init service traces next. |
| Backend operations | 18 | 17 | Require a successful HTTP request inside the server container before comparing bridge access with loopback. Execute the full drill on Linux Docker Engine. |
| Bluetooth LE | 5 | 7 | Ask about occasional sensor activity and a continuous audio workload without implying BLE excludes audio. Verify local enable, write acceptance and descriptor completion for the subscription drill next. |
| Compose Multiplatform | 11 | 3 | State the immutable-item premise for a remembered filter. Repeat the edit with observable item state on a supported build. |
| Docker | 17 | 0 | Resolve the named container's exact host process in three labs. Check both runtime state locations in the runtime drill. Verify the revised commands on both Linux daemon layouts. |
| iOS | 5 | 14 | Next collect a trace and symbols from a reproducible stale-result or crash investigation. |
| JVM | 27 | 10 | Specify the worker maximum before asking what happens on saturation. Extend the loop before asking about batch 1,000. Verified with OpenJDK 21. |
| Kotlin Multiplatform | 32 | 3 | Give the Apple compilation question its no-custom-C-bindings premise. Verify with a Linux build and a separate macOS link. |
| LLM | 10 | 8 | Ask learners to use the chosen model's rates. A token count alone cannot determine a price per token. The existing TF-IDF comparison reproduced 7/12 at rank 1 and 9/12 at rank 3. |
| Performance | 10 | 8 | The Perfetto exercise describes filtering by track and interval but its query omits both. Supply a trace with repeated event names and check the returned rows. |
| Security | 9 | 6 | Specify mandatory PKCE for the native public client and show authorization via the system browser. Add a seventh practice lesson with a Python regression test for safe log output. |
| Mobile system design | 11 | 9 | Correct the 54,000-byte calculation and make the radio quiz distinguish the first wake-up from later extensions of the active tail. |
| Distributed system design | 19 | 18 | Keep replica eligibility separate from a missing booking. Exercise two signed-in owners at the same replay position. The reviewer executed all 17 default browser SQL blocks in SQLite on the baseline. |
| Testing | 3 | 0 | Repair a final project with an impossible baseline, teach PIT's uncovered result and scope shrinking to the candidates it explores. |
| Transport | 5 | 3 | Mark the timing figures as a worked estimate. Capture phases on fresh and reused real connections next. |
| **Total** | **205** | **140** | **141 practice lessons after this change.** |

The security practice [lesson and local drill](security/topics.json) were reviewed separately. The first
beginner review scored 5/10 because the 503 event name and the run instructions were missing. The fresh
re-review scored 8/10 after those details were taught in the example. The technical review scored 8/10
and independently ran the positive case, the missing field failure and a change to excluded inputs.
The [lab instructions](../labs/security-logging/README.md) define the evidence still needed from a deployed
logging pipeline.

Use the [coverage table](COVERAGE.md) and [professional skills map](PROFESSIONAL-SKILLS.md) to track the
remaining real-device, database and infrastructure exercises. A paper prediction earns credit for
reasoning. Qualifying operational behavior requires the corresponding run and observable result.
