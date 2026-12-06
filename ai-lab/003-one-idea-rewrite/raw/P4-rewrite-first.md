1. Preferred: P. Reasons:
- P builds the idea in the order a newcomer needs it. It gives the problem, then the diagram, then the clerk analogy, then one rule, then the Java listing, then the trace table. The analogy comes before the instructions, so "load", "store" and "drawer 0" already mean something when the learner reaches `iload_0`. In Q the analogy sits near the end, after the listing and table, so it explains the idea after the learner has already had to decode it.
- P puts the rule in its own short paragraph. In Q the rule is bold inside a dense paragraph that also narrates the first instructions.
- P's trace table is introduced with "Follow the call score(3, 4) one line at a time" and the slot setup. It is followed straight away by a yes/no check ("is the 3 still on the stack?"). Q's table appears after the prose has already narrated half of it, so the learner reads the same thing twice.
- P breaks the side topics into short headed subsections: "Where the brackets went", "Where total lives" and "Which side is which". Q runs them together as unlabelled paragraphs. Each of P's headings matches a quiz question, so the learner can find the part they need.
- P moves the byte-offset, `bipush`/`sipush`, type-letter, `long` and `ldc2_w` material into collapsed "Go deeper" sections. That is four or five new ideas a first-time reader does not need. Q puts all of it inline before the analogy and quiz. That makes the main path long, and the learner meets `opcode`, `byte offset`, `type letter`, `slot` and `bipush` before they have the core rule settled.
- P's Java file is in "Run it yourself", where it is used. Q puts it in the middle of the explanation. Q also puts the class name `ScoreKt` and "public static final" in the middle of the building block. That is noise at this point.

2. Scores:
- P: 8/10.
- Q: 5/10.

3. What each version loses or blurs:
- P:
  - The `javap` listing in P shows only the bare instruction lines. It has no `static int score(int, int); Code:` header. That is a small gap, but it matches what the learner sees when they run the command.
  - "Go deeper" sections are collapsed and optional. A learner who skips them still has everything the three quiz questions need. The `long` and two-slot detail is not tested, so skipping it is fine. P does keep a pointer to it ("the next puzzle shows where it lives" about the large constant). That pointer sits in a collapsed section, so a learner who never opens it may not see it. The next puzzle about the constant pool may then feel less connected. This is a minor loss.
  - The `stack=2, locals=3` fact is also collapsed. Later puzzles that read `javap -v` may lean on it. The "Run it yourself" step does tell the learner to run `-v`, but it no longer asks them to predict the stack and locals numbers.
- Q:
  - Q blurs the one thing the quiz tests. The subtraction ordering rule (the value pushed first is the left side) is a plain paragraph between the store explanation and the byte-offset detail. It carries no heading and no check. Question 1 of the quiz tests it directly.
  - Q's quiz hint for question 1 points to step s2 and for "the-building-block" section. That section in Q is a very large block, so the pointer is vague.
  - The slot-2 question (question 3) depends on the idea that each call has a fresh frame. Q only says this by pointing back to puzzle 1, as does P. Neither version restates it. P at least has the "Where total lives" heading to anchor slot 2.
  - Q keeps a useful prediction prompt that P dropped: "write down ... the stack and locals numbers -v will print". That is a real strength of Q.
  - Q has no collapsed sections at all. Everything optional is mixed with the required material, so the learner cannot tell what matters for the quiz.

4. One change that would most improve P: add a one-line reminder at the start of the trace section, or in the check line, that every call gets its own fresh frame, so slot 2 starts empty each time (this is what question 3 tests, and the table only shows one call). Also restore Q's prediction prompt ("predict the stack and locals numbers -v prints") in "Run it yourself". If only one change is allowed, make it the frame reminder, because it closes the one gap between the table and a quiz question.
