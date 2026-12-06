1. Score: 6/10. The core path is followable. The required part is too dense, and "The edges" is not marked optional.

2. Terms used before they are explained:
- "receiver": the table says "no receiver" and "the receiver's class" in the same section. It is defined first in "The building block" prose, just above the table, so this is fine in order. But the Problem section only says "a variable of type Counter can hold a subclass", with no name for the object.
- `new` and `dup` sit in the listing (offsets 6-9) and are explained only about 25 lines later.
- `pop` appears in the listing and is explained only at the very end of the invokeinterface paragraph.
- "declared type" and "class type / interface type" are used in the table and the diagram intro. The first real definition comes in the invokevirtual/invokeinterface paragraph.
- "InterfaceMethod" and "Method" are comment labels in the listing. I was never told what they mean.
- "`invokespecial` ... a super call, and (in Kotlin) a private method" is in the table before super calls or private methods are discussed.
- "nestmate", "JEP 181", "default method" (defined only in passing), "Greet$DefaultImpls", "kotlinc/javac". "Nestmate" is never explained.
- "aload 4" (with a space and a two-byte offset step) differs from `aload_2`. Nothing says why.
- `InvokeDynamic #0:getAsInt:(LCalls$Counter;)...` has a descriptor with a captured object in it. This is not explained.

3. Leaps:
- "The compiler picks the instruction by asking the questions in the diagram": I can't see the questions, and the text never lists them in order.
- Nothing says how the JVM finds "the version in the receiver's class" at run time (it reads the object's class, then searches). "The receiver's class picks the code" is stated, not shown.
- "invokeinterface" versus "invokevirtual": why the JVM needs two instructions for the same runtime lookup is never said. The text only says the declared type decides.
- Why `invokespecial` rather than `invokevirtual` for a constructor: "never a subclass's" is given, but I can't see why a lookup could pick a subclass constructor.
- The analogy for "special" ("even if this file's department has its own") is confusing. It does not match the super-call case.
- The `2` in `invokeinterface #25, 2`: the count is explained, but I don't see why the JVM needs it.
- "javac compiles private as invokevirtual, kotlinc as invokespecial": the text says the result is the same, but a puzzle that just taught "invokevirtual picks by the receiver's class" now says it doesn't for private methods. I couldn't reconcile this without the Sources line about ACC_PRIVATE.
- The `...` gaps in the listing hide offsets 20-30 and 38-48. Offsets such as `aload 4` look unexplained.
- The "Run it yourself" step asks me to predict before I have a stated rule for lambdas inside main.

4. Separate new ideas on the required path (about 13):
1. Five invoke instructions exist.
2. Compiler picks one per call.
3. Receiver, pushed first, arriving in local slot 0.
4. `getfield`.
5. `invokestatic`: exact method.
6. `invokespecial`: constructor sequence `new`/`dup`/`<init>`.
7. Super call is `invokespecial`.
8. `invokevirtual`: run-time lookup by the receiver's class.
9. `invokeinterface`: lookup, chosen by an interface-declared type.
10. The count operand and `pop` for a discarded result.
11. `invokedynamic` and the bootstrap method, run once.
12. javac versus kotlinc for private methods.
13. Interface private/default methods and `DefaultImpls`.
That is too many for one puzzle. Items 12 and 13 should be Go deeper.

5. Core idea: The compiler picks one of five invoke instructions from the shape of the call, and that instruction fixes whether the JVM runs exactly the method the pool names or searches for the method in the receiver's class at run time.

6. Check yourself (answered blind):
- Q1: `invokevirtual` Counter.next, and Loud's next() runs. About 90% sure.
- Q2: `invokevirtual` would pick Loud's own next() again. About 85% sure.
- Q3: It can't: through a class type it would be `invokevirtual`. About 70% sure. The "object happens to be an ArrayList" option tempted me. I picked against it only because of the "declared type decides" sentence.
