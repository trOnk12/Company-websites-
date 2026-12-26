---
title: Can the gate skip half the tickets?
short: Find a number in a sorted list and count the work
summary: The gate needs ticket 61. Can you prove that four of the seven tickets can be ignored after reading one number?
takeaway: Binary search discards half the remaining candidates because the list is sorted. Count both the checks and the work needed to keep the list in order.
---

## The problem

A driver scans ticket 61. Your Android app has a local copy of active ticket numbers and must decide whether to open the gate. The list is 10, 20, 30, 40, 52, 61, 75. Try reading from the left until you find 61. That takes six checks on this list. At a busy garage the same code might examine thousands of numbers for every car.

A **comparison** here means inspecting one stored number and deciding whether it is smaller, equal or larger. Count these inspections, even if your code uses two conditions to decide.

## See it

```diagram halving-the-search
```

## The building block

The list runs from low to high. The middle number is 40. Every number to its left is at most 40. If you want 61, that single fact rules out 40 and everything to its left. **Binary search** repeats this argument on the remaining portion. No values move.

For 61 the inspected numbers are 40 and 61. For 62 they are 40, 61 and 75. After 75 the interval is empty. Here is the full Kotlin loop. The upper end is excluded, so an empty array starts with both ends at zero.

```kotlin
fun containsTicket(ids: IntArray, wanted: Int): Boolean {
    var low = 0
    var end = ids.size
    while (low < end) {
        val mid = low + (end - low) / 2
        when {
            ids[mid] < wanted -> low = mid + 1
            ids[mid] > wanted -> end = mid
            else -> return true
        }
    }
    return false
}
```

With 7 entries, at most 3 inspections suffice. With 15, at most 4. With 1,023, at most 10. Each extra inspection roughly doubles the list you can handle. We write this growth as O(log n), where n is the list size and log counts repeated halving. **Big O** gives an upper bound on growth. A full scan is O(n), and reading a known array position costs O(1), independent of list length.

This assumes direct access to the middle. It also assumes the app keeps the values sorted. Append ticket 11 after 75 and a search for 11 can miss it. When a valid driver gets refused, check the order of the saved numbers before blaming the scanner.

## Go deeper: Why can a fast search still give a slow update?

In a packed array with room at the end, inserting a new smallest value shifts every occupied slot one place. Finding its position can take logarithmic work while making space still takes linear work. Count shifted entries separately from inspections.

- How many entries move if 2 arrives before seven larger values?::Seven. A free slot at the end does not create one at the front.

## The analogy

The attendant opens a numbered register in the middle. The register’s order is what lets her dismiss a whole stack of entries at once.

## Check yourself

- The sorted list doubles from 15 entries to 31. What is the new worst-case inspection count?::*Five||Eight >> Halving removes roughly half the remaining entries per check. >> the-building-block||Thirty-one >> That counts a full scan. >> s3::The remaining sizes can go from 31 to 15 to 7 to 3 to 1 to 0.
- Why can a ticket smaller than 40 be ignored when seeking 61?::It has an even position >> Position alone tells you nothing about an unordered value. >> the-building-block||*The numbers are sorted||The list has seven entries >> An odd size gives a middle but does not order the values. >> s3::Every entry before 40 is at most 40.
- Only 75 remains and the driver wants 62. What proves absence?::The first number inspected was smaller >> Larger values could still include the wanted number. >> the-building-block||The search reached a third inspection >> The count alone cannot show whether the last value matched. >> s3||*The remaining interval becomes empty::Discard 75 and there is nowhere left for 62.

## Sources

- [Java 21 Collections, binarySearch](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Collections.html) — “The list must be sorted into ascending order”
