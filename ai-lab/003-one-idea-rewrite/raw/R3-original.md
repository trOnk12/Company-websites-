1. Score: 6/10. The core path (rule, trace table, clerk analogy) is clear. The middle of the page piles on side topics.

2. Terms used before they are explained:
- "operand stack": the intro says "predict what the operand stack holds", and puzzle 1 only used it in passing. No definition here, though "top on the right" and the rule later cover it.
- "local slot" / "slots": first used in "copies the value in local slot 0". "locals are numbered slots" comes only after the table.
- "opcode": defined in the first sentence of the building block, which is fine.
- "mnemonic" appears only in the Sources section.
- "javap -v" and "stack=2, locals=3": the output isn't shown, and "-v" is used before the Run it yourself section.
- "ldc2_w #7" in the `big` listing: not explained. "the next puzzle shows where it lives" defers it.
- "static final" and "ScoreKt" in the Kotlin note: not explained, though that is minor.
- "precedence": assumed known.
- "depth", as in "counts twice towards the stack's depth": not defined.
- "LIFO" appears in Sources only.
- "SDKMAN!", "kotlinc" and "JDK" are fine, since they are explained.

3. Leaps:
- The opening says "the compiled instructions contain no brackets..." and then asks how the JVM knows to multiply first. The answer only arrives after the table ("the compiler has already turned the precedence into an order"). That is fine, but nothing says the compiler decides.
- "The instructions are the same from the Kotlin function above (in class ScoreKt, as public static final) and from the method written in Java". This sentence is tangled. The bytecode shown is for the Java version, and the claim that Kotlin gives identical bytecode is asserted without evidence.
- `iconst_2` and later `bipush` / `sipush` appear without saying why there are different instructions for constants. The page does explain that a constant needs extra bytes.
- "the first local you declare gets slot 2": slot numbering for parameters is stated, but the link to the table's "Local slot 2" column is brief.
- `iload_2` right after `istore_2`: why does it reload? The page doesn't say it is just `return total`, though a reader can guess.
- "javap's offsets jump when an instruction has extra bytes": the offsets in the second listing go 0, 1, 3, 4, so I can follow this, but `sipush` jumping from 1 to 4 relies on counting 3 bytes (opcode plus 2). I had to work that out myself.
- A long "needs two slots" and "counts twice towards the stack's depth". The listing shows `lload_0` then a constant, but the offsets and `stack=` value aren't shown, so I can't check it.
- "The compiler computed that depth by walking the same list you just walked." This is vague.
- The Run it yourself prompt asks me to predict the `-v` numbers (stack and locals), including the new offsets. I could guess stack=2 and locals=3 but wasn't taught how to derive them from the trace except "max stack depth seen".

4. New ideas on the required path: about 12.
(1) the rule that an instruction takes its inputs from the top of the stack and leaves its result there; (2) bytecode and opcode (a byte); (3) load; (4) store; (5) locals as numbered slots, names not kept; (6) parameters take the first slots; (7) the compiler turns precedence into order; (8) operand order for subtraction; (9) byte offsets and instructions with extra bytes (`bipush`, `sipush`); (10) type letters; (11) long uses two slots and counts twice for depth; (12) the class file records stack and locals sizes. Plus Kotlin top-level functions becoming a `ScoreKt` class, and the note that a runtime may translate to machine code. That is too many for one puzzle. Items 9 to 12 are side topics and could be moved to Go deeper.

5. Core idea: the JVM does arithmetic by pushing values onto a stack and having each instruction pop its inputs and push its result, so the instruction order is the order of the calculation.

6. Check yourself answers (made before looking at the stars):
- Q1, `visits - stars`: pick `iload_0`, `iload_1`, `isub`. About 95% sure, since the hint and the page text both say the first pushed value is the left-hand side.
- Q2, why no brackets are needed: pick "The order of the instructions already says which operation runs first". About 95% sure.
- Q3, local slot 2 when the second call starts: pick "Nothing yet, until its own `istore_2` runs". About 85% sure. Puzzle 1 said each call gets a frame, which supports it. I'm a little unsure whether "nothing" really means empty or an undefined value.

Wording issues also worth fixing: the `Go deeper` sections are not marked in this lesson, so there is no collapsed material at all. The Q1 wrong-answer pointer "the-building-block" and Q2's pointer use a section name where others use a diagram step (s2, s4, s5), which is inconsistent. The line "Some instructions carry a few more bytes after the opcode, such as a small number" comes before any example and is easy to skip.
