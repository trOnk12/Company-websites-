1. Score: 6/10. The core path is followable, but the lesson is dense and several terms are used before they are explained. The diagram is referred to ("the questions in the diagram") but I can't rely on it.

2. Terms used before they are explained:
- `pop`: it appears in the listing at offset 38, and is explained only at the end of the invokeinterface paragraph.
- `new` and `dup`: they appear in the listing, and are explained only in the constructor paragraph.
- `<init>`: it appears in the listing comment, and is explained only in the constructor paragraph.
- "super call": it is in the table ("a constructor, a super call...") and is explained only in the constructor paragraph.
- "declared type" versus the object's real class: the whole lesson depends on this, but it is never defined. I had to infer it.
- `InterfaceMethod`: it is in the listing comments, and never explained.
- "nestmate": it is in the edges section, and never explained.
- "default method": it is explained, but only partway through its bullet.
- `aload 4` (with a space): the form with an operand is not explained.
- The table says Kotlin compiles a private method with `invokespecial`, but the edges section says javac uses `invokevirtual`. The two read as conflicting until you reach the edges.
- `getfield` appears in the next() listing and is explained in the sentence just before it. That is fine, but it is another new instruction.

3. Leaps:
- Why the JVM needs two virtual-style instructions. The lesson says the difference is the declared type, but not why that matters to the JVM, so `invokeinterface` feels like a pointless duplicate.
- The count operand ("the 2 after #25") is stated, but I don't see what the JVM does with it.
- "Calls through a class type compile to `invokevirtual`" is stated as a rule. I don't see why the compiler can't use one instruction for both.
- Why `invokedynamic` is needed at all. A lambda "has no method name", but the step to "build an object that runs the lambda's code" is not shown. The lesson defers it to puzzle 9, which leaves me with a label and no understanding.
- Why a constructor must not be looked up through the receiver. The lesson says "never a subclass's", but I can't see why it can't be one.
- The analogy. "Even if this file's department has its own" and "the passport service" don't map clearly onto special versus interface.
- The check-question pointers (s6, s3, the-building-block) refer to diagram steps I can't see.
- "The edges" brings in JEP 181, nestmates, `DefaultImpls`, and javac versus kotlinc differences. These feel like a different lesson and sit in the required path.

4. Separate new ideas on the required path: about 11.
1. A name isn't enough to pick the code to run (overriding, interfaces, lambdas).
2. The receiver is pushed first, below the arguments.
3. The receiver arrives in local slot 0 of the called method.
4. `getfield` (the instance version of `getstatic`).
5. Five invoke instructions, chosen by the compiler.
6. `invokestatic` and `invokespecial` run exactly the named method.
7. The constructor pattern: `new`, `dup`, `invokespecial <init>`, with the stack effect.
8. `invokevirtual` picks the method from the receiver's runtime class.
9. `invokeinterface` differs by declared type (interface versus class).
10. The count operand, and `pop` for an unused result.
11. `invokedynamic` and the bootstrap method.
The edges add roughly four more: private methods differing by compiler, interface default methods, `DefaultImpls`, and Kotlin property reads.

5. Core idea: The compiler picks one of five invoke instructions from how the call is written. Two run exactly the named method, two choose the method from the object's real class at run time, and one asks a bootstrap method what to do.

6. Check yourself, answered blind:
- Q1: I pick "`invokevirtual` Counter.next, and Loud's next() runs", about 90% sure. The compiler only sees the declared type.
- Q2: I pick "`invokevirtual` would pick Loud's own next() again", about 85% sure. A super call must reach the parent's version.
- Q3: I pick "It can't: through a class type it would be `invokevirtual`", about 70% sure. I'm less certain because "declared type is a class" is phrased oddly, and I worry about a trick such as a call through an interface-typed expression.

Suggested fixes:
- Define "declared type" and "runtime class" before the table.
- Move the `new`/`dup`/`pop` explanations ahead of the listing, or annotate the listing lines.
- Move "The edges" to Go deeper.
- Explain in one sentence why `invokeinterface` exists.
