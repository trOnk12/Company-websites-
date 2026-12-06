---
title: Where does the arithmetic happen?
short: The operand stack does the arithmetic
summary: Puzzle 1 traced one addition. Now a method with two inputs, a multiplication and a local variable. One rule explains every instruction in it.
takeaway: Instructions never name the variables they combine. Each one takes its inputs from the top of the operand stack and leaves its result there; loads copy a local onto the stack and stores move the top back into a local, so the order of the instructions is the order of the arithmetic.
---

## The problem

Puzzle 1's helper added one to seven. Now you write this:

```kotlin
fun score(visits: Int, stars: Int): Int {
    val total = visits * 2 + stars
    return total
}
```

The compiled instructions have no brackets, no "multiply before add" rule and no variable names. So how does the JVM know to multiply first, and where does total live while the method runs?

## See it

```diagram operand-stack
```

## The analogy

A clerk has a spike for paper slips and a row of numbered drawers. The clerk's order list never says "visits", only "drawer 0". A load copies the slip from a drawer onto the spike. An arithmetic order takes the top two slips off the spike, writes the answer on a new slip and spikes it. A store takes the top slip off and files it in a drawer. The clerk does the orders strictly in the order they're written.

The spike is the operand stack from puzzle 1: putting a slip on it is a **push**, taking the top one off is a pop. The drawers are the method's local variables, numbered from 0. The JVM calls each drawer a local slot.

## The building block

The one rule: an instruction takes its inputs from the top of the operand stack and leaves its result there. It never names the values it combines.

The instructions inside a class file are called **bytecode**. Here is the bytecode of score, printed by javap from puzzle 0:

```text
0: iload_0
1: iconst_2
2: imul
3: iload_1
4: iadd
5: istore_2
6: iload_2
7: ireturn
```

The number on the left of each line only marks where the instruction starts; ignore it for now (the first Go deeper section explains it). The i at the start of most names means the instruction works on ints (the second Go deeper section explains the other letters). The number at the end of a name means different things: in `iload_0` and `istore_2` it is a slot number, in `iconst_2` it is the value 2.

Follow the call score(3, 4) one line at a time. This call has its own fresh frame (puzzle 1), so slot 2 starts empty. The parameters are already in the drawers: visits in local slot 0, stars in local slot 1.

| Instruction | What it does | Stack afterwards (top on the right) | Local slot 2 |
| --- | --- | --- | --- |
| `iload_0` | copy local 0 (visits = 3) | 3 | empty |
| `iconst_2` | push the constant 2 | 3, 2 | empty |
| `imul` | remove two values, push their product | 6 | empty |
| `iload_1` | copy local 1 (stars = 4) | 6, 4 | empty |
| `iadd` | remove two values, push their sum | 10 | empty |
| `istore_2` | remove the top value, write it into local 2 | empty | 10 |
| `iload_2` | copy local 2 | 10 | 10 |
| `ireturn` | hand the top value to the caller | frame discarded | |

Quick check: after `imul`, is the 3 still on the stack? No. `imul` removed both 3 and 2 and left only 6.

### Where the brackets went

The compiler already turned the "multiply before add" rule, called precedence, into an order: `imul` comes before `iadd`. Write (visits + stars) * 2 and the compiler emits a different order: `iload_0`, `iload_1`, `iadd`, `iconst_2`, `imul`. The JVM doesn't know about precedence. It just runs the list.

### Where total lives

`istore_2` is the opposite of a load: it removes the top value and writes it into local slot 2. The parameters took slots 0 and 1, so total, the first local you declare, gets slot 2. The name "total" stays in your source; the JVM only knows "slot 2". Storing it and then loading it straight back looks wasteful, but it is just your two lines translated one by one: the line that sets total becomes the store, and return total becomes the load.

### Which side is which

For subtraction the order matters. The value pushed first sits deeper and is the left-hand side. visits - stars compiles to `iload_0`, `iload_1`, `isub`: the JVM subtracts the top value (stars) from the one below it (visits).

That's the whole idea. The sections below are optional: open one when you want to know why the listing looks the way it does.

## Go deeper: Why do the numbers on the left sometimes skip?

Each instruction starts with a single byte, its **opcode**, that says which operation to perform. The numbers on the left are **byte offsets**: where each instruction starts, counted in bytes from the start of the method. In score every instruction is one byte long, so they count 0 to 7.

Some instructions carry a few more bytes after the opcode. Change the constant 2 to 100 and the compiler emits `bipush` 100, which carries the number in a second byte, so the next instruction starts two bytes later. 1000 doesn't fit in one byte; `sipush` 1000 carries two:

```text
0: iload_0           0: iload_0
1: bipush  100       1: sipush  1000
3: imul              4: imul
4: ireturn           5: ireturn
```

When javap shows a jump in the offsets, an instruction carried extra bytes. A number too large for two bytes, such as 100000, can't travel inside the instruction at all; the next puzzle shows where it lives.

## Go deeper: Why do most names start with i?

The first letter is a **type letter**: i for int, l for long, a for a reference (puzzle 2). The JVM doesn't work out types while it runs; the compiler picks the instruction for the type. A long is 8 bytes and needs two slots: a method that takes one long uses local slots 0 and 1 for it, and the long counts twice towards the stack's depth.

```java
static long big(long visits) {
    return visits + 100000;
}
```

