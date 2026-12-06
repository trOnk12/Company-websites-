1. Score: 7/10. The core path is followable. The Fieldref chain and the "edges" section are where a beginner would stall.

2. Terms used before they are explained:
- "constant pool" and "descriptor" appear in the takeaway and summary, before the building block defines them. The takeaway is arguably a preview.
- "magic number" ("right after a magic number and the version") is never explained.
- "opcode" ("the opcode plus two bytes") is never defined.
- "imul" is new and unexplained. I guessed it from iadd.
- "the verbose option of javap" is mentioned, but the flag (-v) only appears under "Run it yourself".
- "NameAndType" is only glossed as "pairs a name with a descriptor".
- "the stale-output problem of puzzle 0" is not something puzzles 0-5 listed for me.
- "puzzle 5's big method... the long 100000 was #7" refers to a listing I wasn't given. I only know a big number can't travel inside an instruction.
- "Module 3 ... puzzle 11" is a forward reference. It is harmless.

3. Leaps:
- The pool notation "#8.#9" and "#11:#12" is never explained. I had to guess that it means "made of entries 8 and 9" and "name is 11, type is 12".
- The problem says the compiler can't know the address, even of Score's own field. That claim comes with no reason beyond "compiled on its own". Why an address can't be fixed at compile time is stated, not shown.
- The constant-copying trap contradicts the page's main idea. The page says the compiler only names things, then says it copies a constant's value. The missing step is that the compiler knows a constant's value but not a field's address. That is never said.
- The trap example uses two different classes both called Score. It also switches to iconst_2 without saying why a 2 needs no pool entry.
- "65,534 usable entries" doesn't follow from "count stored in two bytes". The count-plus-one detail is only in the Sources, and longs taking two entries is a separate matter.
- "javap adds it... you are about to see where it gets it" works, but the diagram sits before any of the listings it explains, so I can't judge it.
- The takeaway says "fields and methods", but no method reference (invokestatic and the like) is ever shown. Only the descriptor for score's own signature appears.
- "6 and 15" for the recompile run: I can follow it, but only if I have grasped "looked up by name when it runs".

4. Separate new ideas on the required path: about 12.
1. The constant pool is a numbered table in the class file.
2. An instruction carries an index into it.
3. getstatic.
4. ldc.
5. Instruction length from offsets: getstatic is 3 bytes, ldc is 2.
6. The javap // comment is not in the file.
7. A Fieldref is built from a Class entry and a NameAndType entry, which point to Utf8 text.
8. Descriptors: I, J, L...;, and the method form (II)I.
9. A symbolic reference, and why not an address.
10. ldc has a one-byte index, and ldc_w a two-byte one.
11. A long or double takes two entries.
12. The 65,534 entry limit.
13. Constants are copied into the caller, so you must recompile.
Ideas 10-13 sit in "The edges" but are not marked optional.

5. Core idea: an instruction can't hold a name or a big number, so it holds an index into a table in the class file. Fields there are described by text (class, name, type), and the JVM finds the real field at run time.

6. Check yourself, answered blind. The page shuffles the options, so I'm describing each pick by its content.
- Q1, renaming weight to factor: the Utf8 entry that held "weight" now holds "factor". About 90% sure. The other options (a memory address, or names removed) contradict what the page said.
- Q2, why getstatic carries an index: the field's location in memory is only known when the program runs. About 90% sure.
- Q3, Kotlin const val changed from 10 to 20, app not recompiled: the app uses 10, copied into its own bytecode. About 75% sure. I'm choosing it because of the "fixed prints 6, live prints 15" demonstration. Without "The edges" I would have picked "looks it up", so this question rests on the most demanding part of the page.

Nit: Q1's feedback pointers are "s2" and "s4", while the other questions point to "the-building-block". I can't tell whether those are valid steps.
