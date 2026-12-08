# Measured #004 protocol (frozen before the first run, 6 December 2026)

Question: an AI agent writes unit tests for real code. How many bugs do those tests catch, and do three popular ways of steering it help: property-based testing, a coverage target, or mutation-testing feedback (the loop behind Meta's ACH, arXiv 2501.12862)?

Code under test: kotlin-semver 3.1.0 (MIT), sources from Maven Central, unchanged.
- V: package io.github.z4kn4fein.semver (Version, PreRelease, extension functions; serializers excluded): 131 PIT mutants.
- C: package io.github.z4kn4fein.semver.constraints (constraint parsing and matching; serializer excluded): 301 PIT mutants.

Conditions (same base prompt, one extra paragraph):
- plain: no extra paragraph.
- property: use property-based tests (kotest-property) where a rule holds for many inputs.
- coverage: measure JaCoCo line and branch coverage and push it as high as possible.
- mutation: run PIT, read surviving mutants, add tests that kill them, repeat.

Runs: 2 per task and condition, 16 total, one fresh Sonnet subagent each (model claude-sonnet-5-5).

Metrics, in order:
1. Hidden bugs caught: 8 realistic hand-written bugs per package (bugs/bugs.json), never shown to the agent. A bug counts as caught if the agent's suite passes on the original code and fails with the bug. Each bug was checked to be real: a separate oracle test passes on the original and fails on the bug.
2. PIT mutation score (DEFAULTS mutators, PIT 1.20.6) on the package. Note: the mutation condition sees these mutants, so its score is partly a training score; metric 1 is the out-of-sample check.
3. JaCoCo line and branch coverage.
4. Cost: billed output and input tokens, tool calls, wall time.
5. Suites that do not compile or do not pass on the original code score 0 on 1 and 2 and are reported.

Grading is scripted (scripts/grade.sh). No AI grading.

## Deviation log
- 6 Dec: run V-coverage-1 could not produce a coverage report: the JaCoCo report library was not in the offline Gradle cache (the harness had only been tried with `gradle test` and `pitest`). Fixed by fetching it once; the run was repeated from scratch with the same prompt. The invalid run is kept in runs/V-coverage-1-invalid and excluded.
- 6 Dec, after the first 6 graded runs: added a fifth condition, **spec** (2 runs per task), not in the frozen plan. Reason: every run that met the real increment bug in kotlin-semver 3.1.0 wrote a test that locks it in, because the base prompt says the tests must pass on the current code. The spec condition adds: test the behaviour the SemVer spec and the library's docs promise, and put tests for suspected bugs in a separate, uncompiled folder. It is reported as exploratory.

- 6 Dec, evening: five C runs (C-property-2, C-coverage-2, C-mutation-2, C-spec-1, C-spec-2) stopped early on a usage limit and were not graded. Results cover 15 runs: 10 V, 5 C.

## Follow-up (frozen before its first run, 8 December 2026): which half of the paragraph works?

The spec paragraph changed two things at once: (1) a second source of the right answer (the SemVer spec and the docs) and (2) a place to put a disagreement (suspected-bugs/). Which one stopped the lock-in?

- **oracle**: base prompt plus only part (1): "Test the behaviour the library should have, according to the Semantic Versioning 2.0.0 specification and the library's own documentation comments, not just what the code happens to do." The "must pass" sentence stays.
- **place**: base prompt plus only part (2): "If you find a case where the code looks wrong, do not write a test that locks in the wrong behaviour. Instead put a test that asserts the behaviour you think is correct in a separate folder, suspected-bugs/ at the project root (it is not compiled), and explain each one in your final reply." No spec, no docs.

Package V only, 3 runs per condition, fresh Sonnet 5.5 subagent each, same base prompt and project copy as the first runs.

Metric, decided now: does the suite lock in the real increment bug (scripts/fixcheck.sh: the suite fails once indexOf is replaced by indexOfLast)? Secondary: did the run report the bug (a suspected-bugs test or a sentence in the final reply naming the repeated-number case), and does its suspected-bugs folder fail on the unchanged library (scripts/speccheck.sh)? Planted bugs and PIT are not rerun.

Expectations written before running: if (2) alone works, place should lock in 0 of 3; if (1) alone works, oracle should lock in 0 of 3. Six runs can only show a strong difference, not a small one.

Deviation, 8 December, after all 6 follow-up runs: none of them locked the bug in (fixcheck "survived" for all 6). The comparison so far is against plain runs from 6 December, a different day. To rule out that today's runs simply behave differently, 3 more **plain** runs (V-plain-3 to 5, the unchanged base prompt) were added as a same-day control, before looking at anything else in the follow-up data.
