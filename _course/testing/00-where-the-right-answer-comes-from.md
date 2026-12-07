---
title: Where a test's right answer comes from
short: A test is only as right as its expected value
summary: A test compares what the code gives with what it should give. The second half has to come from somewhere. If it comes from the code itself, the test can't find a bug in it.
takeaway: Every test compares the code's output with an expected value, and the expected value has to come from an oracle that isn't the code under test: a spec, the docs, a person who knows the rule. Copy the expected value from what the code does today and the test passes on every bug the code already has, then fails on the fix.
---

## The problem

A small Kotlin library handles version numbers like `1.0.0-alpha.1`. The three numbers before the dash are the version itself. The part after the dash is the pre-release part: a few pieces separated by dots, each one a word (`alpha`, `x`, `a`) or a number. Here, `alpha.1` is two pieces, a word and a number.

The library's function `nextPreRelease()` should add one to the **last** number in the pre-release part: `alpha.1` becomes `alpha.2`, and `alpha.1.x.1` should become `alpha.1.x.2`. It has a bug. When the same number appears twice, it adds one to the first one instead, and `alpha.1.x.1` comes out as `alpha.2.x.1`.

An AI agent was asked to write tests for this library, all of which must pass. Every test it wrote passes, and two of them protect the bug: one says the pre-release `a.1.b.1` must become `a.2.b.1`, the other says `1.1` must become `2.1`. In both, the first number went up instead of the last. How can a passing test be wrong?

## See it

```diagram oracle
```

## The building block

A useful test does two things: it runs the code on an input, and it compares the output with an **expected value**, the answer the code should give. If they differ, the test fails. (Puzzle 2 shows tests that compare against a rule instead of one value; the question of where the right answer comes from stays the same.)

The test runs the code itself. The expected value has to come from somewhere else. Whatever tells you the right answer is called the **oracle** (testers say "test oracle"). For a function that adds one to a version's last number, good oracles are:

- a **spec**: a written description of what the code must do. Version numbers have one, called Semantic Versioning;
- the library's own documentation, which says the function increments the last number;
- a person who knows the rule, or a second, simpler program that does the same job.

The code under test is not an oracle for itself. If you run `nextPreRelease()` on `alpha.1.x.1`, see `alpha.2.x.1`, and paste that into the test, the test now says "the code does what the code does". It passes today. It will pass as long as nobody touches the code. (The same agent also wrote a broader check, "the next version is bigger"; puzzle 2 shows why that one passed too.) And when someone replaces `indexOf` (which finds the *first* matching number) with `indexOfLast` (the *last* one), the test turns red and reports the fix as a break. That is a **locked-in bug**: a bug a test asserts as correct.

This is why the agent's instruction mattered. "The tests must pass on the current code" can only be met one way when the code is wrong: copy what the code does. The agent's only oracle was the code. In the experiment this course comes from, agents given the spec and a place to report disagreements wrote the correct test instead.

You can't always avoid using the code's current output. When you inherit code with no spec, a test that records today's behaviour still warns you when something changes. Just know what it is: a record, not a check that the behaviour is right. Name it that way, so the next reader doesn't trust it as one.

## The analogy

A teacher who writes the answer key by copying one student's test paper. Every answer that student got wrong is now marked right, and the student who gets it right is marked wrong.

## Check yourself

- You write a test by running `nextPreRelease()` on `alpha.1.x.1`, copying its output, and asserting it. Then someone fixes the bug. What happens to your test?::*It fails, even though the code is now right||It keeps passing, because tests only check that the code runs >> A test compares the output with an expected value; a changed output fails it. >> s1||It fails, which proves the fix was wrong >> The expected value was copied from the buggy code, so a failure only shows the output changed. >> s3::It fails on the fix.
- Why isn't the code under test a good oracle for itself?::*An expected value copied from it matches its bugs||It runs too slowly to compute expected values >> Speed has nothing to do with it; the problem is where the answer came from. >> the-building-block||Its output changes on every run >> The output was the same every run; that's exactly why the copied test passes. >> s3::It agrees with its own bugs.
- An agent is told "write tests that pass" and has only the code to read. Which change most helps it find the bug?::*Give it the spec and a place to report tests the code fails||Tell it to write twice as many tests >> More tests copied from the same code lock in more of the same behaviour. >> the-building-block||Tell it to make sure every line runs at least once >> Running a line isn't checking its answer; the buggy line runs either way. >> s3::Give it a second oracle.

## Sources

- [Wikipedia: Test oracle](https://en.wikipedia.org/wiki/Test_oracle) ("a test oracle (or just oracle) is a provider of information that describes correct output based on the input of a test case"; "Determining the correct output for a given input ... is known as the oracle problem")
- [Semantic Versioning 2.0.0](https://semver.org/) (the spec for version numbers and their pre-release part)
- [Measured #004: Your AI writes tests for the code, not for what the code should do](/measured/004-ai-written-tests/) (the experiment, the agent's test, and the prompt that fixed it)
