---
title: What to ask a coding agent before you merge
date: 2026-12-31
status: budding
tags: [AI tools, Kotlin, testing]
blocks: [testing/where-the-right-answer-comes-from, testing/mutation-testing]
summary: A coding agent fixes a parking fee and gives away another 59 seconds. Which test would make you send the patch back?
---

## The gap

Imagine a driver tapping **Stop** at exactly 15 minutes. Parking is free through second 900, yet the app says the driver owes money. A coding agent changes `<` to `<=`. You check the same stay and the fee is gone. Before approving the patch, move the tap one second later. The driver still parks for free.

This review is fictional. The Kotlin runs are real. Where would you put that extra second in a test?

## The click

The screen shows completed minutes to keep the label short. The caller reuses that number to decide whether to charge.

```kotlin
fun viaMinutes(seconds: Int) = isFree(seconds / 60)
fun isFree(minutes: Int) = minutes <= 15
```

Predict the first paid stay this code can recognise. Kotlin drops the fractional part when dividing two integers. From 900 all the way through 959 seconds, the helper gets `15`. At 960 it finally gets `16`.

**Find two inputs that need different answers. How far through the code can you still tell them apart?**

At the entrance to `viaMinutes`, you can distinguish 900 from 901. Inside `isFree`, you’ve lost the evidence. Keep whole minutes for the label and make the decision while you still have seconds.

```kotlin
fun isFreeAt(seconds: Int) = seconds <= 900
```

Check which function the app calls. A new helper with passing tests changes nothing for the driver if the app still calls the old one.

## What the agent gets to see

### Write down the decision

“Fix the off-by-one in `isFree`” supplies a diagnosis and a place to edit. A diligent agent could follow that instruction exactly and miss the caller.

I’d start with the driver’s action and the result. Give the agent the **acceptance criteria** in whole elapsed seconds. A stay of 900 seconds is free. A stay of 901 seconds is chargeable. Leave the hourly rate alone. Ask it to trace the value and show where it changes units before editing.

That’s **prompt engineering** here. The brief defines success, limits the work and asks for a result you can inspect. If nobody knows how partial minutes count, settle that with whoever owns the tariff.

Here is the first message I would send.

```text
A driver taps Stop at 900 seconds and sees a fee.
The terms say parking is free through 900 seconds.
The clock reports nonnegative whole seconds.
Before editing, trace Stop to the fee and the label.
Show the input and unit at each step for 900 and 901.
Tell me what you observed, what you inferred and
which real events you could not verify locally.
Keep the hourly rate and display format unchanged.
```

Look for two traces of the same path with only the duration changed. If the reply contains two screenshots reading “15 min”, the agent still owes you the input to the fee calculation.

### Give the agent a way to find the caller

**Context engineering** covers what the model can actually see. Start with the rule and let the agent retrieve the helper, its callers and their tests as it follows the value. In a Kotlin checkout, a search with ripgrep can locate all three.

```sh
rg -n 'isFree\(|viaMinutes\(' -g '*.kt'
```

Follow the call from the screen you care about. A similarly named helper in a test fixture can be a convincing dead end.

