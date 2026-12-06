1. Preferred: Q.

Why Q is easier on a first read:
- Order. Q goes problem, picture, analogy, rule, trace. The clerk and spike come before the table, and Q ties them to puzzle 1's operand stack ("The spike is the operand stack... The drawers are the local variables"). P puts the analogy after the table, so the learner meets the trace with no mental model.
- Focus. Q's core section is the rule, the listing, the trace table and three short sections (brackets, where total lives, which side is which). P puts all of that in one long "building block" section. In the middle of it P adds a Java class with an unused second method (big) and a main, bipush/sipush offsets, type letters, long slots and a second listing. A beginner will not know which parts matter for the quiz.
- Pacing. Q stops after the core idea ("That's the whole idea") and moves the offsets, type letters and class-file metadata into collapsed "Go deeper" sections. Q also adds a quick check after the table ("after imul, is the 3 still on the stack?"). That check heads off the likeliest confusion, which is that the operands stay on the stack.
- The Java class in P is introduced with a sentence that is hard to parse: "The instructions are the same from the Kotlin function above (in class ScoreKt, as public static final) and from the method written in Java, shown here with a second method, big, used further down, and a main to run it". This blocks the reader's first contact with the listing.
- Q moves the Java source to "Run it yourself", where it is needed. Its Kotlin vs Java note ("the instructions for score are the same whether you write it in Kotlin or Java") sits in a collapsed section.

2. Scores for "a beginner can follow it without outside help":
- P: 5/10. The content is correct, but the amount of material and the order bury the one rule.
- Q: 8/10. One thing still needs help: the lesson never says what "slot" means before it uses it. The jump from "drawers" to "local slot 0" is only implied.

3. What each version loses or blurs:
- P loses nothing, but it blurs the quiz-relevant ideas among side topics. The three quiz questions use only the rule, operand order, precedence as order and fresh frames. The bipush/sipush, long and ldc2_w material is not needed for them.
- Q's risk is that the collapsed "Go deeper" sections may never be opened. Check what later puzzles assume:
  - The long-takes-two-slots idea.
  - The pointer "the next puzzle shows where it lives" for 100000 (the constant pool). That pointer sits in a collapsed section, so a learner who skips it reaches the next puzzle with no hook.
  - stack=2, locals=3 from javap -v. Q's Run-it-yourself no longer asks the learner to predict the stack and locals numbers that -v prints. P does ask for that prediction. This is a small loss of practice in Q.
- Quiz pointers: the feedback pointers (the-building-block, s2, s4, s5) still resolve in Q, because both versions keep a section named "The building block". In Q that section is shorter, so the pointer lands better. In P the pointer drops the learner into a long section.
- Q introduces "bytecode" and "opcode" only in the collapsed section and the one-line definition of bytecode. The quiz does not need "opcode", but later puzzles may use it. If they do, the definition is hidden by default.
- Neither version explains "slot" or why a long counts twice at the point of use in the main flow. P does it in the main flow but too densely.

4. One change for Q: define "local slot" in one sentence right where the table first uses it. For example: "Local variables sit in numbered slots (slot 0, slot 1...), like the numbered drawers; the parameters fill the first slots in order." Then put that line before the table in "The building block", so the clerk's "drawer 0" and the listing's "local slot 0" are clearly the same thing. Optionally also restore the "predict stack= and locals= before running -v" prompt in Run it yourself.
