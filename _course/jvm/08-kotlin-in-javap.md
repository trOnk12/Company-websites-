---
title: What did Kotlin write for you?
short: Reading javap on your own Kotlin
summary: You can now read stack instructions, the constant pool and the five calls. Point javap at a small Kotlin class and find the methods and classes you never wrote, and the hidden calls behind a property and a default argument.
takeaway: Kotlin features that the JVM doesn't have become ordinary class-file members. A property is a private field plus a getter (and a setter for var), a companion object is a second class reached through a static field, and a default argument becomes a $default method that receives a mask saying which arguments were left out.
---

## The problem

The JVM knows fields, methods and classes, and the five calls from puzzle 7. It has no idea what a Kotlin property is, or a companion object, or a parameter with a default value. Yet Kotlin runs on it. So what did kotlinc write into the class file, and what does a line like visit(b) really call?

```kotlin
class Bookmark(val url: String, var visits: Int) {
    companion object {
        fun create(url: String) = Bookmark(url, 0)
    }
}

fun visit(b: Bookmark, times: Int = 1) {
    b.visits = b.visits + times
}

fun main() {
    val b = Bookmark.create("pachulski.dev")
    visit(b)
    visit(b, 5)
    println(b.visits)
}
```

## See it

```diagram kotlin-javap
```

## The analogy

The office only has three kinds of things: records kept on file (fields), tasks a clerk can do (methods) and departments (classes). You speak to the front desk in a friendlier language, with words the office has no form for. Before anything reaches a clerk, the desk rewrites your request using only drawers, tasks and departments. The clerks never see your words.

The front desk is kotlinc. Its rewrites are ordinary class-file members, and javap shows them.

## The building block

The one rule: every Kotlin feature the JVM doesn't have is rewritten into fields, methods and classes, which the JVM does have. The three features in Bookmark.kt show three rewrites.

kotlinc wrote three class files: Bookmark.class, Bookmark$Companion.class and BookmarkKt.class. The last one holds visit and main: Kotlin puts the functions written at the top of a file into a class named after the file. (This Bookmark is a new Kotlin class, not the Java Bookmark of puzzles 0 to 3.) javap without -c lists the members, with -p to show the private ones:

```text
public final class Bookmark {
  public static final Bookmark$Companion Companion;
  private final java.lang.String url;
  private int visits;
  public Bookmark(java.lang.String, int);
  public final java.lang.String getUrl();
  public final int getVisits();
  public final void setVisits(int);
  static {};
}
```

### A property is a field plus methods

