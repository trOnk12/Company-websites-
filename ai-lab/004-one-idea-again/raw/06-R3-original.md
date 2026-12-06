**1. Score: 7/10.** The main path (getstatic, #7, Fieldref, Class, NameAndType, Utf8, symbolic reference) is followable. The score drops because "The edges" sits outside Go deeper, so it is required. It piles three extra ideas onto an already full page.

**2. Terms used before they are explained**
- "constant pool" and "descriptor": both appear in the front-matter takeaway ("the class, the name, the descriptor") before the body defines them. This is minor.
- "Fieldref", "Class", "NameAndType": the listing shows them before the text says what they are. "Utf8" is only glossed after the listing. The `#8.#9` and `#11:#12` notation is never explained.
- "opcode": "the opcode plus two bytes holding one number". Nothing in puzzles 0-5 defined it.
- "magic number and the version": mentioned, never explained. Harmless.
- "The verbose option of javap": the `-v` flag only appears in "Run it yourself".
- "emits ldc_w": the learner has not met `ldc_w`.
- "stale-output problem of puzzle 0": I can't tell what it refers to from the summary of puzzle 0.
- "Module 3 … puzzle 11": a forward reference. It is fine because it is labelled as later.

**3. Leaps**
- "a field belongs to a class that might be compiled at another time". The example field `weight` is in the same class as `score`. The lesson later says "or even its own", but one sentence doesn't explain why the compiler can't know its own field's address.
- Method descriptor `(II)I` (#16/#17). Nothing in the shown code uses these entries. The takeaway says "Fields and methods are described there", but no method reference is shown, so the method half is asserted, not demonstrated.
- "In puzzle 5's big method the long 100000 was #7, and the next entry was #9". I only know puzzle 5 as "a number too big can't travel inside". I never saw a constant pool or a long constant there, so this recall is a leap.
- The compile-time-constant trap contradicts the headline claim ("never a memory address / looked up by name") with no warning. Inlining is new to me, and the page jumps straight into two classes, two listings and a before/after run. The reason it happens (the value is known at compile time) is only implied.
- `iconst_2` in `fixed` is fine (puzzle 1). Why 100000 needs `ldc` instead of `sipush` is implied by puzzle 5 and not restated.
- The analogy slip says "see entry 7" and then the front page lists the room and type. That matches Fieldref, but "the clerk looks up where the records room is today" is the only hint of run-time lookup.

**4. Separate new ideas on the required path: about 13**
1. `getstatic` reads a static field.
2. `ldc` pushes a constant.
3. Instruction length from offsets: opcode plus a 2-byte index.
4. The constant pool is a numbered table in the class file.
5. An instruction carries an index, not an address or text.
6. Entry chain: Fieldref to Class and NameAndType to Utf8.
7. Descriptors: I, J, L…; and the method form.
8. Symbolic reference, resolved by the JVM at run time.
9. Big numbers live in the pool (`ldc` has a 1-byte index; `ldc_w` has a 2-byte index).
10. Why a table: small instructions, and names stored once.
11. A long or double takes two entries.
12. The 65,534-entry limit.
13. Compile-time constants are copied into callers (the stale-constant trap).

Ideas 1-8 are the real core. 9-13 are extras, and 11-13 are "edges".

**5. Core idea:** An instruction never holds a name or a big value itself. It holds a small index into a table in the class file, which describes fields by text (class, name, type) for the JVM to find at run time.

**6. Check yourself, answered blind**
- Q1, rename `weight` to `factor`: I pick "The Utf8 entry that held weight now holds factor". About 90% sure. The instruction holds only an index, and the name is stored as text.
- Q2, why `getstatic` carries an index: I pick "Where the field will be in memory is only known while the program runs". About 90% sure. The "too long for two bytes" option is tempting, but the lesson's argument is about not knowing the address.
- Q3, Kotlin `const val` changes 10 to 20 without recompiling the app: I pick "10, copied into their own bytecode". About 80% sure. I rely on the Edges section. A learner who skimmed the Edges would likely pick "Whichever value the library's class file holds", which fits the headline claim better.

**Suggested fixes**
- Move the long/double and 65,534 limit bullets into Go deeper.
- Give the constant-inlining trap its own short step, or move it to Go deeper. If it stays required, add one sentence on why it happens before the listings.
- Define opcode, and gloss Fieldref/NameAndType before the listing.
- Either show a method reference or drop "methods" from the takeaway.
