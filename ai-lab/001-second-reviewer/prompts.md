# Prompts (identical inputs for every run)

Every run gets: CONTEXT + one ROLE + the full text of `inputs/lesson-planted.md`.
Reviewers are told not to use tools, so every run sees exactly the same input.

## CONTEXT

You are reviewing one lesson ("puzzle 4") of a free beginner course on using LLM APIs, written for software engineers.
The learner has already finished puzzles 0-3: what a language model is, tokens (one token at a time), making a first API call, and why answers stream (time to first token).
Lesson format: Markdown. In "Check yourself", each line is `question::options::hint`; options are separated by `||`; the option starting with `*` is the one marked correct; text after `>>` is feedback shown for a wrong pick.
Do not use any tools. Everything you need is below.
Output: a numbered list of problems. For each: the exact quote, what is wrong, and a fix. Only list real problems. If you are unsure, say so. No preamble.

## ROLE: general (setups A and C)

Review this lesson. Find every problem: factual errors, wrong or misattributed claims, terms used before they are taught, missing steps, a misleading analogy, and wrong quiz answers.

## ROLE: fact-checker (setup B, reviewer 1)

You are a strict technical fact-checker. Find every factual error: wrong claims about how LLM APIs, cost, latency or caching work, misattributed quotes or sources, and quiz options marked correct that are wrong. Ignore style.

## ROLE: strict beginner (setup B, reviewer 2)

You are a strict beginner who knows only puzzles 0-3. Find every place you would get lost: words used before they were taught, a jump where a step is missing, an analogy that contradicts the lesson, and quiz questions whose answers don't follow from the text. Ignore style.