Each property became a private field plus a **getter**, a method that returns the field: `getUrl()`, `getVisits()`. The var also got a **setter**, `setVisits(int)`, a method that stores its argument in the field. Code outside the class calls these methods; it never reads the field. (javap shows them as final: Kotlin members can't be overridden unless marked open.) These two lines from visit show it (the full listing is in the first Go deeper section):

```text
 8: invokevirtual #21     // Method Bookmark.getVisits:()I
13: invokevirtual #25     // Method Bookmark.setVisits:(I)V
```

So b.visits = b.visits + times is two method calls, not two field accesses.

Java has no property syntax. Java code that uses Bookmark must call `getVisits()` and `setVisits()` itself, and it can't touch the field, because the field is private.

Quick check: does visit ever touch the field visits itself? No. It calls `getVisits()` to read and `setVisits` to write.

### A companion object is a second class

The companion became its own class, Bookmark$Companion, with create as an ordinary method. Here object has its Kotlin meaning: a class that has exactly one instance. That instance is still an ordinary object, as in puzzle 2. Bookmark got a static field named Companion holding it. The static {} member is code that runs once, before the class is first used, and creates that instance. So Bookmark.create(...) in Kotlin compiles to:

```text
0: getstatic     #38     // Field Bookmark.Companion:LBookmark$Companion;
3: ldc           #40     // String pachulski.dev
5: invokevirtual #46     // Method Bookmark$Companion.create:(Ljava/lang/String;)LBookmark;
```

In descriptors, L and ; around a name mean a class: LBookmark$Companion; is Bookmark$Companion. Read the static field to get the companion, push the argument, and call create on it with `invokevirtual`. It's not a static method: the companion is an object. (Java callers can get a real static method; see the third Go deeper section.)

Quick check: is create a static method of Bookmark? No. It's an ordinary method of the object stored in Bookmark.Companion.

### A default argument becomes a $default method

The JVM has no default values: every call must push every argument. So kotlinc generated a second method, visit$default, and compiled visit(b) as a call to it with two extra values:

```text
 9: aload_0
10: iconst_0
11: iconst_2
12: aconst_null
13: invokestatic  #48     // Method visit$default:(LBookmark;IILjava/lang/Object;)V
```

The call pushes b, then 0 as a placeholder for times, then 2, then null for a fourth parameter that visit$default never reads (kotlinc reserves it; you can ignore it). In the descriptor, V means the method returns nothing.

The 2 is the **mask**: one number that says which arguments were left out. Each argument has its own value, doubling by position: argument 0 counts 1, argument 1 counts 2, argument 2 counts 4, argument 3 counts 8. The mask adds up the values of the arguments that were left out. Here only times, argument 1, is missing, so the mask is 2. (These doubling values are the bits of the number, which is why each argument gets one.) visit$default tests that bit, puts the default 1 into times, and calls the real visit(b, 1). The second Go deeper section traces those instructions.

You ask the front desk for "visit, the usual amount". The office has no form for "the usual". So the desk fills in a standard form with a box ticked: "amount not given". The clerk who receives it sees the tick, writes in the usual amount, and passes the completed form on. The person you asked never saw your shorthand.

Quick check: does visit(b, 5) go through visit$default? No. No argument is missing, so it compiles straight to `invokestatic` visit, with no mask at all.

That's the whole idea. The sections below are optional: open one when you want to know more.

## Go deeper: What are the other instructions in visit?

This is the whole of visit:

```text
public static final void visit(Bookmark, int);
  Code:
     0: aload_0
     1: ldc           #9      // String b
     3: invokestatic  #15     // Method kotlin/jvm/internal/Intrinsics.checkNotNullParameter:(Ljava/lang/Object;Ljava/lang/String;)V
     6: aload_0
     7: aload_0
     8: invokevirtual #21     // Method Bookmark.getVisits:()I
    11: iload_1
    12: iadd
    13: invokevirtual #25     // Method Bookmark.setVisits:(I)V
    16: return
```

Read it with puzzles 5 and 7. The first three instructions are a check Kotlin adds to public functions: `checkNotNullParameter` throws at once if b is null, which only a caller written in Java could do. Then b is pushed twice. The upper copy is the receiver of `getVisits()`, which leaves the current count; `iload_1` pushes times and `iadd` adds. The lower copy of b is still there, so `setVisits` finds its receiver and its argument on top, in that order.

The getters and setters are final because Kotlin classes and members are final unless marked open.

## Go deeper: How does visit$default read the mask?

```text
public static void visit$default(Bookmark, int, int, java.lang.Object);
  Code:
     0: iload_2
     1: iconst_2
     2: iand
     3: ifeq          8
     6: iconst_1
     7: istore_1
     8: aload_0
     9: iload_1
    10: invokestatic  #32     // Method visit:(LBookmark;I)V
    13: return
```

`iand` keeps only the bits set in both values: mask and 2. `ifeq` 8 jumps to offset 8 if the result is zero, which skips the next two instructions. Here it isn't zero, so `iconst_1` and `istore_1` put 1 into times. Then it calls the real visit(b, 1). No instruction uses slot 3, the null the caller pushed.

## Go deeper: What do Java callers see?

Java has no default arguments, so Java code must pass times. `@JvmOverloads` on the function generates the shorter overloads too.

Java code also can't call Bookmark.create(...) as a static method, because create belongs to the companion. Mark the function `@JvmStatic` and Kotlin also generates a static method in Bookmark.

Inside its own class, Kotlin reads the field directly. Bookmark's own code uses `getfield`, because the field is private to that class; the getter is for everyone else. A const val skips the getter entirely and is copied into the caller (puzzle 6).

Names can change. `@JvmName` renames a generated method, and a property whose name starts with is keeps that name for its getter (isOpen, not getIsOpen). When javap shows a name you don't expect, look for these annotations before assuming a bug.

## Go deeper: How do I read my own Android app's bytecode?

An Android build runs the same kotlinc, and the class files it writes stay in the module's build folder. From the project folder, find app/build -name 'MainActivity*.class' lists them (use your own class name), and javap -c -p on that file reads it exactly as here. What the phone finally runs is a different format, which puzzle 18 shows; Android Studio's APK Analyzer can show that one.

## Run it yourself

Save the program at the top of this page as Bookmark.kt, then compile it into a new folder, out8, so it doesn't overwrite puzzle 0's Bookmark.class:

```sh
kotlinc Bookmark.kt -d out8
javap -classpath out8 -p Bookmark 'Bookmark$Companion'
javap -classpath out8 -c -p BookmarkKt
```

Before running the last command, predict the mask main passes if visit had a third parameter with a default and you left out only that one.

## Check yourself

- visit gets a third parameter, note: String = "". You call visit(b, 5) and leave note out. Which mask does visit$default receive?::*4, because note is argument 2||2, because one argument was left out >> The mask marks which argument, by position, not how many: bit 2 has the value 4. >> s5||1, because it's the first argument left out >> Bit 0 belongs to argument 0, b, which was given. >> the-building-block::Bit n is set for argument n.
- In Java you write bookmark.visits = 6, with Bookmark compiled from the Kotlin above. What happens?::*It doesn't compile: the field is private, use `setVisits(6)`||It compiles to a `setVisits` call, as in Kotlin >> Only Kotlin translates property syntax into the setter call. >> s2||It writes the field directly >> The field is private to Bookmark; only Bookmark's own code can use it. >> the-building-block::A property is a private field plus methods.
- Why does Bookmark.create(...) compile to `getstatic` followed by `invokevirtual`, not to one `invokestatic`?::*create belongs to the companion object in the static field||A static method can't take a String as its argument >> They can: increment took an int, and any type works. >> the-building-block||Kotlin never generates any static methods at all >> Top-level functions such as visit are static methods. >> the-building-block::The companion is an object; `@JvmStatic` adds a real static method.

## Sources

- [Kotlin docs: Calling Kotlin from Java](https://kotlinlang.org/docs/java-to-kotlin-interop.html) ("A Kotlin property is compiled to the following Java elements: a getter method, with the name calculated by prepending the get prefix. a setter method, with the name calculated by prepending the set prefix (only for var properties). a private field, with the same name as the property name (only for properties with backing fields)."; "Normally, if you write a Kotlin function with default parameter values, it's visible in Java only as a full signature, with all parameters present."; "If you use @JvmStatic on a function in a companion object, the compiler generates both a static method in the enclosing class and an instance method in the companion object"; "That's why Kotlin generates runtime checks for all public functions that expect non-nulls."; "For example, for a property isOpen , the getter is called isOpen()")
- [Kotlin docs: Object declarations and expressions](https://kotlinlang.org/docs/object-declarations.html) ("the name Companion is used"; "on the JVM, you can have members of companion objects generated as real static methods and fields if you use the @JvmStatic annotation")
- [Kotlin docs: Inheritance](https://kotlinlang.org/docs/inheritance.html) ("By default, Kotlin classes and their members are final")
- [JVM specification, 6.5 iand and ifeq](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-6.html#jvms-6.5.if_cond) (iand: "Boolean AND int"; ifeq: "ifeq succeeds if and only if value = 0")
- The class names, members, the $default method and its mask are the real output of kotlinc 2.2.21 and javap from OpenJDK 21.0.12, run in this session. The Kotlin docs don't describe the $default method; it is a compiler detail and can change between versions.
