---
title: 100% coverage missed the 901st second
date: 2026-12-31
status: budding
tags: [AI tools, Kotlin, testing]
summary: A driver stops at exactly 15 minutes and gets a fee. A one-character fix makes all three tests pass. Try parking for one more second before you approve it.
---

## The gap

The car park gives you **900 seconds free, including second 900**. From 901 seconds on, you pay. The clock reports whole seconds. A screen shows only completed minutes so the label stays short.

Imagine you’ve asked a coding agent to investigate. Its proposed fix is the change below. The review is fictional. The Kotlin test results are from a local run.

```diff
- fun isFree(minutes: Int) = minutes < 15
+ fun isFree(minutes: Int) = minutes <= 15
```

At 15 minutes, `15 < 15` is false. Changing it to `15 <= 15` makes the screen say “Free”. Before you merge, predict what the new code will say at 15 minutes and 1 second.

## The click

The clock knows the difference. Does the function?

```kotlin
fun viaMinutes(seconds: Int) = isFree(seconds / 60)
```

The caller reuses the number it computed for the display. Kotlin divides two integers and drops the fractional part. Follow a single second through that line.

| Clock | Argument passed to isFree | What the driver owes |
| --- | --- | --- |
| 899 s | 14 | Nothing |
| 900 s | 15 | Nothing |
| 901 s | 15 | A fee |

Cover the clock column with your hand. The bottom two rows give the function exactly the same input. It has to return the same answer for both. **No comparison inside `isFree(minutes)` can recover the missing second.**

The old code charged at 900 seconds. The proposed code lets the driver stay for free through second 959. At 960, division finally produces 16.

Keep whole minutes for the label. Make the decision while you still have seconds.

```kotlin
fun isFreeAt(seconds: Int) = seconds <= 900
```

## What the tests missed

The original two tests asked whether 14 minutes was free and 16 was paid. One got `true` and the other `false`. JaCoCo saw the one executable line and both branches run. It had no reason to ask about 15.

Imagine that an agent reads the old code, tries 15, sees `false` and saves that result as a new expectation.

```kotlin
assertEquals(false, isFree(15))
```

Now all three tests pass on the old code. Fix the bug and the new test fails. It has turned an observation into a requirement. A **test oracle** is what tells you which answer to expect. Here the parking terms supply the answer.

I ran three versions of the test suite. Only the last one protects the driver at 15 minutes.

| Minute tests | Original `<` | Patch `<=` |
| --- | --- | --- |
| Just 14 and 16 | Pass | Pass |
| Also expect a fee at 15 | Pass | Fail |
| Also expect free at 15 | Fail | Pass |

Each run covered both branches. The final row is a useful check of the minute function. It still skips the caller that threw away the extra second.

## What I would ask the agent to do

Give the agent the rule and the clock’s unit before it sees the proposed patch. Ask it to write the three expected results. Review them yourself. Then let it trace the caller.

```text
Keep the same three clock readings and the
same assertions for every version. Show the
argument that reaches the pricing function
on each run. Report which case fails and
where the two readings become identical.
Do not change the pricing rule.
```

This is a way to review one patch. For a comparison using actual agent outputs, see [the separate experiment on AI-written Kotlin tests](https://pachulski.dev/measured/004-ai-written-tests/). For a new failure after the repair, try [[agent-handoff|the handoff exercise]]. For the rest of the workflow, open [[review-a-coding-agent|the guide to reviewing a coding agent’s work]].

## How I checked it

I ran Kotlin 2.0.21 on Java 21 with JUnit 4.13.2. JaCoCo 0.8.12 measured only the minute function. In the download, `ViaMinutesTest` passes elapsed seconds to `viaMinutes` under each minute rule. `DirectSecondsTest` uses the same inputs and expectations with `isFreeAt`. Here are its three checks.

```kotlin
assertEquals(true, isFreeAt(899))
assertEquals(true, isFreeAt(900))
assertEquals(false, isFreeAt(901))
```

| Code under test | Failed input | Expected → observed |
| --- | --- | --- |
| Truncate and use `< 15` | 900 s | free → fee |
| Truncate and use `<= 15` | 901 s | fee → free |
| Compare seconds directly | None | 3 of 3 passed |

[Download the Kotlin, runner and recorded output](https://pachulski.dev/labs/agent-review/parking-proof.zip). Unzip it, open the `parking-proof` folder and run `python3 run.py` with Python 3.9 or later and Java 21. The first run downloads about 64 MiB from Maven Central. Six of the 15 JUnit runs should fail. The runner checks which assertion failed and exits successfully only if all outcomes match.

The browser exercise uses the same arithmetic in JavaScript. The download runs the Kotlin. Neither connects to a payment system or measures how often an AI agent makes this mistake.

## Check yourself

- Why did 14 and 16 cover both branches?::One comparison returned true and the other returned false. Those two values behave identically under both versions of the comparison.
- A free trial lasts through 24 hours. The server sends only completed days. Can the app distinguish exactly 24 hours from 24 hours and one second?::Both arrive as one day. Ask the server for the expiration instant or a decision it computed before discarding the time.
- The terms now say “all stays shorter than 16 minutes are free”. Which test changes?::Second 901 is now free. Pin the new cutoff with 959 free and 960 paid. The change in the written contract justifies changing the test.

## Sources

- [Kotlin integer division](https://kotlinlang.org/docs/numbers.html#integer-division)
- [JaCoCo coverage counters](https://www.jacoco.org/jacoco/trunk/doc/counters.html)
- [Barr and colleagues on the test oracle problem](https://discovery.ucl.ac.uk/id/eprint/1471263/)
- [A developer report about a coding agent changing failing tests](https://github.com/anthropics/claude-code/issues/780)
