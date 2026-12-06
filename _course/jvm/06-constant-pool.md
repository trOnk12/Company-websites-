---
title: What does #7 point to?
short: The constant pool
summary: Puzzle 5's instructions carried small numbers inside themselves. Now score reads a field. An instruction can't hold the field's name or its address, so what does it hold? One table answers it.
takeaway: An instruction that needs a name or a big number carries only an index into the constant pool, a numbered table in the class file. Fields and methods are described there by text (the class, the name, the descriptor), never by a memory address, because the compiler can't know where they will be when the program runs.
---

## The problem

Puzzle 5 ended with a number too big to travel inside an instruction. Now score also reads its weight from a field:

```java
public class Score {
    static int weight = 2;

    static int score(int visits, int stars) {
        return visits * weight + stars * 100000;
    }
}
```

An instruction is only a few bytes long. It can't hold the text "weight". It can't hold weight's memory address either, because nobody knows where weight will be in memory until the program runs. So what does the instruction that reads weight carry?

## See it

```diagram constant-pool
```

## The analogy

An order slip in an office doesn't say "the records room on floor three". It says "see entry 7". The front page of the folder lists entry 7: records room, Novak, a file. The clerk who carries out the order looks up where the records room is today. A slip with a room number written on it would break the first time the office moved.

The slip is an instruction. The front page is the class file's **constant pool**: a numbered table of the names, texts and numbers its code refers to.

## The building block

The one rule: an instruction that needs a name or a big number carries only an entry number. The entry describes what's needed by name, never by address.

This is what javap prints for score:

```text
static int score(int, int);
  Code:
     0: iload_0
     1: getstatic     #7                  // Field weight:I
     4: imul
     5: iload_1
     6: ldc           #13                 // int 100000
     8: imul
     9: iadd
    10: ireturn
```

Two new instructions. `getstatic` reads a static field (one that belongs to the class, not to an object) and pushes its value. `ldc` pushes a constant. The #7 and #13 after them are entry numbers. The text after // is not in the class file: javap adds it to help you, and you are about to see where it gets it.

### Following #7

The verbose option of javap prints the pool. This is part of the real output for Score:

```text
Constant pool:
   #7 = Fieldref           #8.#9          // Score.weight:I
   #8 = Class              #10            // Score
   #9 = NameAndType        #11:#12        // weight:I
  #10 = Utf8               Score
  #11 = Utf8               weight
  #12 = Utf8               I
  #13 = Integer            100000
```

Follow #7 the way the diagram does:

| Entry | Kind | What it says |
| --- | --- | --- |
| #7 | Fieldref | a field: its class is #8, its name and type are #9 |
| #8 | Class | a class, named by the text in #10: Score |
| #9 | NameAndType | the name in #11 (weight) and the type in #12 (I) |
| #10 to #12 | Utf8 | pieces of text: Score, weight, I |

The I is a **descriptor**: a type written in a short code. I means int; the first Go deeper section shows the other letters.

So `getstatic` #7 says "read the field named weight, of type int, in class Score".

### Why a name and not an address

That's a **symbolic reference**: it names the field instead of giving its address. Each class file is compiled on its own, so the compiler can't know where any field will sit in memory, not even a field of its own class. The JVM looks the name up while the program runs. Puzzle 11 shows when and how.

### Where the big number went

`ldc` #13 works the same way. Entry #13 holds the number 100000 itself, so `ldc` just pushes it. That's where puzzle 5's too-big number lives.

Quick check: you rename weight to factor and recompile. Does #7 change? No. #7 still says "the field described by #8 and #9". Only the text in #11 changes.

That's the whole idea. The sections below are optional: open one when you want to know more about the table.

## Go deeper: How do descriptors write other types?

J is long. A reference to an object is L, then the class name with slashes, then a semicolon: Ljava/lang/String; is a String.

A method's descriptor lists the parameter types in brackets, then the return type. The pool for Score also holds the method's own name and descriptor:

```text
  #16 = Utf8               score
  #17 = Utf8               (II)I
```

Two I letters in brackets, then I: two ints in, an int out.

## Go deeper: Why a table, and how big can it get?

Instructions stay small: an index takes one or two bytes, however long the name, and a name used in twenty places is stored once. The pool is also where the class names itself, its methods and its parent class. It sits near the start of the class file, right after a magic number and the version.

Look at the offsets in score. `getstatic` starts at 1 and the next instruction at 4, so it is three bytes long: the opcode plus two bytes holding one number, 7. `ldc` has a one-byte index (it starts at 6, the next instruction at 8). For an entry past number 255 the compiler emits `ldc_w`, which carries a two-byte index.

A long or double takes two entries. In puzzle 5's big method the long 100000 was #7, and the next entry was #9: #8 doesn't exist. The JVM specification itself calls this "a poor choice", kept for compatibility.

The table has a limit. The class file stores the entry count in two bytes, so a class can have at most 65,534 usable entries. Huge generated classes (big lookup tables written as code) can hit it, and the compiler then refuses to compile them.

