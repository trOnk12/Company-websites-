1. Score: 6/10. The core story is followable, but the required path is dense and a few things are left unexplained.

2. Terms used before they are explained:
- "receiver's class" in the summary, takeaway and table. "Receiver" is only defined in the building block, after the diagram and the first listing.
- "bootstrap method" in the takeaway. It is defined much later.
- `pop` at offset 38 and `dup` at offset 9. Both are explained only in later paragraphs.
- `aload 4` / `aload 5` at offsets 30 and 48. The elided `...` hides where slots 4 and 5 come from.
- `InterfaceMethod` vs `Method` in the listing comments. The difference is never explained.
- "stack slots", in "counts the stack slots of the arguments".
- "overridable" in check question 1. Overriding is known from Kotlin, but this wording is new.
- In the edges section (it is not marked Go deeper, so I treated it as required): "JEP 181", "nestmate", "default method" (defined only after first use), `Greet$DefaultImpls`, "kotlinc 2.2.21".
- The diagram is referred to in "the questions in the diagram" and in the check-question pointers "s3/s6". I can't tell what they are.

3. Leaps:
- I never see why an interface call needs a different instruction from a class call. The text says what differs (the declared type) but not why the JVM cares. Both "look at the receiver".
- The Kotlin vs javac private-method note says javac uses `invokevirtual`, but the table says `invokevirtual` runs "the version in the receiver's class". I then have to accept that a private method is somehow exact anyway.
- "Interface methods have their own cases" is a pile of special cases (private interface methods, `Greet.super.hi()`, `DefaultImpls`) that I can't connect to the five-way rule.
- The `invokedynamic` entry shows `#0:getAsInt:(LCalls$Counter;)...` with no explanation of what the `#0` is or why c is passed in.
- The analogy's "Ask exactly the clerk named on the slip, even if this file's department has its own" is confusing. The interface vs virtual slips are almost indistinguishable.
- Why does a Kotlin private method use `invokespecial` when "special" was described as constructors and super calls?
- The `2` in `invokeinterface #25, 2` is explained, but why only this instruction carries a count isn't.
- The "Run it yourself" step says to predict each call before running. The elided offsets and the lambda line make that hard to do.

4. New ideas on the required path: about 10.
1. Every call compiles to one of five invoke instructions.
2. The receiver is pushed first and lands in local slot 0.
3. `getfield` reads a field of an object.
4. `invokestatic`: the exact method, no receiver.
5. `invokespecial`: the exact method (constructors, super calls, Kotlin private methods).
6. The `new` / `dup` / `invokespecial <init>` construction sequence.
7. `invokevirtual`: the method is picked from the receiver's runtime class.
8. `invokeinterface`: the same, but chosen by the declared type being an interface, plus its count operand.
9. `invokedynamic` and the bootstrap method.
10. The compiler picks the instruction from the declared type, not the object's actual class.
The edges section adds about 4 more (private-method differences, default methods, `javap -p`, Kotlin property reads).

5. Core idea: the compiler chooses one of five invoke instructions from how the call is written. Two run exactly the named method, two choose the method from the receiver's class at run time, and one asks a bootstrap method once.

6. Check yourself answers, picked blind:
- Q1: `invokevirtual` Counter.next, and Loud's next() runs. About 90% sure.
- Q2: `invokevirtual` would pick Loud's own next() again, which would loop back into itself. About 85% sure.
- Q3: It can't. Through a class type it would be `invokevirtual`. About 70% sure. The edges text mentions interface cases, which makes me slightly doubt "can't".
