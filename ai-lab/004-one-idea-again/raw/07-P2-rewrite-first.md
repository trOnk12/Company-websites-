1. Preferred: P.

Why P is easier on a first read:
- P puts the analogy before the code. It splits it into "exact clerk" and "the object chooses", which matches the opening question.
- P states one rule up front: the compiler picks the instruction from the method and the declared type. It tells the learner not to read the listing yet.
- P then walks the listing one call at a time under short headings: "Every call uses the stack", "Exact, or chosen by the object", "Class type or interface type". Each step is a small chunk with one idea.
- It places the quick check (a method takes c: Counter and you pass a Loud) right after the interface/class explanation. That is the same question as quiz item 1.
- It moves the three-instruction constructor, the receiver in slot 0, the stack-slot count, pop, bootstrap methods and the Kotlin/private/default-method cases into collapsed "Go deeper" sections. The main path stays short.
- It rephrases the invokedynamic table cell as "decided the first time it runs (puzzle 9)", which is simpler.

Why Q is harder:
- Q dumps the whole listing, then one long paragraph on receivers, slot 0, getfield and a second listing.
- It then adds a table, and a paragraph that mixes constructor, new/dup, super and `invokespecial`.
- Its final paragraph packs `invokevirtual` and `invokeinterface`, the declared-type difference, the slot count "2" and `pop` into one block. A learner who is still absorbing constant-pool names and descriptors will lose the thread.
- Q says "asking the questions in the diagram" but the lesson text never states those questions. The learner depends on a diagram they may not connect to the table.
- "The edges" is a visible section with private-method, nestmate, DefaultImpls and JEP 181 details. That is noise for this learner and sits in the main flow.
- The analogy comes late. It is a five-slip analogy whose "passport service" and "department" lines are strained.

2. Scores: P 8/10, Q 5/10.

3. What each loses or blurs:
- P loses little. Some quiz-relevant material is now optional and collapsed, but the quiz only needs it indirectly:
  - Check item 2 (super.next() must be `invokespecial`) is covered in the main body of P, in the paragraph on `invokespecial`.
  - Item 1 and item 3 are covered by the main-body "Class type or interface type" section and its quick check.
- The collapsed constructor explanation (new, dup, `invokespecial`) could be skipped, yet `<init>` and `invokespecial` appear in the main listing and the table. A learner who skips it sees dup and new unexplained. This is a small gap, and puzzle 5 already taught dup-style stack moves only loosely.
- The receiver-in-slot-0 and getfield explanation is collapsed. Puzzles 8 and 9 will rely on it (getter calls, lambda bodies), so a learner who skips it may arrive at them without it. Consider a one-line mention in the main text.
- Q keeps everything in view, but it blurs the key distinction by burying it in dense paragraphs. Q also never states the compiler's decision rule in words, so the "declared type vs actual object" idea (which items 1 and 3 test) has less emphasis.
- Both versions keep the same sources, quiz and takeaway, and both refer forward correctly to puzzles 8 and 9.
- Minor issue in both versions: the quiz pointer `>> s3` / `>> s6` targets diagram steps, which I cannot see. Neither version checks this.

4. Single change to improve P: put one line in the main flow, right after the table, that names the three decision questions explicitly. For example: "Is there a receiver? If not, `invokestatic`. Is it a constructor, a super call or a private call? Then `invokespecial`. Otherwise look at the declared type: a class is `invokevirtual`, an interface is `invokeinterface`." This gives the learner a decision procedure to apply before the quiz, and makes the quiz answers derivable rather than memorized. Optionally add one sentence to the "Every call uses the stack" section saying the receiver arrives in local slot 0, with a pointer to the Go deeper section.
