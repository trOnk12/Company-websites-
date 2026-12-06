1. Score: 7/10. The core path is followable, but a few gaps would make a beginner stumble.

2. Terms used before they are explained:
- "bytecode": it is bolded and defined in "The building block", but "The compiled instructions" in "The problem" already referred to it. Minor.
- "local slot": used in "Follow the call score(3, 4)" ("visits in local slot 0"). The analogy has "numbered drawers", but "slot" is never tied to "drawer" until later. Puzzle 1 said "local variables", not slots.
- "javap" is used as known (puzzle 0), fine.
- "precedence": "The JVM doesn't know about precedence" and the Check yourself text ("the compiler turned the precedence into the order"). The lesson gives "multiply before add" earlier, but never says that is what "precedence" means.
- "constant": "push the constant 2". This is understandable.
- "load" / "store": introduced in the analogy, but the instruction names `iload`, `istore`, `iconst` are never decoded. I had to guess what the "i" means (the type letter is only explained in Go deeper).
- "LIFO" and "top of the stack": "top" is used heavily, but the lesson never says that stack means last-in-first-out. Puzzle 1 may have covered it.
- "frame discarded" in the `ireturn` row is used without comment (puzzle 1 covered frames).

3. Leaps:
- "The compiled instructions have no brackets... no variable names": I can't see why this is a problem until I know there is a stack.
- The `imul` row: it says "remove two values" but not which two. It follows from "top two" in the analogy, but the table never states it.
- After `istore_2`, local 2 holds 10 and the stack is empty, then `iload_2` copies it back. Why store and then reload? A beginner may ask why the compiler doesn't just return directly. The lesson doesn't say (the unoptimised code simply mirrors the source).
- "total, the first local you declare, gets slot 2": the reason is that parameters come first, and this is stated. But where does slot 0 get "visits" at call time? It says "already in the drawers", which is fine.
- "visits - stars compiles to iload_0, iload_1, isub: the JVM subtracts the top value from the one below it": the order consequence follows from LIFO, but the lesson doesn't connect "pushed first sits deeper" to why the deeper value is the left-hand side. That is a convention, stated without a reason.
- The `(visits + stars) * 2` sequence is given without a table, so I have to trace it myself to believe it.
- Check question 3 asks about slot 2 "when the second call starts". The pointer is to puzzle 1's frames. The lesson itself never says "each call gets fresh locals" in this puzzle.

4. New ideas on the required path (8):
1. Instructions never name their operands; they use the stack top.
2. Loads copy a local onto the stack.
3. Constants are pushed (`iconst`).
4. Arithmetic pops two values and pushes one result.
5. Stores pop the top into a local slot.
6. Locals are numbered slots; parameters take the first ones, then declared variables.
7. Precedence/brackets become instruction order.
8. Operand order for non-commutative operations (pushed first = left-hand side).
Also the instruction-name conventions (`iload_0` style) are implicit, which adds a quiet ninth.

5. Core idea: every instruction takes its inputs from the top of the operand stack and leaves its result there, so the order of the instructions is the order of the arithmetic.

6. Check yourself answers:
- Q1 (visits - stars): pick `iload_0`, `iload_1`, `isub`. About 90% sure. The lesson says the first value pushed is the left-hand side.
- Q2 (why no brackets): pick "The order of the instructions already says which operation runs first". About 95% sure.
- Q3 (slot 2 at second call start): pick "Nothing yet, until its own istore_2 runs". About 75% sure. It relies on puzzle 1's idea of a fresh frame per call, which I'm only half sure it covered. The alternative "10, left over" feels tempting if I think of slots as shared drawers.

Notes: the clerk analogy is good, and the table plus quick check after `imul` helps. The Go deeper sections are properly optional. The main risk is the unexplained instruction naming and the unstated "top two".
