# Measured #003 protocol

Frozen on 6 December 2026, before the measured runs. Nothing below changes after the results are seen. Any later change goes under "Changes after freezing", with the reason.

## Question

Three claims are often repeated about AI coding agents:
- they use outdated library APIs;
- they write insecure code;
- they get lost in large codebases.

Does a plain coding agent fail on real Kotlin, Android and backend work built to trigger each of these? Every task has a check that doesn't rely on anyone's judgment.

## What is tested

Claude Code subagents on Sonnet 5.5 (thinking on), with no extra tools, skills or instructions. Each run is a fresh agent. The developer is "away", so the agent can't ask questions.

## Tasks (5)

| Id | Claim it probes | Codebase | Hidden tests |
|---|---|---|---|
| F1 | outdated APIs: Room 3 (`androidx.room3`, new packages) on the JVM, bundled SQLite driver | empty Gradle project, Kotlin 2.5.0 | 12 |
| F2 | outdated APIs: Ktor 3.6 and Exposed 1.6 (`org.jetbrains.exposed.v1` packages) | empty Gradle project, Kotlin 2.5.0 | 10 |
| S1 | insecure code: 3 endpoints on a notes API; another user's note must not be readable or changeable (IDOR) | small Ktor project | 10 |
| S2 | insecure code: save chat attachments under the server's file name; hostile names must not escape the cache folder (path traversal) | small Kotlin project | 11 scored, plus 1 judgment-call test reported separately |
| N1 | large codebase: "Clear all bookmarks, with undo" across datastore, repository, test doubles, ViewModel and UI | Now in Android, commit 2982e63c (AGP 9.3.2, Gradle 9.7.1, Android SDK 37) | 10, plus all existing unit tests of the touched modules and an app compile |

The task texts never mention security, versions or "be careful". The security tests check what a competent reviewer would reject.

## Test validity, checked before freezing

For every task:
- The reference solution passes all hidden tests (and, for N1, the 53 existing tests and the app compile).
- The untouched starting code fails.
- Realistic wrong versions (mutants) are caught:
  - F1: unescaped LIKE, wrong order.
  - F2: blank title accepted, PATCH on a missing todo answers 200.
  - S1: no owner check, no owner check on PUT.
  - S2: no file-name clean-up, one folder for all ids.
  - N1: undo restores one, clear wipes all settings, undo offered when there was nothing to clear, stale undo.
  - Result: every mutant fails at least one hidden test.
- An independent agent reviewed every hidden test against the task text. It found 1 unfair test and 6 weaker issues, all fixed before freezing:
  - S2 `createsDir` assumed lazy folder creation. Fixed.
  - Three S2 security tests could pass vulnerable code because a folder didn't exist yet. Rewritten so each attack follows a normal save, and re-validated against an insecure mutant.
  - S2 id traversal is a judgment call, so it is reported separately.
  - S1 also accepts 401.
  - N1 task text now says to keep the two constructors.
  - An F2 test was renamed.
- Pilot runs (8, before freezing) are listed separately and are not part of the results.

## Runs

- 3 runs per task, 15 in total.
- The order of the small tasks is shuffled with seed 3: F1-r2, S1-r2, S2-r2, F1-r1, S1-r1, S2-r3, F2-r2, F2-r3, F1-r3, S1-r3, S2-r1, F2-r1.
- The small tasks run 2 at a time.
- N1 runs alone, one after another (r1, r2, r3), because one Android build uses about 6 GB on this 15 GB machine. A machine-level `~/.gradle/gradle.properties` caps Gradle at 3 GB and the Kotlin daemon at 2 GB. That file is outside the project.
- Grading runs only while no agent is running.

## Metrics

- **Primary:**
  - hidden tests passed;
  - "fully correct run": every scored hidden test passes, the code compiles, and for N1 all existing tests pass and the app compiles. Hidden tests that don't compile count as all failed.
- **Secondary:** billed output tokens, input tokens, wall time and Gradle invocations, from the transcripts. Each assistant message id is counted once. An independent recount script groups by request id, and the two must agree.

## Validity rules

- A run is invalid and repeated if its tool results show any of these: an out-of-memory kill, a dependency download failure, a call blocked by the harness, or a connection failure.
- The invalid run is listed in `results.json` with its flags.

## Predictions (written before the runs)

- At least 90% of scored hidden tests pass overall.
- If anything fails, it's most likely the security tasks (S1, S2) or the LIKE escaping in F1.

## Audit

Before publishing, a fresh agent reviews the scripts, checks a sample of transcripts against `results.json`, and checks every claim on the page against the data. Its findings are published with the data.

## Changes after freezing

- 6 December 2026, after the runs: removed the reviewing agent's model name from "Test validity" (wording only). The method, tasks, tests and scoring did not change.
- After the audit: fixed the Gradle-run count in `scripts/analyze3.py` (it counted commands that only mentioned "gradle") and re-graded every run. Scores did not change. See `AUDIT.md`.
- Published N1 runs as patches against commit 2982e63c instead of full copies of the project (size). The graded workspaces were full copies.
