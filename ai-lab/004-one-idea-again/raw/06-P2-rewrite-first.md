1. Preferred: P. Reasons:
- The core idea comes first. P puts the analogy right after "See it" and before the code. It gives the one rule ("an instruction carries only an entry number") before the javap listing, so the learner reads the listing already knowing what #7 means.
- Each step is small. P has separate sections: "Following #7" (with a table), "Why a name and not an address", "Where the big number went". Each one introduces one idea. Q packs the offsets, the constant pool definition, Fieldref, Class, Utf8, NameAndType, descriptors (I, J, L...;), method descriptors, symbolic reference, ldc/ldc_w and the "why a table" argument into two dense paragraphs.
- The #7 to #8/#9 to #10-#12 chain is a table in P. In Q it is one run-on paragraph.
- P moves the heavy extras into collapsed "Go deeper" sections: more descriptor letters, byte offsets, two-slot longs, the 65,534 limit, and the const trap. Q's "The edges" bullets sit in the main flow, and the const trap bullet carries a code block and a javap listing in the middle of the lesson.
- P adds a quick check right after #7 (rename weight to factor: does #7 change?). That tests understanding before the optional material.

2. Scores (beginner can follow without outside help): P 8, Q 5.

3. What each loses or blurs:
- P:
  - The quiz has only three questions, and the Kotlin const val question now lives in a Go deeper flashcard rather than the quiz. A learner who skips the collapsed sections never meets the "constants are copied into the caller" idea. That idea matters for later puzzles on linking and recompilation, so it is a real loss for a skipper.
  - The three-byte `getstatic` offsets arithmetic is also collapsed. Puzzle 5 taught offsets, so this is a good reinforcement that a skipper misses.
  - The first-pass lesson uses only I as a descriptor. The `(II)I` method descriptor appears only in a Go deeper section. This is probably fine, but later invoke instructions will need it. The next puzzles should reintroduce descriptors.
  - The Go deeper intro says "The first Go deeper section shows the other letters". That wording is fine, but the main text should not rely on the learner opening it.
- Q:
  - Nothing is lost, but a lot is blurred. A first-time reader must absorb about eight new terms in two paragraphs. That breaks the "one new term per step" rule from the learner's earlier puzzles.
  - The pool listing includes `...` and #16/#17 before the learner knows why. This distracts from following #7.
  - The analogy comes after the tangent-heavy edges section, so it is no help when it is most needed.
  - "Module 3" and "puzzle 11" are mentioned together, which is mildly confusing.
  - The run-it-yourself order is muddled. The const trap is introduced first, and the main task, finding getstatic, comes last.
  - Q's quiz is better aligned with the const trap content, since the const val question is a real quiz item.

4. One change to P: promote the "constants get copied into the caller" idea to a short visible note in the main flow, two or three sentences, with no code block, after "Where the big number went". The note would end with a pointer such as "Go deeper shows what goes wrong". Then restore the const val question as a fourth quiz item (as in Q) instead of a hidden flashcard. This keeps P's easy first read and removes the risk that the idea is skipped.

Memory: nothing used. No new memory-worthy items beyond what the caller already has.
