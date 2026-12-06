# Prompts (identical inputs for every run)

Each run got one file and was told: "Read the file with one Read call, then do exactly what it asks. Return only your report." Lesson files had no version names: the strict-beginner files were called x, y and z, and the pairs showed only P and Q.

## Puzzle 6: strict beginner (one lesson per run)

```text
You are reviewing puzzle 6 of a free beginner course on how the JVM runs code. The learner is a Kotlin developer who has built simple apps but knows nothing about JVM internals. They have finished puzzles 0-5, which taught: a class file holds compiled instructions and javap prints them (puzzle 0); one call to a method gets a stack frame holding its local variables and an operand stack, and a tiny helper ran `iload_0`, `iconst_1`, `iadd`, `ireturn` (puzzle 1); a reference is a value through which code reaches an object (puzzle 2); objects nothing can reach are collected by the garbage collector (puzzle 3); two threads updating one counter can lose an update (puzzle 4); every instruction takes its inputs from the top of the operand stack and leaves its result there, loads copy a local variable slot onto the stack and stores move the top back into a slot, the i in iload means int and a means reference, the numbers on the left of a javap listing are byte offsets, and bipush/sipush carry a small number inside the instruction while a number too large can't travel inside it (puzzle 5).
Lesson format: Markdown. "```diagram constant-pool```" is filled in from a separate diagram file you are not given; ignore it. Sections titled "Go deeper: …" are optional and shown collapsed. Inside a Go deeper section, a bullet written `question::answer` is a flashcard the learner can open. In "Check yourself", each line is `question::options::hint`; options are separated by `||`; the option starting with `*` is marked correct; after a wrong option, the first `>>` is feedback and the second `>>` is a pointer to a diagram step or section. The page shows options in a shuffled order.
Do not use any tools other than the one Read call you were told to make.

Read the lesson as the learner described above, in order, knowing only what puzzles 0-5 taught. Report:
1. Score 1-10: "a beginner can follow the required path (everything except Go deeper sections) without outside help".
2. Every term used before it is explained (quote it, say where), or "none".
3. Every leap: a place where you couldn't see why the next step follows.
4. How many separate new ideas the required path asks you to hold. List them.
5. The puzzle's single core idea, in one sentence of your own.
6. Answer the three "Check yourself" questions WITHOUT looking at which option is starred: give your pick and how sure you are.
Under 700 words. No preamble.
=== LESSON ===
(then the whole lesson: inputs/06-original.md, 06-rewrite.md or 06-v2.md)
```

## Puzzle 6: blind pair

```text
The file holds two versions of the same lesson, LESSON P and LESSON Q. Judge them as the learner described above.
1. Which one would this learner follow more easily on a first read, and why? Answer P or Q, then give the reasons.
2. Score each 1-10 for "a beginner can follow it without outside help".
3. Does either version lose or blur anything the learner needs for the quiz or for the next puzzles? Be specific.
4. One change that would most improve the version you preferred.
Under 600 words. No preamble.
=== LESSON P ===
(one version)
=== LESSON Q ===
(the other; the original came first in P1, the rewrite in P2)
```

## Puzzle 7: strict beginner (one lesson per run)

```text
You are reviewing puzzle 7 of a free beginner course on how the JVM runs code. The learner is a Kotlin developer who has built simple apps but knows nothing about JVM internals. They have finished puzzles 0-6, which taught: a class file holds compiled instructions and javap prints them (puzzle 0); one call to a method gets a stack frame holding its local variables and an operand stack, and a tiny helper ran `iload_0`, `iconst_1`, `iadd`, `ireturn` (puzzle 1); a reference is a value through which code reaches an object (puzzle 2); objects nothing can reach are collected by the garbage collector (puzzle 3); two threads updating one counter can lose an update (puzzle 4); every instruction takes its inputs from the top of the operand stack and leaves its result there, loads copy a local variable slot onto the stack and stores move the top back into a slot, the i in iload means int and a means reference, the numbers on the left of a javap listing are byte offsets, and bipush/sipush carry a small number inside the instruction while a number too large can't travel inside it (puzzle 5); an instruction that needs a name or a big number carries only an entry number into the constant pool, a numbered table in the class file; a Fieldref entry points to a Class entry and a NameAndType entry, which point to Utf8 text entries; a descriptor writes a type in a short code (I int, J long, Lpkg/Name; a reference, (II)I a method taking two ints and returning an int); fields and methods are named by symbolic references, never by memory address, and the JVM looks them up while the program runs; getstatic reads a static field and ldc pushes a constant from the pool (puzzle 6).
Lesson format: Markdown. "```diagram invoke-kinds```" is filled in from a separate diagram file you are not given; ignore it. Sections titled "Go deeper: …" are optional and shown collapsed. Inside a Go deeper section, a bullet written `question::answer` is a flashcard the learner can open. In "Check yourself", each line is `question::options::hint`; options are separated by `||`; the option starting with `*` is marked correct; after a wrong option, the first `>>` is feedback and the second `>>` is a pointer to a diagram step or section. The page shows options in a shuffled order.
Do not use any tools other than the one Read call you were told to make.

Read the lesson as the learner described above, in order, knowing only what puzzles 0-6 taught. Report:
1. Score 1-10: "a beginner can follow the required path (everything except Go deeper sections) without outside help".
2. Every term used before it is explained (quote it, say where), or "none".
3. Every leap: a place where you couldn't see why the next step follows.
4. How many separate new ideas the required path asks you to hold. List them.
5. The puzzle's single core idea, in one sentence of your own.
6. Answer the three "Check yourself" questions WITHOUT looking at which option is starred: give your pick and how sure you are.
Under 700 words. No preamble.
=== LESSON ===
(then the whole lesson: inputs/07-original.md, 07-rewrite.md or 07-v2.md)
```

## Puzzle 7: blind pair

```text
The file holds two versions of the same lesson, LESSON P and LESSON Q. Judge them as the learner described above.
1. Which one would this learner follow more easily on a first read, and why? Answer P or Q, then give the reasons.
2. Score each 1-10 for "a beginner can follow it without outside help".
3. Does either version lose or blur anything the learner needs for the quiz or for the next puzzles? Be specific.
4. One change that would most improve the version you preferred.
Under 600 words. No preamble.
=== LESSON P ===
(one version)
=== LESSON Q ===
(the other; the original came first in P1, the rewrite in P2)
```

