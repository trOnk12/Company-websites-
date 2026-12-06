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
