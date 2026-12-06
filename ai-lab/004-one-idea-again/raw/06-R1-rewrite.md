1. Score: 8/10. The path is short and mostly well signposted. The weak spots are the leaps in item 3.

2. Terms used before they are explained:
- "descriptor": the table row for #9 says "name and type", and the descriptor is only defined after the pool listing ("The I is a descriptor"). The "The problem" section never uses it.
- "Utf8": it first appears in the pool listing and is explained only in the table ("pieces of text").
- "Fieldref", "Class" and "NameAndType": they appear in the listing and the table gives each a one-line gloss. That is enough, but they arrive all at once.
- "symbolic reference": it is defined right where it appears, so it is fine.
- "opcode": "the opcode plus two bytes" is in Go deeper only, so it is not required.
- "javap -v / verbose": the lesson says "the verbose option" without showing the flag until "Run it yourself".
- "static field": explained inline.
- "ldc": explained.
- "Utf8 entry" in Check yourself question 1 relies on the table.

3. Leaps:
- The analogy has no front-page entry that points to other entries, so it doesn't match the real chain #7 to #8/#9 to #10-#12. The "see entry 7: records room, Novak, a file" analogy doesn't show an entry pointing to other entries. I couldn't see why the pool needs three hops (Fieldref, then Class and NameAndType, then Utf8) instead of one entry holding "Score.weight:I".
- "Entry #7 ... Class is #8 ... Utf8 in #10" comes with no explanation of why a Class entry points to a separate text entry. This is only partly answered by the Go deeper line "a name used in twenty places is stored once", and that section is optional.
- "The compiler can't know where any field will sit in memory, not even a field of its own class." I accept it, but "Puzzle 11 shows when and how" leaves who looks up the name, and when, unexplained for now.
- The diagram is not given, so "Follow #7 the way the diagram does" can't be checked. The table does cover the content.
- "Does #7 change? No... Only the text in #11 changes." The check says #7 doesn't change, but the learner never saw why #7 is separate from the text.
- "javap adds the // text": it is stated, but it is not obvious how javap gets it. The lesson says "you are about to see where it gets it", which is answered by the following listing.
- `ldc` #13 "just pushes it". Puzzle 5's sipush limit is tied back clearly, but the lesson doesn't say why `ldc` is used here while earlier puzzles used `bipush`/`sipush` for small numbers. The size cutoff is implied but not stated.
- The pool entry numbers (#7, #13) start at 7 with no explanation of what #1 to #6 are.

4. New ideas on the required path, about 7:
1. An instruction can't hold a name or an address.
2. The constant pool is a numbered table in the class file.
3. An instruction carries an index into it.
4. `getstatic` and `ldc`: two new instructions.
5. Entries are chained (Fieldref, Class, NameAndType, Utf8).
6. A descriptor is a type in a short code (I).
7. A symbolic reference is a name looked up at run time, because the address isn't known when compiling.
(The big-number path via `ldc` is an eighth if counted separately.)

5. Core idea: an instruction that needs a name or a big value carries only an index into the class file's constant pool, where the thing is described by text and never by a memory address.

6. Check yourself (answered before looking at the stars):
- Q1, rename weight to factor: I pick "The Utf8 entry that held weight now holds factor". Sure, about 90%.
- Q2, why an index and not an address: I pick "Where the field will be in memory is only known while the program runs". Sure, about 90%.
- Q3, what `ldc` #13 pushes: I pick "100000, the number stored in entry 13". Sure, about 95%.

Other notes:
- Wrong-answer pointers use section ids (s2, s4, the-building-block). The Q1 pointers "s2" and "s4" don't match the section-name style of Q2 and Q3, so they may point to the wrong place.
- The lesson says "Puzzle 11" for the lookup. A learner may wonder about puzzles 6 to 10.
- In "Run it yourself", the `javap -v` flag is first shown there, after the required path leans on its output.
