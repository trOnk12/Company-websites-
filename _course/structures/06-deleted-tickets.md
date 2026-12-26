---
title: Why did a deleted receipt come back?
short: Merge two files without losing evidence of a deletion
summary: A driver deletes receipt 23. After the app combines two files, the old copy reappears. Trace the lookup that brought it back.
takeaway: A deletion is a versioned result. Keep its tombstone while an older copy could still be found or a supported historical read needs it.
---

## The problem

The B+ tree in the previous puzzle changed a small group of entries for each write. Consider a different design for a stream of local receipt updates. Collect changes in memory, then write a batch in key order. Older files stay in place. If you delete a receipt by erasing its newest entry, an older file may still contain it.

## See it

```diagram deleted-tickets
```

## The building block

Each ordered batch is a **sorted run**. In our model each run has at most one record per ticket. Every change in a newer run is later than every change in the preceding run. To find the current receipt, search from newest to oldest and stop at the first matching key. Inside a run, binary search can locate the key.

A **tombstone** is a record saying that the key was deleted. An absent key means keep looking. A matching deletion means stop and report missing. They look identical on the screen but require opposite decisions inside the lookup.

Over time, more runs mean more places to search. **Compaction** combines runs. Place a finger at the first record of each of two runs. Copy the smaller key and advance that finger. For equal keys, emit the newer record and advance both. When one run ends, copy the remaining records. Each input record is consumed once, so two runs of sizes a and b take O(a + b) work.

This is a small model of a **log-structured merge tree**, also called an **LSM tree**. Real engines may choose the newest record by sequence number across overlapping files. A write log can protect edits that have not yet reached a sorted file. Batching saves scattered updates but repeatedly copying records costs storage bandwidth. To investigate a resurrected receipt, list the matching records in version order before and after the merge.

## Go deeper: Can you ever discard the deletion?

In a current-only store, if the merge includes all older copies of 23 and hides them all, it can omit 23 entirely. A reader entitled to an older snapshot, a view at an earlier time, may still need the old version. Use the store’s retention rules before dropping history.

- Does merging the two newest files prove the oldest file lacks 23?::No. Check the remaining files or keep the deletion marker.

## The analogy

The garage clerk keeps dated correction sheets. A crossed-out ticket on Friday overrides Monday’s original. Losing Friday’s correction while keeping Monday’s sheet revives the charge.

## Check yourself

- Three files hold a deletion, no match and an old receipt, newest first. How many matches must a current lookup examine?::*One||Two >> The matching deletion already settles the current result. >> the-building-block||Zero >> The deletion itself must be read. >> s3::The first match is a complete answer.
- Why does erasing the marker too early revive the receipt?::The old file is automatically rewritten >> Losing the newer evidence changes what a read finds. >> the-building-block||*An older value becomes visible||The ticket changes its key >> The old key is still 23. >> s3::A miss allows the search to continue.
- Two runs hold [3, 8] and [4, 8]. The newer 8 is a deletion and another file may contain 8. What should the merge emit?::3 and 4 alone >> That could uncover a still older 8. >> the-building-block||3, 4 and the older value for 8 >> Equal keys must preserve the newer decision. >> s3||*3, 4 and a deletion for 8::The two fingers advance together on 8 and keep its deletion.

## Sources

- [LevelDB implementation, deletion records](https://github.com/google/leveldb/blob/main/doc/impl.md) — “Deletion markers are kept around to hide obsolete values”
