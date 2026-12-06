1. Preferred: Q.

Why Q is easier on a first read:
- Q gives the learner one sorting question up front ("exact, or chosen by the object?"), then the analogy, then the code. P opens with the code and a five-row table, then adds the analogy last.
- Q's analogy has two slips. P's has five, which is five things to hold at once. Q's two-slip version maps straight onto the two groups in the table.
- Q tells the learner not to read the whole listing yet and then walks it one call at a time. P puts everything in a few dense paragraphs. The worst is the `invokevirtual`/`invokeinterface` paragraph, which also covers the count "2", `pop`, and the `al.add` offset.
- Q puts the receiver-in-slot-0 detail, the constructor's `new`/`dup` steps, bootstrap methods, and the private/Kotlin/default-method cases in collapsed Go deeper sections. P puts all of them in the main flow. P's "edges" list alone brings in JEP 181, `Greet$DefaultImpls`, and Kotlin property reads. That is a lot for someone who has only just learned the constant pool.
- Q ties each explanation to an offset ("At offset 2", "at offset 33"). P mostly doesn't.

2. Scores for "a beginner can follow it without outside help":
- P: 5/10
- Q: 8/10

3. What each version loses or blurs.

Q:
- The `new`/`dup`/`invokespecial` pattern and the `<init>` name are collapsed. The next puzzles will probably show constructors again, and a learner who skips that section will meet `dup` cold. Q's main text still mentions the constructor as an `invokespecial` example, but the mechanics are optional.
- Receiver-in-slot-0 is collapsed, but it links to puzzle 1 (frames) and puzzle 8 (`getfield`). It is worth a one-line mention in the main text.
- The `invokedynamic` row says only "decided the first time it runs (puzzle 9)". The takeaway line says "bootstrap method", but the main text never defines it. That definition is in a Go deeper section. A learner could reach the quiz or puzzle 9 without it.
- The "private method" row-note (Kotlin `invokespecial`, javac `invokevirtual`) is also collapsed. This matters if a later puzzle shows Kotlin bytecode.
- The Quick check inside the lesson repeats quiz question 1. That is good for learning, but it may hand over the answer.
- All three quiz questions are answerable from Q's main text. Question 2 (why `super.next()` can't be `invokevirtual`) is answered by the `invokespecial` paragraph.

P:
- Nothing is lost, but a lot is blurred. The key rule ("the declared type picks the instruction, the object picks the code") is buried and never stated as one sentence. The learner must infer it from the table, the diagram, and the long paragraph.
- Quiz-critical points are scattered: the `super` call explanation sits inside the constructor paragraph, and the declared-type rule sits in the `invokevirtual` paragraph.
- The analogy comes after the code, so it is less useful for first-read understanding.

4. One change that would most improve Q: move the bootstrap-method definition ("a method the JVM runs the first time this instruction executes, to decide what it will do from then on") out of Go deeper and into one sentence in the main table row or just below it. The takeaway and quiz-adjacent text use the term, and puzzle 9 depends on it. Optionally add a one-line note in the main flow that `new`/`dup`/`invokespecial` is how every constructor call looks.
