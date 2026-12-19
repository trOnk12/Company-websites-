---
title: Property-based testing
short: Write a rule, let the library find the input that breaks it
summary: A test with hand-picked inputs checks only the cases you thought of. A bug that needs an input you didn't think of passes every one. This puzzle writes a rule instead and lets a library make up hundreds of inputs to check it on.
takeaway: A property is a rule that should hold for every input. The library generates hundreds of random inputs, checks the rule on each, and when one fails, looks for a simpler input that still fails. It finds the inputs you didn't think of, but it can only catch what the rule says: a rule the bug also obeys passes on the bug.
---

## The problem

The bug in `nextPreRelease()` from puzzle 0 needs a version where the same number appears twice, like `alpha.1.x.1`. Most people testing it would write `alpha.1` becomes `alpha.2`, and maybe `beta.9` becomes `beta.10`. Both pass. The bug hides in an input nobody wrote down.

That is the limit of an **example-based test**: one input you picked, one expected value. You only test the cases you already thought of, and bugs live in the ones you didn't.

## See it

```diagram property
```

## The building block

Property-based testing turns that around. Instead of examples, you write a **property**: a rule that should hold for *every* input. Then a library makes up the inputs.

In Kotlin the usual library is **kotest** (its kotest-property part). A **generator** makes random values of one kind: numbers, strings, or versions built from random parts. The function `checkAll` takes a generator and your rule, and checks the rule on each generated value, hundreds of them per run.

```kotlin
checkAll(versionGenerator) { v ->
    val next = v.nextPreRelease()
    (next > v) shouldBe true
}
```

Read it as: for every version `v` the generator makes, call `nextPreRelease()` on it, and check that the result is bigger. (The generator makes whole versions like `1.0.0-alpha.1.x.1`; the examples on this page show only the pre-release part, because that's where the bug is.) `versionGenerator` is a generator you write once, out of random words and numbers. `shouldBe` is kotest's way of writing `assertEquals`. The library defines `>` for versions: pieces are compared left to right, and the first piece that differs decides. So `alpha.2` is bigger than `alpha.1`, and `alpha.2.x.1` is bigger than `alpha.1.x.1` (the second piece decides).

When one input breaks the rule, the first failing input is usually large and messy. So the library does **shrinking**: it tries smaller and simpler versions of that input (drop a piece, halve a number) and keeps following smaller candidates that still fail. The candidates depend on the generator and the search has a limit. You get `a.0.b.0` instead of a random 30-character version, and the bug is easy to read.

The limit is the rule itself. The property above, "the next version is bigger", is true and useful, and it passes on the bug: `alpha.2.x.1` is bigger than `alpha.1.x.1`. This is the exact property an AI agent wrote in the experiment from puzzle 0, and it passed with the bug in place. A property only catches what it says. The rule that catches this bug is a sharper one: "only the last number changes, and it goes up by one". On `alpha.1.x.1` the second piece changed, so the rule fails. The diagram above checks this sharper rule; the code shows the weaker one the agent wrote.

```kotlin
checkAll(versionGenerator) { v ->
    val next = v.nextPreRelease()
    next shouldBe v.withLastNumberPlusOne()  // a helper you write from the spec
}
```

The helper is puzzle 0's "second, simpler program" oracle. It doesn't search for a value the way the buggy code does: it takes the last number piece by its position and adds one. Being short and written from the spec, it is easy to check by reading, and it doesn't share the bug.

That sharper rule doesn't come from reading the code. It comes from knowing what the function is for: the same oracle question as puzzle 0, asked about a rule instead of a single answer.

## The analogy

Instead of checking a lock with the three keys you own, you write down the rule "only my key opens it" and hand a machine a bag of thousands of random keys. If a wrong key opens it, the rule is broken: that's a failure. The machine then files that key down to a simpler shape that still opens the lock, so you can see what's wrong. But if your rule had been "the lock turns", a wrong key that turns it passes, and nothing is reported.

## Check yourself

- Your property is "the next version is bigger than the current one". The library checks it on 1,000 random versions. Does it find the repeated-number bug?::*No: the buggy result is still bigger, so every input passes||Yes: 1,000 inputs will surely include a repeated number >> It may well generate one, but the buggy output still obeys this rule. >> the-building-block||Yes: shrinking finds the bug even when the rule holds >> Shrinking starts only after an input fails the rule. >> s4::No, the rule doesn't catch it.
- Why does the library shrink a failing input?::*To show a simpler input that still fails||To make the test run faster on the next run >> Shrinking happens after a failure, to explain it, not to speed things up. >> s4||To check the rule on small numbers before large ones >> It starts from random inputs and shrinks only the one that failed. >> s3::A simpler input makes the same failure easier to investigate.
- Where should the rule "only the last number changes, by one" come from?::*From the spec or the docs, like an expected value||From what the code does on a few inputs >> A rule copied from the code's behaviour agrees with its bugs, like a copied expected value. >> the-building-block||From the generator's random inputs >> The generator makes inputs; you write the rule. >> s2::From an oracle, not the code.

## Sources

- [kotest: Property-based testing](https://kotest.io/docs/proptest/property-based-testing.html) ("something that should hold true for all inputs"; "hundreds or thousands of values are fed into the same test, and the values are (usually) randomly generated")
- [kotest: Shrinking](https://kotest.io/docs/proptest/property-test-shrinking.html) ("Shrinking is the mechanism through which a property-based testing framework can simplify failing cases in order to find out the minimal reproducible case")
- [Measured #004](/measured/004-ai-written-tests/) (the property the agent wrote, and why it passed on the bug)