```text
static long big(long);
  Code:
     0: lload_0
     1: ldc2_w        #7        // long 100000l
     4: ladd
     5: lreturn
```

## Go deeper: What else does the class file record?

It records how deep the stack can get and how many local slots the method uses, so a frame can be set up before its first instruction runs. javap's verbose option prints them: score shows stack=2, locals=3. The compiler computed that depth by walking the same list you just walked.

The instructions describe an execution model. As puzzle 1 said, a runtime may run the same method differently, for example translated to machine instructions, the processor's own instructions that it runs directly, as long as the result is the one this model gives.

A Kotlin function written at the top of a file becomes a static method of a class named after the file (Score.kt becomes a class named `ScoreKt`). The instructions for score are the same whether you write it in Kotlin or Java. Puzzle 8 reads more of what Kotlin compiles to.

## Run it yourself

You need a JDK (it brings javac, java and javap) and, for the Kotlin puzzles, kotlinc. One way on macOS or Linux is SDKMAN!, a small installer for both: after installing it from sdkman.io, run sdk install java and sdk install kotlin. Or download them by hand: a JDK build from your vendor of choice, and the Kotlin compiler zip from Kotlin's GitHub releases, adding its kotlinc/bin folder to your path. Check with javac -version and kotlinc -version. This course used JDK 21 and kotlinc 2.2.21.

Save this as Score.java:

```java
public class Score {
    static int score(int visits, int stars) {
        int total = visits * 2 + stars;
        return total;
    }
    static long big(long visits) {
        return visits + 100000;
    }
    public static void main(String[] args) {
        System.out.println(score(3, 4));
    }
}
```

Then:

```sh
javac -d out Score.java
javap -classpath out -c Score
javap -classpath out -v Score
```

Before running the javap commands, write down the instruction list you expect for score, and how deep the stack gets (the -v output prints it as stack=). Then open the first Go deeper section, change the constant 2 to 100 and predict the new offsets.

## Check yourself

- A method returns visits - stars. Which instruction list computes it?::*`iload_0`, `iload_1`, `isub`||`iload_1`, `iload_0`, `isub` >> The value pushed first is the left-hand side; this list computes stars - visits. >> the-building-block||`isub`, `iload_0`, `iload_1` >> The inputs must be on the stack before the instruction that uses them runs. >> s2::The first value pushed sits deeper and is the left-hand side.
- Why does the bytecode for (visits + stars) * 2 need no brackets?::*The order of the instructions already says which operation runs first||The JVM reads the brackets from the source file when it runs the method >> The JVM runs the class file; the source isn't consulted (puzzle 0). >> the-building-block||The JVM always adds before it multiplies >> For visits * 2 + stars the same JVM multiplies first, because `imul` comes first. >> s4::The compiler turned the precedence into the order of the list.
- The caller runs score(3, 4) and then score(5, 1). What is in local slot 2 when the second call starts?::*Nothing yet, until its own `istore_2` runs||10, left over from the first call >> Each call gets a fresh frame with its own locals (puzzle 1). >> s5::A local slot belongs to one call's frame; the second call fills its slot 2 with 11.

## Sources

- [JVM specification, 2.6.2 Operand Stacks](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-2.html#jvms-2.6.2) ("Each frame (§2.6) contains a last-in-first-out (LIFO) stack known as its operand stack. The maximum depth of the operand stack of a frame is determined at compile-time"; "Other Java Virtual Machine instructions take operands from the operand stack, operate on them, and push the result back onto the operand stack."; "a value of type long or double contributes two units to the depth")
- [JVM specification, 2.6.1 Local Variables](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-2.html#jvms-2.6.1) ("A value of type long or type double occupies two consecutive local variables.")
- [JVM specification, 2.11 Instruction Set Summary](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-2.html#jvms-2.11) ("A Java Virtual Machine instruction consists of a one-byte opcode specifying the operation to be performed, followed by zero or more operands supplying arguments or data that are used by the operation.")
- [JVM specification, 2.11.1 Types and the Java Virtual Machine](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-2.html#jvms-2.11.1) ("the instruction type is represented explicitly in the opcode mnemonic by a letter: i for an int operation, l for long, s for short, b for byte, c for char, f for float, d for double, and a for reference")
- [JVM specification, 6.5 istore_&lt;n&gt;](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-6.html#jvms-6.5.istore_n) ("The value on the top of the operand stack must be of type int. It is popped from the operand stack, and the value of the local variable at &lt;n&gt; is set to value.")
- [The javap command (JDK 21)](https://docs.oracle.com/en/java/javase/21/docs/specs/man/javap.html) ("-c Prints disassembled code, for example, the instructions that comprise the Java bytecodes, for each of the methods in the class."; "-verbose or -v Prints additional information about the selected class.")
- [Kotlin docs: Calling Kotlin from Java](https://kotlinlang.org/docs/java-to-kotlin-interop.html) ("Kotlin represents package-level functions as static methods.")
- [SDKMAN! usage](https://sdkman.io/usage/) ("sdk install java") and [Kotlin docs: command-line compiler](https://kotlinlang.org/docs/command-line.html) ("To install the Kotlin compiler via SDKMAN!, run the following command in the terminal: sdk install kotlin"; "Unzip the standalone compiler into a directory and optionally add the kotlinc/bin directory to the system path.")
- The bytecode listings were produced in this session with javac and javap from OpenJDK 21.0.12 and kotlinc 2.2.21.
