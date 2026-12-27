---
title: Mutation testing
short: Break the code on purpose and see if a test notices
summary: A test can run a line and never check what it did. This puzzle shows how to find those tests: break the code on purpose, one small change at a time, and see whether any test fails.
takeaway: Mutation testing makes many small broken copies of your code, mutants, and runs your tests on each. A mutant a test fails on is killed; one every test passes on survived and shows a change your tests would miss. It measures whether your tests notice the code changing, not whether the expected values were right, so a test that locks in a bug kills mutants too.
---

## The problem

The previous puzzle showed a test can pass and still be wrong, because its expected value came from the code. There's an older, simpler problem underneath: a test can pass and check nothing at all.

The usual measure of a test suite (all of a project's tests together) is **coverage**: the share of your code's lines that ran at least once during the tests. 95% coverage sounds safe. But a line counts as covered the moment it runs. Puzzle 0 said a useful test compares the output with an expected value. Tests that skip the compare step are common: they call `nextPreRelease()` to see that nothing crashes and never look at the result. Such a test covers every line of the function and would pass with any bug in it. Coverage tells you which lines ran, not whether any test checked what they did.

Try [Still Green](https://pachulski.dev/labs/still-green/#search). In this simulation you can break a search button while both tests pass. Then switch roles and choose a test that catches the change.

## See it

```diagram mutation
```

## The building block

Mutation testing answers a sharper question: if this line were wrong, would any test fail? It finds out by making the line wrong.

A tool, here PIT (the usual one for Kotlin and Java), makes a **mutant**: a copy of your code with one small change. It turns `+ 1` into `- 1`, `>` into `>=`, `true` into `false`, or deletes a call. Then it runs your tests against the mutant.

- If at least one test fails, the mutant is **killed**: your tests noticed the change.
- If tests reach the changed line and still pass, the mutant **survived**: none of those tests detected the change. PIT reports an uncovered changed line separately as “No coverage”.

PIT does this for every place it knows how to change, often hundreds of mutants. The share it killed is your **mutation score**. A survivor points at an exact line and an exact change your tests miss, which is more useful than a coverage percentage: you can read it and write the missing check.

Here is one real mutant from the version library. The line in `nextPreRelease()` that adds one to the number does it with `+ 1`. PIT turned it into `- 1`. Now the pre-release `1.1` (two number pieces, both 1) comes out as `0.1`. Any test that checks the result for `1.1` fails on it, so the mutant is killed.

Two limits, each with its reason:

- Some mutants can't be killed. An **equivalent mutant** behaves exactly like the original, so no test can tell them apart. Separate two kinds of survivor here. If the changed result is never used by the code at all, the mutant is equivalent: nothing to fix. If the result is used but no test checks it, that's a missing check: write the test. Read a survivor before deciding which it is.
- It can't tell you the expected values are right. A mutant is a *change*. In the experiment from the previous puzzle, the test that killed the `- 1` mutant was one of the agent's two locked-in tests: the one asserting that `1.1` becomes `2.1` (the bug: both numbers are 1, so the first one goes up; the right answer is `1.2`). On the mutant the output is `0.1`, the test fails, and the mutant counts as killed. A test that locks in a bug kills mutants as well as a correct test does. Mutation score measures whether your tests notice the code changing, not whether the code was right to begin with.

## The analogy

A fire drill. You set off the alarm on purpose to check people react. It tells you who doesn't react. It can't tell you whether the exits on the map are the right ones.

## Check yourself

- A test calls a function and never checks the result. PIT changes `+ 1` to `- 1` in that function. What happens?::*The mutant survives: no test fails, so the change goes unnoticed||The mutant is killed, because the line ran during the test >> Running a line is coverage; killing needs a test to fail on the change. >> s3||PIT reports an error, because the test has no expected value >> PIT only looks at whether tests pass or fail on the mutant. >> s2::It survives.
- Why is a high mutation score not proof the code is right?::*A test with a wrong expected value still fails when the output changes||PIT only changes lines that no test runs at all >> PIT changes covered lines too; that's where it's most useful. >> the-building-block||Killed mutants are the changes that the tests missed >> Killed means a test noticed; survivors are the missed ones. >> s3::It measures noticing change, not being right.
- PIT reports one changed line as having no coverage and another mutant as survived. What should you change in the tests?::*Run the first line and add checks that can detect the second change||Add checks for both without changing which lines run >> The first change stays untested until a test reaches its line. >> the-building-block||Run more lines and both changes will be caught >> The second line already runs. It needs a test that can detect the change. >> s4::Reach the code first. Then check the behavior it produces.

## Sources

- [PIT: Basic concepts](https://pitest.org/quickstart/basic_concepts/) (mutants "contain a mutation (or fault) which should make them behave differently"; "Killed means a test caught the mutation successfully"; "Survived means the mutation was not detected"; equivalent mutations behave "in exactly the same way as the original")
- [PIT home page](https://pitest.org/) ("Traditional test coverage ... measures only which code is executed by your tests. It does not check that your tests are actually able to detect faults")
- [Measured #004](/measured/004-ai-written-tests/) (the real mutant, and the test that locked in the bug and killed it)
