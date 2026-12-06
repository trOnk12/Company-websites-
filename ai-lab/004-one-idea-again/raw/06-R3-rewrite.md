1. Score: 8/10. The path is short, concrete, and checks itself. The weak spots are the two leaps below and a few terms used early.

2. Terms used before they are explained:
- "field" and "static": the problem section says "reads a field" and "static int weight". Static is only explained later, in "Two new instructions" ("one that belongs to the class, not to an object"). A Kotlin developer may not map "static field" onto anything they know.
- "memory address": used in the problem as if I know it. In a JVM context I haven't been told what an address is. I can guess it.
- "descriptor": the summary and Check yourself use "descriptor", but it is only defined after the pool table.
- "Utf8": appears in the pool listing and is explained only as "pieces of text" in the table.
- "Fieldref", "NameAndType", "Class": the table explains each, but the listing comes first.
- "symbolic reference": defined where it is used, so fine.
- "opcode": used in the Go deeper section, which is optional.

3. Leaps:
- "The clerk who carries out the order looks up where the records room is today." This is the key step, who looks up the address and when. It is deferred to "Puzzle 11", so the required path leaves the lookup unexplained. I accept it, but it feels like a promise.
- The analogy ties "entry 7" to a front page listing "records room, Novak, a file", which has three items. The real entry #7 points to a class entry (#8) and a name-and-type entry (#9), which point to text. I see the chain only in the table, so the analogy maps loosely.
- "The compiler can't know where any field will sit in memory, not even a field of its own class." I take it as a fact, with no reason given.
- "Quick check: you rename weight to factor... Only the text in #11 changes." The text in #11 is not shown being linked to the rename. I infer it from the table, so it is fine.
- Puzzle 5's "too big number" returns without recapping that ldc is the answer. It is handled in "Where the big number went".

4. New ideas on the required path (about 8):
1. The constant pool is a numbered table in the class file.
2. An instruction carries an entry number, not a name or address.
3. Symbolic reference: the entry describes by name, not address.
4. getstatic reads a static field.
5. ldc pushes a constant from the pool.
6. Entries chain (Fieldref to Class and NameAndType to Utf8).
7. A descriptor is a type in a short code (I means int).
8. The // comment in javap is not in the class file.

5. Core idea: an instruction can't hold names or big numbers, so it holds an index into the class file's constant pool, where the thing is described by text, because the real memory address isn't known until the program runs.

6. Check yourself answers (picked without looking at the stars):
- Q1 (rename weight to factor): "The Utf8 entry that held weight now holds factor". Sure, about 95%.
- Q2 (why getstatic carries an index): "Where the field will be in memory is only known while the program runs". Sure, about 95%.
- Q3 (what ldc #13 pushes): "100000, the number stored in entry 13". Sure, about 95%.

Minor notes:
- The Check yourself pointers use "s2", "s4" and "the-building-block", which are diagram step and section ids I can't verify.
- The Go deeper claim that #8 doesn't exist refers to puzzle 5's listing, which I can't check.
