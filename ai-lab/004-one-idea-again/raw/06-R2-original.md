1. Score: 7/10. The main path (getstatic, #7, Fieldref, Class, NameAndType, Utf8, descriptor) is followable. "The edges" is not collapsed, so it counts as required, and it is dense. It adds the long/double gap, the 65,534 limit, and the constant-copy trap with a two-listing run.

2. Terms used before they are explained:
- "constant pool", "descriptor": used in the front-matter takeaway and summary, then defined in "The building block". Minor.
- "static int weight" and "static int score" appear in the "The problem" code. "static" is only explained later ("one that belongs to the class, not to an object"). For a Kotlin developer, "static" has no direct Kotlin equivalent.
- "a magic number and the version": never explained. Harmless, but unexplained.
- "imul": never introduced. I guessed it means "int multiply" from iadd.
- "the verbose option of javap": mentioned without the flag. -v only appears at "Run it yourself".
- "stale-output problem of puzzle 0": puzzle 0 taught that javap prints compiled instructions, not "stale output", so I don't recognise this.
- "static final" in the edges: Java-only wording for a Kotlin reader. The "const val" mention helps.
- "ldc_w": named without explaining the "_w", though the sentence does say it carries a two-byte index.

3. Leaps:
- "The Problem" says a field belongs to a class "compiled at another time", but weight is in Score itself. Later the lesson says "or even its own" field address is unknown. I couldn't see why the compiler can't know the layout of its own class. The reason (the JVM decides memory layout at run time) is never stated.
- "The JVM looks the name up while the program runs": how it looks it up is deferred to puzzle 11. Acceptable, but it leaves the key mechanism as a black box.
- Pool numbering: the listing jumps from #13 to "..." to #16 and #17. I wondered whether entries are missing. Unexplained.
- Puzzle 5's long was "#7 ... next #9". I can't check this against what I learned, and it reads as a gap in the numbering.
- The constant trap: nothing says why `fixed` gets a copied 2 while `live` gets a lookup. The rule is that the field is final and constant. I had to infer it from the Java code, and a reader unsure what `final` does would be lost.
- The sentence "the compiler can't know where another class's field... will sit" is used as a reason for symbolic references. It does not say that the JVM, not the compiler, picks the layout.
- "Recompile every class that uses a constant": the run shows this, but why the constant lives in Score's bytecode is only implied.

4. New ideas on the required path (about 10):
1. The constant pool is a numbered table in the class file.
2. getstatic reads a static field via an index.
3. ldc pushes a constant via an index.
4. Entry chaining: Fieldref points to Class and NameAndType, which point to Utf8.
5. Descriptors (I, J, L...;, and the method form (II)I).
6. Symbolic reference versus memory address.
7. ldc's one-byte index versus ldc_w's two-byte index.
8. A long or double takes two pool entries.
9. The 65,534-entry limit.
10. Constants (static final, const val) are copied into the caller and go stale unless recompiled.
Also imul and the instruction-length arithmetic from the offsets.

5. Core idea: An instruction carries only a number that points into a table in the class file, and that table describes fields by name and type text (and stores big numbers), because no address exists until the program runs.

6. Check yourself (I could see the markup, but I reasoned each one from the lesson first):
- Q1: the Utf8 entry that held weight now holds factor. About 90% sure. The field is described by name text in the pool, and the instruction's index stays the same.
- Q2: where the field will be in memory is only known while the program runs. About 90% sure.
- Q3: 10, copied into their own bytecode. About 75% sure. It depends on the "constant copied into the caller" edge, and I'd have been unsure if I had skimmed that section.
