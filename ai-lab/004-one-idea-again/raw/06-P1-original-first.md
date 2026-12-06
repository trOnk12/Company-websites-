1. Preferred: Q.

Why Q is easier on a first read:
- It uses the order problem, then picture, then analogy, then one rule, then javap listing, then pool. The analogy comes before the table, so #7 already means "entry number" when the learner sees it.
- It gives one new idea at a time. Core: Fieldref, then Class and NameAndType, then Utf8. Descriptors, ldc_w, two-slot longs, the 65,534 limit and constant inlining are all in collapsed Go deepers.
- The #7 to #8/#9 to #10-12 chain is a small table. In P it is a dense paragraph that also introduces descriptors, J, L...;, and method descriptors, which is several new terms in a row. Q gives descriptor one letter (I) and defers the rest.
- Q has an in-line yes/no check ("rename weight to factor: does #7 change?"). It states "That's the whole idea" before the optional material.
- Q's ldc check question fits what was just taught. P's third question (Kotlin const val) is about material that sits in a long "edges" section.

Why P is harder:
- It front-loads the edge cases (two-entry longs, size limit, constant inlining with a two-column javap listing) into the main flow, so the main idea gets buried.
- "ldc_w", "u2" style detail and "a poor choice" appear before the learner has the core idea fixed.

2. Scores:
- P: 6/10. The content is correct, but there are too many terms at once, and the Run-it section mixes two experiments.
- Q: 8/10. A learner who is unsure of the chain may still want a short sentence on why an entry points to other entries (Fieldref to Class/NameAndType to Utf8).

3. What each loses or blurs:
- Q: the quiz does not test the constant-inlining trap, since that question moved into a flashcard. Learners who skip the collapsed sections never meet it. If later puzzles (for example linking or recompilation) rely on it, they will not have it. Q also puts descriptors (L...;, method form) in a collapsed section, so a later puzzle that shows invokevirtual with (II)I or Ljava/lang/String; may find the learner has not seen it. The "why a table" reasons and the 1-byte vs 2-byte index offsets are optional in Q. The offset arithmetic reinforces puzzle 5's offsets, so it is a small loss. Q's Run-it step drops the instruction to follow #7 through the pool by hand only if it is skipped, but it keeps it.
- P: nothing is lost, but the core can blur. The learner may not separate "index" from "value" or from "address" because so much surrounds it. P's third quiz question depends on a trap whose offered facts are in a long section.
- Both: the diagram is not seen by me, so I cannot judge it. Both state "Module 3 / puzzle 11" forward references. A beginner will not know what that lookup is, but both only name it.

4. One change for Q: move the descriptor basics (I, J, L...; and the method form (II)I) out of the collapsed Go deeper and into the main flow as a short three-line box right after the table. Later puzzles on method calls will assume them, and the learner currently can skip them. Keep the rest as it is. A second smaller fix: add one line to the collapsed constant-trap section's flashcard (or a fourth Check question) so the inlining trap is tested, not just offered.