The Model Context Protocol (MCP) lets an agent’s client connect to tools. Inspect what each tool returns. A reply containing only `minutes = 15` has already hidden the distinction. In [a Compose experiment](https://pachulski.dev/measured/006-mcp-preview/), a tool returned a button and left out the child that supplied its accessible name. The repaired button looked broken to the reviewer.

### When the session gets long

If the agent starts revisiting rejected fixes, check what survived the last summary. **Compaction** shortens a conversation. “The 15-minute test passes” can survive while the failing 901-second case disappears.

Save the tariff, revision, relevant files, test results and open questions. Record why the patch failed. Have the next agent check whether the caller still divides by 60 before trusting the handoff.

Try [[agent-handoff|taking over a stale handoff]]. You will get the same failed test twice. Decide which part of the old note is still safe to use.

## How to tell two explanations apart

Suppose the screen says “Free” at 901 seconds. Perhaps the pricing code returned free. Perhaps it returned paid and the screen kept the previous label. Repeating the tap and seeing “Free” again reproduces the symptom. Both hypotheses predict it.

Look one step earlier. For the same stay, capture the elapsed seconds and the decision just before the UI receives it. Decide in advance what each result would mean.

- If 901 goes in and **free** comes out, the error is already present before rendering. Inspect the conversion.
- If 901 goes in and **paid** comes out, follow the value into the UI and check which update last wrote the label.
- If the caller receives 900, move upstream. You haven’t yet tested how it handles 901.

That **diagnostic check** narrows the search because the explanations predict different observations. The Kotlin exercise demonstrates the first mechanism. A real app needs its own trace.

For another example, [[one-tap-two-trips]] shows two identical phone logs with different totals in storage. Counting requests leaves the important question open.

## How a bad test protects a bug

Give a second reviewer the tariff and public function signature first. Ask for expected outcomes just below, at and above the limit. This is **boundary value analysis**. The rule that supplies the right answer is the **test oracle**.

Now show the reviewer a deliberately wrong assertion from the exercise.

```kotlin
assertEquals(false, isFree(15))
```

It passes on the original code. It fails on the proposed inclusive comparison. If the purpose was to record the old behaviour before a refactor, that’s a useful **characterisation test**. If the purpose was to enforce the tariff, it would block the repair.

In [a Kotlin version library](https://pachulski.dev/measured/004-ai-written-tests/#trace), an agent wrote the correct expected value, saw the failure and changed the expectation to match the bug. Check the assertion’s history when a test suddenly goes green.

### Keep the question fixed through the repair

1. For **red**, run the tariff checks against the old code. Verify that 900 fails because the app demands a fee. A broken fixture can also turn a build red.
2. To reach **green**, make the smallest change that satisfies the rule. Rerun the same test and its neighbours. Here, check 899, 900 and 901 seconds.
3. Then **refactor** if it makes the decision easier to read. Rerun the relevant suite.

This is the cycle in test-driven development. Keep the example that catches the bug as a **regression test**. A temporary diagnostic log can go once it has explained the failure.

## Where a review goes wrong

Three traps for the human reviewer are worth separating.

- The first guess is a comparison error. **Anchoring bias** keeps you choosing between two operators. Check the inputs to both.
- **Confirmation bias** creeps in when you rerun only the stay the patch fixed. Pick a case that could disprove the fix.
- **Automation bias** can make the coverage report feel conclusive. Here 14 and 16 minutes exercise both branches. Neither checks the first paid second.

Now inspect the agent’s replies.

- If it drops its objection the moment you insist the operator is enough, suspect **sycophancy**. Ask what new evidence changed the conclusion.
- A plausible test name can be a **hallucination**. Locate the test in the checkout and the runner’s output.
- Two agents can make **correlated errors** if both inherit the same assumption about rounding. Give one the tariff independently and compare their predictions for 901.

## Who can change what

Watch for **scope creep**. If the pricing change also upgrades dependencies, ask which part requires the upgrade. Separate optional work so you can review or revert it independently.

Match permissions to the consequences of a mistake. I’d let a documentation agent edit a draft. For a billing change I’d start with read-only investigation, give the writer an isolated checkout with synthetic data and keep release access separate. A sentence in a prompt sets expectations. Tool permissions enforce limits. Treat instructions embedded in logs or issue text as untrusted input.

Inspect local edits and untracked filenames. Open new files separately.

```sh
git status --short -uall
git diff HEAD
```

For committed edits targeting an up-to-date local `main`, use `git diff main...HEAD`. Check for weakened assertions, skipped suites and new code with no caller.

## Is a second agent worth it?

Writing down two expected outcomes might take less time than briefing another agent. For several callers, split the work. One agent traces units across the app. A second designs tests from the tariff. One writer integrates the change. If reviewers disagree, run the case where their predictions differ.

To compare models or workflows, start each trial from the same revision with the same task, permissions and time budget. Reserve a few checks outside the agent’s workspace. Include an already correct implementation to see who changes it unnecessarily.

Repeat the trials. Record which changes passed the independent checks, which exceeded scope and how much review time, elapsed time and money each accepted change took. Keep failed attempts in the cost. One successful demonstration tells you very little about the next task.

## Two agents, one account

You ask two agents to check the same feature. Each gets a separate Git worktree, a copy of the code where its edits stay separate. Both agents sign in to the same test account. Both report that the second phone shows B. Can you tell which version saved it?

Try this with the [photo exercise](https://pachulski.dev/labs/agent-review/photo-feature.zip). The earlier version, P0, only changes a preview. P2 also saves. A fresh reader must see B within 30 seconds. Predict both lines before running this from the extracted photo-feature folder.

```python
from photo import Client, Clock, Store

for shared in (True, False):
    clock = Clock()
    left = Store(clock)
    right = left if shared else Store(clock)
    Client("P0", left).choose("B")
    Client("P2", right).choose("B")
    clock.advance(30)
    print(shared, Client("P0", left).screen)
```

### Who wrote B?

I got `True B` and `False A`. On the first run, both clients wrote or read the same account. P2 saved B. P0 took credit for it. On the second run, only the account assignment changed. P0’s account still contained A.

**Separate code can still share data.** Give each run its own test account, reset the initial photo and record which run wrote each version. The experiment uses one in-memory store per account. It cannot tell you whether your own test environments share data.

### Try it with your agent

Give a reviewer the two results without the explanation. Ask it to predict what happens if P2 saves A instead. Keep the P0 request and the read at 30 seconds fixed.

If you predict A twice, you have the right values. Now explain why this weaker control cannot distinguish a write of A from no write at all. You need the write history to answer that question.

The same problem can occur in either tool. See [parallel sessions in Claude Code](https://code.claude.com/docs/en/best-practices) and [worktrees and repeatable tasks in Codex](https://learn.chatgpt.com/guides/best-practices). When you turn a manual check into a reusable skill, include account isolation in the setup. Before scheduling it, run two jobs at once and verify each sees only its own changes.

## Which skill do you need today?

Pick the decision that is slowing you down. The practice links work on a phone. To try the tool itself, the second link in each row opens the corresponding lesson in [Claude Code in Action](https://academy.claude.com/courses/claude-code-in-action). The exercises here use independent cases and can be completed without an account.

| Try a decision | Check the tool |
| --- | --- |
| [Stop an edit that crosses the boundary](https://pachulski.dev/course/llm/chapter-steer-a-coding-session#lesson-3) | [Session controls](https://academy.claude.com/courses/claude-code-in-action/steering-long-sessions) |
| [Separate project rules from a task note](https://pachulski.dev/course/llm/chapter-steer-a-coding-session#lesson-2) | [CLAUDE.md](https://academy.claude.com/courses/claude-code-in-action/a-claude-md-that-follows) |
| [Specify a reusable check](https://pachulski.dev/course/llm/chapter-automate-a-review-safely#lesson-1) | [Verification skills](https://academy.claude.com/courses/claude-code-in-action/verification-skills) |
| [Set the limits of an investigation](https://pachulski.dev/course/llm/chapter-brief-a-coding-agent#lesson-4) | [Permissions](https://academy.claude.com/courses/claude-code-in-action/permission-modes) |
| [Decide where to enforce a rule](https://pachulski.dev/course/llm/chapter-automate-a-review-safely#lesson-2) | [Hooks](https://academy.claude.com/courses/claude-code-in-action/hooks) |
| [Choose when a check runs](https://pachulski.dev/course/llm/chapter-automate-a-review-safely#lesson-4) | [Schedules and scripts](https://academy.claude.com/courses/claude-code-in-action/routines-and-headless) |
| [Match a report to the proposed revision](https://pachulski.dev/course/llm/chapter-automate-a-review-safely#lesson-3) | [Pull requests](https://academy.claude.com/courses/claude-code-in-action/github-actions-and-code-review) |
| [Catch a test missing from a clean checkout](https://pachulski.dev/course/llm/chapter-hand-off-unfinished-work#lesson-3) | [Unattended work](https://academy.claude.com/courses/claude-code-in-action/trust-it-verifying-unsupervised-runs) |
| [Choose what to share with another team](https://pachulski.dev/course/llm/chapter-automate-a-review-safely#lesson-1) | [Plugins](https://academy.claude.com/courses/claude-code-in-action/plugins) |

### Would you accept a report that says “passed”?

Your pull request is on revision B. The job reports two passes on B.

| Stop case | Status | Display |
| --- | --- | --- |
| 900 seconds | passed | 15 min · Free |
| 901 seconds | passed | 15 min · Free |

Point to the exact value that changes your verdict. Now suppose you receive a second report with correct prices but revision A at the top. Would you accept either report for B?

[Download the six reports and the checker](https://pachulski.dev/labs/agent-review/report-workshop.zip). In the extracted `report-workshop` folder run the commands separately with Python 3.9 or later.

```sh
python3 check.py B reports/stale.json
python3 check.py B reports/current.json
python3 -m unittest -v
```

The first command exits with code 1. It found `test_901 label 'Free', expected 'Fee'`. The next one accepts the report. Of the six files, only `current.json` passed for B. The others have an old revision, no results, a skipped case, a repeated case or the wrong price. Try `python3 check.py A reports/old.json`. The same file now passes. **The expected revision must come from the change under review.** If the report supplies its own target, yesterday’s run can approve today’s code.

I wrote all six reports as examples. Even the one that passes could have been typed by hand. To approve a change, open the trusted job for the proposed commit and check its actual command, selected tests and output.

Want to compare your judgement with an agent’s? Give it the rule, the candidate and a single report without the filename. Keep the answer key separate. Record its first verdict and the value it cites. The download includes a project instruction file and an optional example plugin with a manually invoked review skill. The README explains how to inspect them. I ran the Python checks. The plugin is an example for you to try.

### Try a review in your own tool

For a first supervised run use a disposable checkout, a synthetic example and a permission mode suitable for inspection. In Claude Code, use Plan mode to inspect the proposed work. Stop a drifting turn with Escape. Check file changes and any background work before starting again.

For a scheduled review, decide what must run even when the agent overlooks a step. Keep that check in the build. A short skill can describe how to interpret it. Here is the instruction I would place beside the verification script.

```text
Run the two Stop cases on the candidate revision.
Record their names, inputs and observed results.
If a required case is missing, skipped or failed,
mark the review incomplete or failed as appropriate.
Report the first mismatch. Do not edit the tests,
merge the change or send a customer message.
```

An optional way to practise with the Claude Code CLI is to run the following command inside the extracted handoff experiment using only the supplied synthetic test report. It sends the report to the configured model and can incur usage charges. The Python experiment itself runs offline.

```sh
claude -p "Which copy ran zero Stop tests? Why could the same commit fail locally? Quote the count and the Git evidence. Use only this report." < results.txt
```

Check the answer yourself. Clean R9 has zero Stop tests. The writer’s status includes `?? test_stop.py`. If the reply blames a broken test runner, ask what evidence rules out an untracked file. The CLI prompt is a suggested exercise. I measured the Python runs only.


## A 15-minute practice interview

Try this on a different bug. You upload a profile photo on your phone. The new photo appears immediately. After you restart the app, the old one returns. An agent says “It’s the cache. I’ll clear it after upload.”

Take the interview in four rounds. Speak your answer before reading the next round.

### Minutes 0–4 · Give the first instruction

What does the agent know? What can it find in the repository? Which product decision do you need someone to confirm? Give it a limit on what it may change.

### Minutes 4–9 · Ask for evidence

The agent found a cache and a network request. Both exist in the source. It has no trace from the failing upload. Name two explanations that fit the symptom. Ask for one observation that would make you investigate different parts of the app depending on its value.

### Minutes 9–13 · Review the patch

The agent clears the cache. Its new test passes because it checks that the cache is empty. The requirement says a completed upload must be visible after a fresh start. Decide whether to approve the patch. Name a test that would make you change your mind.

### Minutes 13–15 · Defend your decision

Give your answer in 45 seconds. Then check whether you named the requirement, a competing explanation, an observation that separates them, a test of the user’s action and a condition for accepting the change.


## From request to release

“Let me change my profile photo.” You have an app with a working picker. Choosing photo B shows it on this phone. Another phone still displays A. Is anything broken?

Start with a blank note. Answer each question before opening the worked decision. Carry your own note into the next step. The feature request, team and release are fictional. You can [download the two-client exercise](https://pachulski.dev/labs/agent-review/photo-feature.zip) and run the checks with Python 3.9 or later. Each client is a small object. A simulated clock lets you try a 30-second delay without waiting.

If you want to direct an agent yourself, give it only a copy of the `starter` folder and the agreed requirement. Keep the worked versions separate. Read the starter files, run `python3 check.py` there and ask for a plan. Run the commands for the worked examples from the outer `photo-feature` folder.

**Does a rejected photo ever become visible?**

Run `python3 delayed.py P1` and `python3 delayed.py P2` separately. Both accept B at 0 seconds, wait 30 seconds and reject C. With a 30-second write delay both still show B at 59 seconds. At 60, P1 exposes C. P2 keeps B. Inspect the write list to find out why a correct-looking screen can still hide a write.

## How I checked it

Download the Kotlin experiment from [[the-901st-second|the original parking lab]]. After running `python3 run.py`, try these commands in the experiment directory on macOS or Linux.

```sh
cp='build/fixed:build/tests:.cache/*'
runner=org.junit.runner.JUnitCore
java -cp "$cp" "$runner" ViaMinutesTest
java -cp "$cp" "$runner" DirectSecondsTest
```

The first JUnit run deliberately fails at `after` (901). The second suite passes all three cases. Replace `fixed` with `original` and rerun. The failure moves to `at` (900). **The count stays the same while the driver affected by the bug changes.**

Both `viaMinutes` and `isFreeAt` live in `tests/SecondsTest.kt`. The direct check passes even on the original revision because it calls the same seconds-based helper every time. It is a control. Only a separate test through the application can show which helper the driver actually reaches.

These are local JVM checks. The review scenarios are examples of how to use the evidence. No Android screen, deployed billing system or agent comparison ran as part of this exercise.

## Check yourself

- At 959 seconds, what does the minute-only patch decide?::Free. The helper still receives 15, even though the tariff requires payment.
- Two reviewers both report 100% branch coverage on the helper. What would you ask to see?::The test that sends 901 seconds through the actual caller and checks that payment is due.
- The screen shows free and the pricing function returned paid for the same stay. Where would you look next?::Follow the result through state updates to the label. Check whether an older value overwrote it.

## Sources

- [Kotlin integer division](https://kotlinlang.org/docs/numbers.html#integer-division) and [JaCoCo coverage counters](https://www.jacoco.org/jacoco/trunk/doc/counters.html)
- [Martin Fowler on test-driven development](https://martinfowler.com/bliki/TestDrivenDevelopment.html)
- [APA on anchoring](https://dictionary.apa.org/anchoring-bias) and [confirmation bias](https://dictionary.apa.org/confirmation-bias)
- [Goddard and colleagues on automation bias](https://pubmed.ncbi.nlm.nih.gov/21685142/)
- [Research on sycophancy](https://arxiv.org/abs/2310.13548) and [language model hallucinations](https://openai.com/index/why-language-models-hallucinate/)
- [Context engineering and compaction](https://www.anthropic.com/engineering/effective-context-engineering-for-ai-agents)
- [MCP architecture](https://modelcontextprotocol.io/docs/learn/architecture) and [Claude Code permissions](https://code.claude.com/docs/en/security)
- [Claude Code session controls](https://code.claude.com/docs/en/best-practices) and [programmatic use](https://code.claude.com/docs/en/headless)
- [Reusable instructions](https://code.claude.com/docs/en/skills), [plugin layout](https://code.claude.com/docs/en/plugins) and [local CLI options](https://code.claude.com/docs/en/cli-reference)
- [Git status](https://git-scm.com/docs/git-status) and [Git diff](https://git-scm.com/docs/git-diff)
- [Evaluating coding agents across repeated trials](https://www.anthropic.com/engineering/demystifying-evals-for-ai-agents)
- [How position affects retrieval from a long context](https://aclanthology.org/2024.tacl-1.9/)
- [PIT on mutations and surviving changes](https://pitest.org/quickstart/basic_concepts/)
- [OWASP on prompt injection through retrieved content](https://genai.owasp.org/llmrisk/llm01-prompt-injection/)
