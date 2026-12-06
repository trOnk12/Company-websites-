**1. Score: 7/10.** The main idea is clear, and the sorting question (exact method, or does the object choose?) works well. The score drops because the required listing contains instructions and notation I can't read yet, and a few claims are stated without a reason.

**2. Terms used before they are explained**
- "receiver's class" appears in the takeaway and in the "Which code runs" table column. "Receiver" is only defined later, under "Every call uses the stack".
- "bootstrap method" appears in the takeaway. It is defined only in an optional Go deeper.
- "a super call" is in the table before the paragraph explaining it.
- "declared type" is the key phrase of the building block. It is never defined, though I could guess it.
- `new` (offset 6) and `dup` (offset 9) are in the required listing. They are explained only in a Go deeper.
- `pop` (offset 38) is also in the required listing and explained only in a Go deeper.
- `<init>` appears in the listing and is explained only in a Go deeper.
- `invokeinterface #25, 2`: the "2" is explained only in a Go deeper.
- `InvokeDynamic #0:getAsInt:(LCalls$Counter;)...` is in the listing. Nothing in the required path tells me how to read `#0` or the descriptor with `LCalls$Counter;` in it.
- `InterfaceMethod` versus `Method` in the comments is never contrasted.
- `Calls$Counter`: the `$` naming is not explained.
- The table says `invokespecial` is used "(in Kotlin) a private method". The listed program is Java, and the Java behaviour is only given in a Go deeper, so the table looks unrelated to the listing.

**3. Leaps**
- Why do `invokevirtual` and `invokeinterface` both exist? Both choose by the receiver's class. The lesson says the difference is the declared type and never says why the JVM needs two instructions. I had to accept it as a bare fact.
- `new`, `dup` and `invokespecial` at offsets 6-12 sit in the required listing without explanation. I couldn't see why the constructor call is `invokespecial`, or why the reference is copied. The lesson says "don't read it all yet", but the text that follows doesn't walk through those lines.
- The `...` gaps in the listing (offsets 20 to 30, and the lines 38 to 48) skip lines. The `aload 4` and `aload 5` lines appear without the stores that put values in those slots.
- The table says `invokedynamic` is "decided the first time it runs". I have no idea what that means until puzzle 9. The lesson defers it, which is fine, but it adds to the sense that one of the five instructions is not understood.
- "The compiler only sees the declared type, so the object is chosen at run time". I accept it, but it is asserted, not shown. How the JVM finds the subclass's `next()` is not touched, which I think is fine for this level.
- The analogy has two clerks. The text then says there are four non-dynamic kinds, so the mapping from analogy to the five instructions is loose.

**4. New ideas on the required path: about 8**
1. There are five invoke instructions.
2. One question sorts them: exact method, or the object chooses.
3. The compiler picks the instruction at compile time, from the declared type and the kind of method.
4. The receiver is pushed first, below the arguments.
5. `invokestatic` and `invokespecial` run exactly the named method.
6. `invokespecial` covers constructors, super calls and (in Kotlin) private methods.
7. `invokevirtual` versus `invokeinterface` depends on whether the declared type is a class or an interface. The same `add` can compile either way.
8. `invokedynamic` is for lambdas and is decided by a bootstrap method (details deferred).

I also meet, without explanation, `new`/`dup`/`pop`, `<init>`, and the invokeinterface count. That is more load than the "That's the whole idea" line suggests.

**5. Core idea**
The compiler picks one of five invoke instructions from what it can see (the kind of method and the declared type). Two run exactly the named method, two let the receiver's real class choose at run time, and one defers the decision.

**6. Check yourself, answered blind**
- Q1: I pick `invokevirtual` Counter.next, and Loud's `next()` runs. About 90% sure. The Quick check in the text gives it away almost word for word.
- Q2: I pick "`invokevirtual` would pick Loud's own `next()` again". About 85% sure. It follows from the `invokespecial` paragraph. The other two options are rejected by that same paragraph.
- Q3: I pick "It can't: through a class type it would be `invokevirtual`". About 85% sure. The "object happens to be an ArrayList" option tempts me slightly, but the all/al example answers it. The "method is private" option I can't fully rule out from required text alone, because the Go deeper on private interface methods is where `invokeinterface` and private are discussed.
