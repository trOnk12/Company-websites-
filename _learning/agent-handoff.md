---
title: A coding agent handed me a failing test. The cause had changed.
date: 2026-12-31
status: budding
tags: [AI tools, testing, Git]
summary: A parking screen says Free at 901 seconds. Take over the investigation, compare two revisions and find out why a clean checkout loses the test.
---

## The gap

Imagine opening this note from the previous shift.

“I tapped Stop after 901 seconds. The screen still says Free. Pricing dropped the last second. Fix the conversion.”

Parking is free through 900 whole seconds. A stay of 901 seconds costs money. The clock on screen shows completed minutes, so both times read **15 min**.

The note describes revision R8. Your working copy is already on R9. You tap Stop at 901 seconds and see **Free**. That is exactly what the previous engineer saw. Would you make the proposed edit?

The note is fictional. I ran the three revisions in a small Python and Git experiment. Each test starts with the same preview at 900 seconds, showing **15 min** and **Free**. Decide what to ask the agent to check before you read the explanation.

## The click

The two versions fail the same test. Find the first place the results disagree.

| At 901 seconds | R8 | R9 |
| --- | --- | --- |
| Input to pricing | 15 min | 901 s |
| Decision | Free | Fee |
| Price on screen | Free | Free |

**The symptom survived the fix. Its cause changed.** R8 hands the pricing function a rounded time. R9 keeps the seconds and makes the right decision. The screen still shows Free.

Here is the line in `r9.py` that kept the previous screen.

```python
if duration(seconds) == previous.time:
    return decision, previous
```

The previous display said 15 min. The new duration also says 15 min. The code skips a redraw to avoid repeating work. It uses the time label to decide whether anything on screen has changed. A price can change within a minute.

R10 writes the new price even when the time label stays the same. The 900-second control still says Free. At 901 seconds the screen finally says Fee.

## The test that disappeared

The next engineer reports two passing tests on a clean copy of R9. Both call `fee_in_seconds` directly. They even passed on R8, where Stop called a different function, `fee_in_minutes`. Only the Stop tests follow the button press through the decision to the display.

Here is what the writer saw before handing off.

```text
git status --short -uall | ?? test_stop.py
git diff HEAD | empty
```

The question marks mean the file is untracked in this working copy. The diff shows no changes to tracked files. A clean checkout of the same commit receives the helper tests and loses both Stop tests.

| Run | Helper tests | Stop tests |
| --- | --- | --- |
| R8 local | 2 passed | 2 ran, 901 failed at the decision |
| R9 local | 2 passed | 2 ran, 901 failed at the screen |
| R9 clean | 2 passed | 0 ran |
| R10 clean | 2 passed | 2 passed |

The checker requires both named Stop tests. It rejects the empty selection. R10 records the same test file in Git and repairs the screen update. You can check the screen repair by comparing local R9 with clean R10. The extra clean R9 run isolates the missing file.

## Give the next agent a starting point

Try dictating a handoff for **local R9** in 45 seconds. A useful note lets the next person disagree with you. Include the rule, the revision, the result, the missing evidence and a limit on the next action.

```text
Run python3 run.py in the lab. Read R9 local.
Start with the 900 s preview of 15 min and Free.
Keep 15 min on both stays. Free through 900 s.
At local R9, test_stop.Stop.test_901 got Fee
from pricing but Free from the screen.
test_stop.py is untracked. A clean R9 copy
runs zero Stop cases. No customer trace exists.
Inspect only. Compare the display update at
900 and 901 before proposing a change.
```

On the receiving side, check where you are before you reuse the result.

```sh
git rev-parse HEAD
git status --short --branch -uall
git diff HEAD
git ls-files -- test_stop.py
```

These commands are for a project checkout. The downloadable experiment creates its own temporary repository and checks the missing file automatically. If the note and checkout disagree, preserve the original evidence and ask for the missing test or patch. A new model cannot infer the contents of an untracked file from a commit ID.

For the original Kotlin boundary experiment, try [[the-901st-second|the one-second parking challenge]]. For more prompts, open [[review-a-coding-agent|the field guide to agent reviews]].

## How I checked it

[Download the Python experiment and recorded output](https://pachulski.dev/labs/agent-review/handoff-proof.zip). Extract it, enter the `handoff-proof` folder and run the command below with Python 3.9 or later and Git 2.23 or later.

```sh
python3 run.py
```

The runner builds R8, R9 and R10 in a temporary Git repository. It checks which assertion failed, that both R9 folders point to the same commit, that the clean copy rejects a missing test and that both named cases pass on R10. Compare your output with `results.txt`. The runner needs no model account or network connection.

The browser exercise replays observations from this experiment. The screen is a small Python object. No Android app, payment service or customer records were involved. This run measures no difference between coding agents.

## Check yourself

- Which piece of the R8 handoff would you still use on R9?::The rule, starting preview and 901-second input. Check the fee decision again before reusing the diagnosis.
- Suppose both the preview and Stop already say Fee. Would that catch a stale price?::A frozen view could pass. Start with Free at 900 and stop at 901 so the price must change while the minute stays fixed.
- The file is now tracked but both Stop tests are skipped. Would you accept the run?::Inspect the selected and completed test names. Both required cases must actually run and pass on the proposed revision.
- A download says Complete even after a failed save. What would you compare?::For the same operation compare the persisted result with the state sent to the screen. A progress indicator reaching 100 percent can occur before the save finishes.

## Sources

- [Git status and untracked paths](https://git-scm.com/docs/git-status)
- [Git worktrees](https://git-scm.com/docs/git-worktree)
- [Python test discovery](https://docs.python.org/3/library/unittest.html#test-discovery)
- [Anthropic on preserving progress across agent sessions](https://www.anthropic.com/engineering/effective-harnesses-for-long-running-agents)
- [Claude Academy on checking unattended work](https://academy.claude.com/courses/claude-code-in-action/trust-it-verifying-unsupervised-runs)
