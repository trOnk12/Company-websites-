**1. Preferred version: Q.**

- Q puts the analogy before the mechanism. The clerk's spike is tied straight to "the operand stack from puzzle 1" and the drawers to local variables. In P the analogy comes after the table, so it only recaps what the learner has already struggled through.
- Q states the one rule, then walks the table, then asks a yes/no check ("after `imul`, is the 3 still on the stack?"). That check catches the most likely misconception: values being copied rather than consumed.
- Q splits the main flow into three small subsections: "Where the brackets went", "Where total lives" and "Which side is which". Each one answers one quiz question. The "That's the whole idea" line then tells the learner they can stop.
- P's "The building block" section holds all of this at once:
  - the definitions of bytecode, opcode, byte offset and type letter;
  - the one rule, the table, precedence, stores, subtraction order and the two-slot long;
  - bipush and sipush, a hint at the constant pool, stack depth and the JIT remark.
  That is roughly 12 new ideas under one heading, against a "one new term per step" standard.
- P's opening of that section is also confusing. Its long sentence about "the same from the Kotlin function above… shown here with a second method, big, used further down, and a main" is followed by a Java listing the learner can't yet use. The learner has to hold the unused `big` and `main` in mind before reaching the actual bytecode.
- The optional material in Q sits under question-style titles such as "Why do the numbers on the left sometimes skip?". A beginner can skip it or open it when curious.

**2. Scores for "a beginner can follow it without outside help".** P: 5/10. Q: 8/10.

**3. What each version loses or blurs.**

Q loses or hides:
- The left-hand offset numbers appear in the main listing with no explanation. They are explained only in a collapsed section. Yet "Run it yourself" tells the learner to "predict the new offsets", and that is impossible without opening the collapsed section. This is the main gap.
- The statement that the Kotlin function and the Java method compile to the same instructions is collapsed. The main flow shows Kotlin, then bytecode "printed by javap", then a Java file. A Kotlin developer may wonder why the course switched languages, or may compile the Kotlin and see a `ScoreKt` class.
- The "Run it yourself" prediction no longer asks for the `-v` stack and locals numbers. Those numbers (stack=2, locals=3) now appear only in a collapsed section.
- "Opcode", "type letter", the two-slot long and the "next puzzle shows where it lives" teaser are all collapsed. If later puzzles use these ideas, a learner who skipped them will meet them cold.
- The listing drops the `static int score(int, int); Code:` header. This is minor.
- The quiz is not affected. All three questions are answered by the main flow.

P blurs:
- The quiz-relevant ideas (consume-and-push, order, fresh frames) are buried among offsets, long slots and the JIT note. The pointer ">> the-building-block" sends a confused learner back to the huge section.
- The point that locals live in numbered slots is clear, but the `lload_0` / two-slot long material interrupts it.
- P keeps everything visible, so a learner who reads it all misses nothing for later puzzles. The cost is that the core rule gets lost in the volume.

**4. One change to Q.** Add two short sentences in the main flow, directly under the bytecode listing, so nothing needed for the exercise sits behind a collapse. The first says the numbers on the left are positions in bytes. They count 0 to 7 here, and the first "Go deeper" explains why they sometimes skip. The second says the Kotlin `score` and this Java `score` compile to the same instructions, so the Java file below is only a convenient way to see them. Then reword "Run it yourself" to say "open the first 'Go deeper' before predicting offsets", or restore the stack and locals prediction. Together these keep Q's pacing and close the only places where the exercise relies on skippable text.
