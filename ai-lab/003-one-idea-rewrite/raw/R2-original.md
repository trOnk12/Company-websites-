1. Score: 6/10. The core path is clear, but the building-block section is overloaded.

2. Terms used before explained:
- "operand stack": puzzle 1 introduced it, but "top of the stack" and "pushes" are never defined. I inferred them.
- "local slot": "copies the value in local slot 0 (visits)". Puzzle 1 mentioned locals, but "slot" and its numbering are only explained later ("locals are numbered slots").
- "bytecode" and "opcode": defined on the spot, which is fine.
- "static final", "public static" and "ScoreKt" appear in a parenthesis before the Java code. I don't know what they mean.
- "stack=2, locals=3" and "javap's verbose option": no explanation of what -v is until the later command list.
- "machine instructions": explained inline.
- "type letter": explained, but "i for int, l for long, a for a reference" arrives mid-paragraph.
- "ldc2_w #7", "bipush" and "sipush": shown with no explanation of "#7" or the "//" comment. The text says the next puzzle covers it.
- "depth": "the long counts twice towards the stack's depth" uses "depth" without defining it.

3. Leaps:
- The first paragraph under "The building block" is very hard to parse. It says the instructions are the same from the Kotlin function and from the Java method, "shown here with a second method, big, used further down, and a main to run it". I didn't know why I was reading Java in a Kotlin course, or why big and main were there.
- "So the compiler has already turned the precedence into an order" is a big step. It's only convincing because the table was just shown.
- The table has an "empty" local slot 2. The text never says why slot 2 is the one used. That comes two paragraphs later ("the first local you declare gets slot 2").
- For "A long ... needs two slots: a method that takes one long uses local slots 0 and 1", I saw no reason for two slots. It is just stated.
- After `lload_0`, the stack shows a long counting twice. This is stated but not shown.
- "When javap shows a jump in the offsets, an instruction carried extra bytes": this follows from the example, but the bipush 100 example is cramped in a two-column code block.
- In "The edges", "The compiler computed that depth by walking the same list you just walked" is asserted without a demonstration.

4. New ideas on the required path: about 11.
- bytecode and opcode
- instructions take inputs from the top of the stack and leave the result there
- load, store and constant push
- local slots are numbered, and names are not kept
- parameters take the first slots, so locals start after them
- the compiler turns precedence into order
- operand order matters for subtraction (first pushed is the left side)
- byte offsets
- instructions of different lengths (bipush, sipush)
- type letters
- a long takes two slots and counts double for stack depth

   "The edges" adds three more: max stack and locals recorded in the class file, the JIT-style note, and Kotlin top-level functions becoming ScoreKt. That makes about 14.

5. Core idea: instructions don't name their inputs, they work on the top of a stack, so the order of the instructions is the order of the arithmetic, and loads and stores move values between the locals and the stack.

6. Check yourself:
- Q1, visits - stars: I pick `iload_0, iload_1, isub`, about 90% sure. The text states the order rule directly.
- Q2, no brackets needed: I pick "The order of the instructions already says which operation runs first", about 95% sure.
- Q3, local slot 2 at the start of the second call: I pick "Nothing yet, until its own istore_2 runs", about 80% sure. Puzzle 1 covered a fresh frame per call, but this puzzle never repeats it. The "10, left over" option is tempting if I forget that.

Main fixes I would suggest:
- Split the long-type, byte-offset and "edges" material into "Go deeper" sections.
- Remove the Java and ScoreKt detour, or explain it in one plain sentence.
- Define "slot" and "top of the stack" up front.
