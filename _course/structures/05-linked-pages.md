---
title: How many storage blocks does a receipt range need?
short: Jump to the first match and follow the neighbours
summary: A driver asks for all receipts from minute 50 through minute 80. Decide which blocks the app needs to read and where it can stop.
takeaway: A B+ tree uses separators to reach the first matching leaf. Following ordered links then returns a range without restarting a search for each key.
---

## The problem

The driver followed the fastest route through the graph and found the exit. Now she asks for receipts in time order, including both ends of a time window. A hash table can find a receipt with an exact number, but the next tray need not contain the next time. Assume one receipt per minute in this example. Storage returns one fixed-size block at a time. Call that block a **storage page**.

## See it

```diagram linked-pages
```

## The building block

A **B-tree** is a balanced search tree. Each node, a group of keys and links, can lead to many children. Every bottom node, called a **leaf**, is the same number of steps from the root. A **B+ tree** keeps the data entries at the bottom. Here the upper pages contain only directions and the bottom pages link to their neighbours.

At the top, separators 40 and 70 mean “below 40”, “40 up to but excluding 70” and “70 or above”. Equality goes right in this convention. For 50, visit the middle page. Skip 40, return 50 and 60, then follow the next link to 70 and 80. Stop at 80 because keys here are unique and the upper bound is inclusive.

This took three distinct pages including the root. An upper bound of 60 takes two. A page already in memory need not cause a physical read. When testing a slow history screen, count page visits separately from returned rows and physical reads.

Why so many children? If a node holds 100 outgoing links, two full branching levels can address 10,000 bottom pages. After the initial descent, the remaining work grows with the pages scanned and results copied. Within one page a binary search can skip keys before the start.

## Go deeper: What happens when the middle page fills?

Give each bottom page room for three entries. Insert 55 among 40, 50 and 60. Split the four entries into [40, 50] and [55, 60], connect both neighbours and add separator 55 above. A full parent may split too. A missing link can make a range skip 55 even though an exact lookup finds it.

- What changes if two receipts share minute 60?::Use a second key such as receipt number to break ties. Include all entries at minute 60 before stopping an inclusive scan.

## The analogy

The garage register has a contents sheet listing the first minute on each sheet. Look up the start once and turn sheets until you reach the last requested minute.

## Check yourself

- Which page receives a lookup for exactly 70?::The page starting with 40 >> The upper bound of the middle page excludes 70. >> the-building-block||The page containing 10 >> The first separator is already smaller. >> s3||*The page starting with 70::Equality follows the right-hand branch here.
- Why link the bottom pages?::*To continue an ordered scan||To avoid storing the keys in order >> Without order the stopping rule fails. >> the-building-block||To keep the root permanently in memory >> Links say where to read next, not what stays in memory. >> s3::The next page continues the range directly.
- A driver asks for 51 through 69. Which entries are returned?::50 and 60 >> The first entry must be at least 51. >> the-building-block||*Only 60||60 and 70 >> The first larger value is a stopping signal. >> s3::Find the first eligible value and stop once the next exceeds 69.

## Sources

- [PostgreSQL, B-tree implementation](https://www.postgresql.org/docs/current/btree.html) — “a doubly-linked list of pages”
- [Carnegie Mellon, tree indexes, slides 39–40](https://15445.courses.cs.cmu.edu/fall2023/slides/08-trees.pdf) — follow the leaf split and new parent separator.
