1. Score: 7/10. The core path is followable. The listing and a few terms are heavier than the prose admits.

2. Terms used before they are explained:
- "<init>" appears in the required listing (`Calls$Counter."<init>":(I)V`, offset 12). It is explained only in Go deeper.
- `new` and `dup` (offsets 6 and 9) are in the required listing. Their explanation is in Go deeper. "Don't read it all yet" helps, but I still see them.
- "InterfaceMethod" and the "2" in `invokeinterface #25, 2`. The "2" is explained only in Go deeper.
- `invokedynamic #32, 0 // InvokeDynamic #0:getAsInt:(LCalls$Counter;)Ljava/util/function/IntSupplier;`. Nothing on the required path explains the "#0" or the descriptor. The sentence "decided the first time it runs (puzzle 9)" is only a forward pointer.
- "bootstrap method" is in the takeaway at the top. It is defined only in Go deeper.
- "declared type" is used in "The one rule" before it is shown. The "Class type or interface type" section covers it later.
- "super call" is in the table before the paragraph that explains it.
- "(in Kotlin) a private method" is in the table, and the Kotlin-versus-javac difference is in Go deeper. The required path never says what invokespecial does for Java private methods.
- "receiver's class" is in the table. "receiver" is defined just above it, so that one is fine.

3. Leaps:
- "Two always exact, two let the object choose, one is special." The table then lists invokespecial as exact and invokedynamic as the odd one. "Special" clashes with the name invokespecial. I counted exact as three until I re-read it.
- Why do interface calls and class calls need different instructions? The page says only that they do, and that the declared type decides. Check question 3 depends on this, so I took it on faith.
- How the JVM finds the subclass's version while running is stated ("the version in the receiver's class") but never shown. It is believable but not demonstrated.
- The analogy has no clear match for invokespecial, invokestatic or invokedynamic. It covers only exact versus chosen.
- "Quick check" repeats Check question 1 almost word for word, so that question is no test.
- The hints in the checks point to diagram steps (s3, s6) that I can't see.
- Why a constructor must be invokespecial ("never a subclass's") is asserted in one sentence. It was only partly convincing.

4. New ideas on the required path (about 9, of which about 5 are truly new):
   1. Each call compiles to one of five invoke instructions.
   2. The call stack protocol: receiver first, then arguments, result on top. (This mostly reuses puzzle 5.)
   3. "Receiver" as a term.
   4. Exact versus chosen at run time.
   5. invokestatic.
   6. invokespecial: constructors, super calls, private.
   7. invokevirtual versus invokeinterface, decided by the declared type.
   8. invokedynamic for lambdas.
   9. The compiler sees the declared type; the JVM sees the real class at run time.

5. Core idea: The compiler chooses one of five invoke instructions from the method and the declared type. Two of them run exactly the named method, two let the receiver's real class choose while the program runs, and invokedynamic is used for lambdas.

6. Check yourself answers (answered before looking at the stars):
- Q1: `invokevirtual` Counter.next, and Loud's next() runs. About 90% sure.
- Q2: `invokevirtual` would pick Loud's own next() again, which would recurse forever. About 85% sure. The other two options are explicitly contradicted by the text.
- Q3: It can't happen, because through a class type the call would be `invokevirtual`. About 85% sure. It follows from the "declared type" paragraph.

Other note: the page says "invokespecial ... always runs exactly the named method" in the takeaway. The Go deeper section then says javac uses invokevirtual for private methods. This is harmless on the required path, but a careful reader may feel the rule has an exception.
