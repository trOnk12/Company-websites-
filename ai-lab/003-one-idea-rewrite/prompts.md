# Prompts (identical inputs for every run)

Two versions of JVM course puzzle 5 carry the same content, quiz and sources. Reviewers see neither the version names nor which one is live.

## CONTEXT (every run)

You are reviewing puzzle 5 of a free beginner course on how the JVM runs code. The learner is a Kotlin developer who has built simple apps but knows nothing about JVM internals. They have finished puzzles 0-4, which taught: a class file holds compiled instructions and javap prints them (puzzle 0); one call to a method gets a stack frame holding its local variables and an operand stack, and a tiny helper ran `iload_0`, `iconst_1`, `iadd`, `ireturn` (puzzle 1); a reference is a value through which code reaches an object (puzzle 2); objects nothing can reach are collected by the garbage collector (puzzle 3); two threads updating one counter can lose an update (puzzle 4).
Lesson format: Markdown. "```diagram operand-stack```" is filled in from a separate diagram file you are not given; ignore it. Sections titled "Go deeper: …" are optional and shown collapsed. In "Check yourself", each line is `question::options::hint`; options are separated by `||`; the option starting with `*` is marked correct; after a wrong option, the first `>>` is feedback and the second `>>` is a pointer to a diagram step or section. The page shows options in a shuffled order.
Do not use any tools other than the one Read call you were told to make.

## TASK: strict beginner (setup R, one lesson per run)

Read the lesson as the learner described above, in order, knowing only what puzzles 0-4 taught. Report:
1. Score 1-10: "a beginner can follow the required path (everything except Go deeper sections) without outside help".
2. Every term used before it is explained (quote it, say where), or "none".
3. Every leap: a place where you couldn't see why the next step follows.
4. How many separate new ideas the required path asks you to hold. List them.
5. The puzzle's single core idea, in one sentence of your own.
6. Answer the three "Check yourself" questions WITHOUT looking at which option is starred: give your pick and how sure you are.
Under 700 words. No preamble.

## TASK: blind comparison (setup P)

The file holds two versions of the same lesson, LESSON P and LESSON Q. Judge them as the learner described above.
1. Which one would this learner follow more easily on a first read, and why? Answer P or Q, then give the reasons.
2. Score each 1-10 for "a beginner can follow it without outside help".
3. Does either version lose or blur anything the learner needs for the quiz or for the next puzzles? Be specific.
4. One change that would most improve the version you preferred.
Under 600 words. No preamble.
