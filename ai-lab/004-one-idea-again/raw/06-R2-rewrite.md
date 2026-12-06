1. Score: 8/10. Clear, short, and the analogy helps. The problems are a few undefined or unbridged items, listed below.

2. Terms used before they are explained:
- "operand stack" and "javap -v": fine, they were taught earlier.
- "Utf8" appears in the pool listing, and only the table row ("pieces of text") glosses it. It is not defined where it first shows up.
- "Fieldref", "NameAndType" and "Class" are glossed only in the table that follows the listing. The listing comes first.
- "static" is explained in the sentence after the listing (one that belongs to the class). It is used in the code before that.
- "descriptor" is defined after it has appeared in the pool listing as "weight:I". The "I" there is explained a few lines later.
- "symbolic reference" is defined right where it is introduced, so that is fine.
- "magic number" (Go deeper only) is never explained. It is optional, so this is minor.
- "Ljava/lang/String;" in Go deeper is explained in place.
- "javap verbose option": the command is only shown at the end, in "Run it yourself". The lesson says "The verbose option of javap prints the pool" without naming the flag until then.

3. Leaps:
- The diagram is not visible to me, and "Follow #7 the way the diagram does" depends on it. The table does cover the content.
- "The JVM looks the name up while the program runs. Puzzle 11 shows when and how." This is a deferral. I accept it, but it leaves open how a text name becomes a real address.
- "Fieldref #8.#9": it is not explained why the notation is a dot and what it means (class #8, name-and-type #9). The table says it in words, but the dotted form is unexplained.
- The "Quick check" says only the text in #11 changes. That only follows if I accept that #9 and #7 point at #11 by number. This is fair, but it is a mild leap, since I haven't yet been told that entries point at other entries until the table.
- "ldc #13 ... Entry #13 holds the number 100000 itself." It is not said why puzzle 5's sipush could not carry it but a table entry can. The reason (the table entry has room for four bytes) is implied rather than stated.
- Why does #7 jump to #13 with #8 to #12 in between? It is not a problem, but it is unexplained.
- The analogy "see entry 7 ... front page of the folder" is fine.

4. New ideas on the required path (about 7):
1) Constant pool: a numbered table in the class file.
2) Instructions carry an entry number (index), not a name or address.
3) getstatic (read a static field) and ldc (push a constant), two new instructions.
4) Entries point to other entries (Fieldref to Class and NameAndType to Utf8).
5) Descriptor (I = int).
6) Symbolic reference (name, not address) and why: compiled separately, so no addresses are known.
7) Big numbers live in the pool itself (Integer #13).
Also the entry kinds (Fieldref, Class, NameAndType, Utf8), which add to the load.

5. Core idea: an instruction can't carry a name or a big value, so it carries a number that points into a table in the class file, and that table describes fields by text, not by address.

6. Check yourself:
- Q1 (rename weight to factor): the Utf8 entry that held weight now holds factor. About 90% sure.
- Q2 (why index, not address): where the field will be in memory is only known while the program runs. About 95% sure.
- Q3 (what ldc #13 pushes): 100000, the number stored in entry 13. About 95% sure.

Minor note: the order of the options in the page is shuffled, so I can't tell whether the >> pointers "s2", "s4" and "the-building-block" are mixed. "s2" and "s4" look like diagram step ids and the others are section slugs, so the pointer style is inconsistent.