## Go deeper: Why didn't my changed constant show up?

A static final field with a constant value in Java, or a const val in Kotlin, is not looked up by name at all: the compiler writes its value into every class that uses it. This run shows the trap, with a class Config declaring two fields, a constant and a plain static field, and a second Score whose fixed method multiplies by base and whose live method multiplies by weight:

```java
public class Config {
    static final int base = 2;
    static int weight = 2;
}

public class Score {
    static int fixed(int visits) { return visits * Config.base; }
    static int live(int visits) { return visits * Config.weight; }
    public static void main(String[] a) { System.out.println(fixed(3) + " " + live(3)); }
}
```

```text
static int fixed(int);          static int live(int);
  0: iload_0                      0: iload_0
  1: iconst_2                     1: getstatic  #9   // Field Config.weight:I
  2: imul                         4: imul
  3: ireturn                      5: ireturn
```

Both print 6 for 3 visits. Change both values in Config to 5 and recompile only Config: the program prints 6 and 15. fixed still multiplies by 2, because the 2 is inside Score's own bytecode, exactly the stale-output problem of puzzle 0. Recompile every class that uses a constant when you change it, which a full build does and a hand-copied class file doesn't.

- A library's Kotlin const val limit = 10 changes to 20. Your app's classes aren't recompiled. Which value do they use?::10. The compiler copied it into your app's own bytecode, so nothing looks it up by name.

## Run it yourself

Save the Score class from the top of this page as Score.java, then:

```sh
javac -d out Score.java
javap -classpath out -v Score
```

Find the line for `getstatic` in score, then follow its index through the constant pool by hand before reading javap's comment.

For the constant trap in the last Go deeper section, put Config.java and the second Score.java in a new folder and run javac -d out Config.java Score.java, then java -cp out Score. Change both 2s in Config to 5, run javac -d out Config.java only, and run Score again. Predict both numbers before each run.

## Check yourself

- You rename the field weight to factor and recompile Score. In the constant pool, what changes?::*The Utf8 entry that held weight now holds factor||The number after `getstatic` becomes the field's new memory address >> The instruction holds an index into the pool, never an address. >> s2||Nothing: names are removed when the class is compiled >> The name is exactly what the pool keeps, so it can be looked up while the program runs. >> s4::Fields are described by name and descriptor.
- Why does `getstatic` carry an index rather than the field's address?::*Where the field will be in memory is only known while the program runs||Addresses are too long to fit in two bytes >> Even a short address couldn't be known when the class was compiled. >> the-building-block||The JVM forbids instructions from touching memory directly >> It does read the field; it just finds it by name first. >> the-building-block::The compiler can only name the field; the JVM finds it later.
- `ldc` #13 runs in score. What does it push?::*100000, the number stored in entry 13||The number 13 >> 13 is only the entry's position in the pool. >> the-building-block||The memory address where 100000 is kept >> The pool holds the number itself, and instructions never carry addresses. >> the-building-block::The number after `ldc` is an entry number, not the value.

## Sources

- [JVM specification, 4.4 The Constant Pool](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-4.html#jvms-4.4) ("Java Virtual Machine instructions do not rely on the run-time layout of classes, interfaces, class instances, or arrays. Instead, instructions refer to symbolic information in the constant_pool table.")
- [JVM specification, 4.1 The ClassFile Structure](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-4.html#jvms-4.1) ("u4 magic; u2 minor_version; u2 major_version; u2 constant_pool_count;"; "The value of the constant_pool_count item is equal to the number of entries in the constant_pool table plus one.")
- [JVM specification, 4.4.5 CONSTANT_Long_info and CONSTANT_Double_info](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-4.html#jvms-4.4.5) ("All 8-byte constants take up two entries in the constant_pool table of the class file."; "In retrospect, making 8-byte constants take two constant pool entries was a poor choice.")
- [JVM specification, 4.3 Descriptors](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-4.html#jvms-4.3) ("I int integer J long long integer L ClassName ; reference an instance of class ClassName"; "A method descriptor contains zero or more parameter descriptors, representing the types of parameters that the method takes, and a return descriptor")
- [JVM specification, 2.6.3 Dynamic Linking](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-2.html#jvms-2.6.3) ("The class file code for a method refers to methods to be invoked and variables to be accessed via symbolic references.")
- [JVM specification, 6.5 getstatic and ldc](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-6.html#jvms-6.5.ldc) (getstatic: "Get static field from class"; ldc: "The index is an unsigned byte that must be a valid index into the run-time constant pool of the current class")
- [Java language specification, 13.4.9 final Fields and static Constant Variables](https://docs.oracle.com/javase/specs/jls/se21/html/jls-13.html#jls-13.4.9) ("they will not see any new value for a usage of the field unless they are recompiled")
- [Kotlin docs: Properties, compile-time constants](https://kotlinlang.org/docs/properties.html) ("Compile-time constants are inlined at compile time, so each reference is replaced with its actual value.")
- The listings and the 6 6 / 6 15 run were produced in this session with OpenJDK 21.0.12 (javac, java, javap).
