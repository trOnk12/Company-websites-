---
title: Two tickets in the same slot
short: Stop one driver’s renewal from changing another ticket
summary: Tickets 13 and 23 both end in 3. The first is expired and the second is valid. Can a shortcut still tell them apart?
takeaway: A hash chooses a bucket. Comparing the complete key inside that bucket protects other entries during a lookup or an update.
---

## The problem

Binary search made reads cheap, but inserting new tickets can move many entries. Try ten trays numbered 0 to 9 instead. File ticket 13 in tray 3. Now ticket 23 arrives. If the app replaces everything in tray 3, driver 13 disappears.

## See it

```diagram same-bucket
```

## The building block

Use the ticket number as the key and its status as the value. A **hash** is a number computed from a key to guide a lookup. Here we use the nonnegative ticket number itself and take the remainder after division by ten. The selected tray is a **bucket**. Different keys reaching the same bucket cause a **collision**.

Our **hash table** keeps a short list of pairs in each bucket. This is called separate chaining. To renew 23, look in bucket 3 and compare whole ticket numbers. Skip 13. Update 23 if it exists. Add a new pair only after checking every existing pair. The same rule makes a missing key safe.

```kotlin
val trays = List(10) { mutableListOf<Pair<Int, String>>() }
fun put(id: Int, status: String) {
    require(id >= 0)
    val tray = trays[id % trays.size]
    val i = tray.indexOfFirst { it.first == id }
    if (i < 0) tray.add(id to status)
    else tray[i] = id to status
}
```

If keys spread evenly and the number of buckets grows with the number of entries, expected lookup work stays O(1) for these integer keys. If all numbers end in 3, this ten-tray model can inspect every pair, O(n). Record the longest list as well as the average. One long list can explain slow reads for a single garage. Kotlin’s built-in map need not use our exact layout.

## Go deeper: Why must entries move when the table grows?

Change the divisor from 10 to 20. Ticket 13 now belongs in bucket 13, while 23 stays in bucket 3. Looking with the new rule before moving old entries can make paid tickets seem missing. A rebuild costs work even when most individual updates are cheap.

- Where does ticket 33 go after the change?::Bucket 13. Compare it with 13 there even after growing the table.

## The analogy

A numbered tray gets the attendant to the right pile. She still reads the full ticket before stamping it.

## Check yourself

- Ticket 43 arrives after 13 and 23. Which entry should it replace?::The first entry in tray 3 >> The tray narrows the search but cannot identify a ticket. >> the-building-block||*Neither existing entry||The newest entry in tray 3 >> Arrival time cannot establish key equality. >> s3::All three full numbers differ.
- Why compare complete keys during renewal?::Each number needs a sorted position >> These lists can stay in arrival order. >> the-building-block||A renewal changes the ticket number >> The example changes the status of an existing number. >> s3||*Two numbers can share a bucket::Only the matching pair should change.
- All 500 numbers end in 3. What can a failed lookup for 503 cost in this model?::*500 full comparisons||One full comparison >> Finding the tray is only the first step. >> the-building-block||About nine comparisons >> Binary search needs sorted entries and a way to jump to the middle. >> s3::Every pair in the chosen tray may have to be ruled out.

## Sources

- [Princeton, SeparateChainingHashST](https://algs4.cs.princeton.edu/code/javadoc/edu/princeton/cs/algs4/SeparateChainingHashST.html) — “This implementation uses a separate chaining hash table.”
