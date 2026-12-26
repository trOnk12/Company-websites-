---
title: Can the app skip this file?
short: Use a cheap rejection before an exact lookup
summary: Ten files might contain a ticket. Test a tiny summary before opening each one. Can two unrelated tickets make an absent one look familiar?
takeaway: A Bloom filter can rule out a key when any required bit is zero. All ones mean maybe. Check the exact record before making a decision.
---

## The problem

A failed receipt lookup may visit every sorted run. Keep a small summary in memory for each file. We want permission to skip some files even when the summary is too small to store every ticket number. The dangerous mistake would be skipping a file that holds the deletion of an old receipt. Try two keys, 33 and 43, against a file containing only 13 and 23.

## See it

```diagram cheap-misses
```

## The building block

A **bit** is a position that holds zero or one. A **Bloom filter** starts with all positions zero. Hash each inserted key to several positions and set them to one. Repeated positions are harmless. For this demonstration the two positions for 13 are 1 and 4. For 23 they are 2 and 5. We number positions from zero.

To test a key, compute the same positions. If any is zero, the key cannot have been inserted because insertion would have set it. With all positions set, the answer is only maybe. Ticket 33 needs 1 and 5. Both are set by other tickets. This **false positive** costs an unnecessary lookup. Check the full key in the file before showing anything.

A safe summary covers every stored key, including deletion markers. It must match the file version and use the same hash rules for writes and reads. In this example no one clears a position. A missing or untrusted summary means read the file.

Every query needs at most k position checks for k hashes. More positions cost memory. As more bits become one, fewer negative queries avoid storage. Measure how many exact lookups follow a maybe and find nothing. If almost all absent queries still open a file, the summary buys little.

## Go deeper: Why can’t I remove ticket 13 by clearing both bits?

Suppose another key also uses position 1. Clearing it for ticket 13 would rule out that other key by mistake. For immutable files, meaning files that stay unchanged, build a fresh summary when compaction writes a replacement file.

- What does a summary of all ones prove about ticket 61?::Nothing about membership. It sends every query to the exact lookup.

## The analogy

Each ticket punches two holes in a shared card. A missing hole rules out a ticket. Two matching holes can come from two different drivers.

## Check yourself

- A new key needs positions 2 and 3. Only 1, 2, 4 and 5 are set. What should happen?::Open it because 2 matches >> Every required position must be set for a maybe. >> the-building-block||*Skip this file||Declare the receipt deleted >> An absent key says nothing about files elsewhere. >> s3::The zero at 3 is enough to rule this file out.
- Why can 33 look present without an insertion?::A full key is stored at each position >> Each position holds only a zero or one. >> the-building-block||The filter sorted 33 next to 23 >> There is no ordering by key here. >> s3||*Other keys set its positions::A shared summary forgets which key set which bit.
- A file may contain a deletion for 23. Its summary says maybe. What next?::*Check the exact record in this file||Return the old receipt immediately >> A newer deletion could hide the old value. >> the-building-block||Treat maybe as a confirmed deletion >> A false positive carries no record type. >> s3::Confirm both the key and its stored action before moving to an older file.

## Sources

- [Guava 33, BloomFilter.mightContain, meaning of false](https://guava.dev/releases/33.0.0-jre/api/docs/com/google/common/hash/BloomFilter.html) — “if this is definitely not the case.”
