1. Score: 7/10. The path is mostly followable, but several places stumble a beginner.

2. Terms used before they are explained:
- "receiver": used in the intro table and analogy ("the receiver's class"), but only defined later under "Every call uses the stack". Actually it is defined at "The object a method is called on is its receiver", which comes before the table. The earlier uses are in the takeaway/summary, not in the body.
- "declared type": used in "The problem" and "The building block" ("the declared type you call through"). Never defined, though it is explained by example later.
- "overrides" / "subclass": assumed known. Fine for a Kotlin developer.
- "super call": in the table before the explanation below it.
- "bootstrap method": in the takeaway and the table's "decided the first time it runs" before the Go deeper section. The Go deeper part is optional, so the required path only gets "decided the first time it runs (puzzle 9)".
- "<init>": appears in the listing at offset 12 before it is explained. The explanation is in a Go deeper section.
- "dup", "new", "pop", "astore": appear in the listing. They are not explained on the required path. dup and new are only explained in Go deeper.
- "InterfaceMethod" vs "Method" in the comments: not explained.
- "the 2 after #25" is explained only in Go deeper.
- "Kotlin private method": the table says "(in Kotlin) a private method". The reason is only in Go deeper.
- "lambda has no method name": asserted, not explained.

3. Leaps:
- The Check yourself question 3 asks about "the declared type is a class", but the required path never says what happens for a call through an interface type to a class that has no interface. It is answerable from the table.
- "Don't read it all yet" and then the listing has `...` gaps. I can't tell what is hidden, so I can't confirm the offsets.
- invokespecial "a constructor, a super call, and (in Kotlin) a private method": why those three go together is not given on the required path. The text only says constructors must run exactly that class's code.
- Why the compiler can't use invokevirtual for a lambda is asserted, and the answer is deferred to puzzle 9.
- The step from "the constant pool names exactly one method" (invokestatic) to "the same pool entry, but the JVM picks a different one at run time" (invokevirtual) is stated but not shown. The pool entry names Counter.next, yet Loud's version runs. I had to accept it.
- invokeinterface vs invokevirtual: the lesson says the difference is the declared type, but never says why the JVM needs two instructions. A reader may wonder whether the distinction changes behaviour.
- Check 1: the hint says "the receiver's class picks the code". The listing never shows an override actually running.
- The diagram is not available to me, so any step pointers (s3, s6) are unverifiable.

4. New ideas on the required path: about 8.
1) five invoke instructions; 2) exact vs object-chosen; 3) receiver pushed first, below the arguments; 4) invokestatic; 5) invokespecial (constructor, super, private); 6) invokevirtual vs invokeinterface chosen by declared type; 7) invokedynamic for lambdas; 8) the new/dup/invokespecial constructor pattern shows up in the listing without explanation. Also the extra term "declared type".

5. Core idea: the compiler picks one of five invoke instructions from the method and the declared type, and that instruction decides whether the exact named method runs or the object's own class chooses at run time.

6. Check yourself:
- Q1: pick `invokevirtual` Counter.next, and Loud's next() runs. Sure, 90%.
- Q2: pick "`invokevirtual` would pick Loud's own next() again". Sure, 85%.
- Q3: pick "It can't: through a class type it would be `invokevirtual`". Sure, 85%.
