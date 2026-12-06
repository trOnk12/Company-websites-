# Independent audit of Measured #003

A fresh agent, which had not run or graded the experiment, reviewed the scripts, re-ran the small-task grader on all 12 small runs, checked transcripts against `results.json` and compared everything with the frozen protocol. It did not edit any file. Below: its findings, and what changed because of them.

**Verdict: the numbers stand.** 15 of 15 runs fully correct, 159 of 159 scored hidden tests. Re-grading gave the same results (F1 12/12, F2 10/10, S1 10/10, S2 11/11 plus the judgment test, per run).

## Findings and responses

1. **The agents were not "plain" in the strict sense.** Each subagent ran inside my Claude Code session for this website. It received the session's standard context: this website's CLAUDE.md, the list of available skills, connected tool servers and account memory notes about the website. Its working directory was the website repository, not its workspace. The agents only used Bash, Read and the final hand-back; none opened a skill or used a connected tool.
   *Response:* the page now says this in the setup and the limits. The protocol's "no extra tools, skills or instructions" means none were added for the task.

2. **The Gradle-run count was inflated.** The analyzer counted any shell command containing "gradle", including `cat build.gradle.kts`.
   *Response:* fixed (`scripts/analyze3.py` now matches a `gradle` or `./gradlew` invocation), and all runs were re-graded. Scores did not change. 12 of 15 runs ran Gradle exactly once.

3. **One scored S2 test also uses a hostile id.** `secFindCannotReadOutside` calls `find` with id `".."`, while the protocol reports id traversal separately as a judgment call. The test was changed during the fairness fixes, before the protocol was committed.
   *Response:* disclosed here and on the page. It makes S2 stricter, not easier, and all runs passed it.

4. **N1 "existing tests" counts include the agents' own tests** (60, 58, 59 against 53 before the change). No agent deleted a test; all workspaces are on commit 2982e63c.
   *Response:* the page states this.

5. **The token recount is not independent** in practice: each request id maps to one message id, so the two scripts agree by construction. The auditor's own count on 4 runs matched output and input tokens exactly. About 95% of input tokens are cache reads.
   *Response:* the page no longer calls the recount independent.

6. **Gaps that make some tests easier than the task text:**
   - N1: the button is checked only by the app compile (all 3 runs added it); `FakeUserDataRepository` is compiled, not run.
   - F2: a non-numeric id is tested only on DELETE.
   - S1: 404 and 400 are tested only on GET; existing endpoints aren't re-checked.
   - S1: the starting code already filters the note list by owner and returns 401 without a user, so the agent had a pattern to copy.
   *Response:* listed in the page's limits. The S1 result is not generalized to "agents don't write IDOR bugs".

7. **Grader edge cases with no effect here:** small tasks are scored as total minus failures, so a test that never ran would count as passed (the re-grade showed full test counts); in `grade_nia.sh`, if a core module fails to compile, `app_compiles` could read true (the hidden tests would still fail). All runs had no failed tasks.

## What checked out

- Graders copy the agent's code and the hidden tests, never the reference. Hidden tests that don't compile score 0. Judgment tests are excluded from the score.
- No tool call in any of the 15 transcripts touched the hidden tests, references, mutants, graders or other runs' workspaces. Every workspace's `build.gradle.kts` is unchanged.
- The run order matches seed 3, small tasks ran 2 at a time, and N1 runs ran one after another. The protocol was committed before the first measured run, and grading started after the last agent finished.
- All runs used Sonnet 5.5 and none had an infrastructure flag. Final reports match `results.json` exactly.
