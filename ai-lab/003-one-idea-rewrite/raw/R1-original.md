1. Score: 6/10. The core path is clear, but the building-block section is overloaded and a few spots stall a beginner.

2. Terms used before explained:
- "operand stack": puzzle 1 covered it; fine.
- "local slot"/"slots": first used in "copies the value in local slot 0"; "locals are numbered slots" is only explained a paragraph later.
- "precedence": used in the problem ("operator precedence") and never defined; most Kotlin devs know it.
- "opcode": defined inline, fine.
- "byte offsets": defined after the listing is already used.
- "type letter": defined, but "i for int, l for long, a for a reference" appears with no mention that the first letter is the type until that paragraph.
- "ldc2_w", "#7", "bipush", "sipush": never explained (the lesson defers "ldc2_w" to a later puzzle, but "#7" and the "//" comment are unexplained).
- "stack=2, locals=3": appears in the "edges" before the -v output is shown.
- "public static final": mentioned in passing, never explained.
- "stack's depth" ("counts twice towards the stack's depth"): depth is never defined.

3. Leaps:
- The tables and prose say the instructions "never name variables", yet `iload_0` names slot 0. The distinction (slot number, not name) arrives only later.
- "Local slot 2" is in the table before any explanation of why total lands in slot 2. It comes after the table, in the store paragraph.
- Why does `iload_2` follow `istore_2` straight away? A beginner will wonder why the compiler stores and reloads. It is never explained (no mention that this is unoptimised code).
- The opening paragraph says the Kotlin and Java versions give the same instructions, but only the Java class is shown. I had to trust it.
- "The compiler computed that depth by walking the same list you just walked": I did not compute the maximum depth of 2, so that is not obvious. Where does 2 come from?
- Long taking two slots and "counts twice towards the stack's depth": a sudden jump, with no reason why 8 bytes means two slots.
- "A number too large for two bytes ... can't travel inside the instruction": why not? The lesson defers this, but it leaves a gap.
- The jump from byte offsets to bipush/sipush is sudden and loosely connected to the core idea.
- Check question 3: puzzle 1 said a call gets a frame. I must infer that locals start empty, but that is only stated in the table ("empty").

4. Separate new ideas on the required path: about 11.
1) Instructions take inputs from the top of the stack and leave the result there.
2) Load (copy a local onto the stack).
3) Constants pushed (iconst).
4) Store (move the top into a local).
5) Locals are numbered slots, and parameters take the first slots.
6) The compiler turns precedence into instruction order.
7) Operand order for non-commutative operations (sub).
8) Byte offsets.
9) Instructions with extra bytes (bipush/sipush).
10) The type-letter prefix.
11) Long takes two slots and counts twice for depth.
Plus the "edges" (max stack/locals recorded in the class file) and the Kotlin ScoreKt naming, which add more. This is far too many for one puzzle. Ideas 8 to 11 are tangents to the core.

5. Core idea: each instruction takes its inputs from the top of a stack and leaves its result there, so the order of instructions is the order of the arithmetic.

6. Check yourself, answered blind:
- Q1 (visits - stars): `iload_0`, `iload_1`, `isub`. Very sure; the lesson says the first pushed is the left-hand side.
- Q2 (why no brackets): the order of the instructions already says which runs first. Very sure.
- Q3 (local slot 2 at the second call): nothing yet, because each call gets a fresh frame. Fairly sure (about 85 percent); this follows from puzzle 1's per-call frame, though the lesson never states that locals start empty.
