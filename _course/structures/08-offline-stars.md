---
title: Two phones disagree about a favourite
short: Merge a removal with an unseen addition
summary: Both phones show a star for the same garage. One removes it while the other adds it again offline. Predict the result after both reconnect.
takeaway: An observed-remove set records which additions a removal saw. Merging both collections by union preserves unseen additions and prevents old messages from reviving removed tags.
---

## The problem

A tombstone in the receipt file overrides earlier records because the versions have a known order. Two disconnected phones can edit the same favourite without knowing which edit the other phone has seen. Each local copy is a **replica**. Both begin with garage Pine starred. The product rule says that removing a star cancels every addition visible on that phone. An unseen addition should survive.

## See it

```diagram offline-stars
```

## The building block

Give every new addition a unique tag, such as a persistent device identifier plus a counter that never repeats. For Pine, keep two sets. The first holds all addition tags. The second holds the tags observed and cancelled by removals. A set contains each item only once. Show the star if any addition is outside the cancelled set.

This is an **observed-remove set**. Both phones start with tag a1. Phone A removes Pine and records a1 as cancelled. Offline, phone B removes a1 and stars Pine again with fresh tag b1. To merge, take the union of additions and separately the union of removals. Union includes everything either copy contains. The result has additions {a1, b1} and removals {a1}. Only b1 survives.

This state-based design is a **conflict-free replicated data type**, or **CRDT**. Combining sets in either order gives the same members. Grouping three merges differently changes nothing. Replaying a state adds nothing twice. Once both replicas have incorporated the same changes, they agree. A disconnected phone may still be behind.

If a star flickers after reconnecting, inspect the tags before and after replay. A reused tag can make a genuine new addition look cancelled. This model keeps history, so storage can grow with the number of edits even for one garage. A favourite can use this rule. Selling the last parking space requires a separate authority to prevent two valid sales.

## Go deeper: Could the phones keep only the visible additions?

If both forget the removal of a1, a delayed copy containing a1 can bring it back. Retiring history requires a protocol that accounts for old messages and devices that might return. This teaching model keeps both sets.

- Can a phone safely forget a removal just because it has been offline for a week?::No. Time alone says nothing about what an offline peer will send.

## The analogy

The attendant staples a removal to each receipt she has seen. A receipt issued at another desk while they were disconnected carries a different number.

## Check yourself

- A sees a1 and b1 before removing Pine. B resends its old copy with b1. What appears?::A star for b1 >> The removal already names b1. >> the-building-block||Two stars for the two additions >> The display asks whether any uncancelled tag exists. >> s3||*No star::The merged removals cover both additions.
- Why create a fresh tag when starring again?::*A past removal might cover the old one||A new tag makes the message arrive sooner >> Tag identity cannot control delivery speed. >> the-building-block||Both phones must generate the same tag >> Independent additions must stay distinguishable. >> s3::A new addition needs its own identity.
- Why can this merge rule handle favourites but fail for the last space?::The merge always loses one addition >> Unseen additions survive under this policy. >> the-building-block||*Two independent additions can both survive||Replaying a message creates a second tag >> Replaying the same state adds no new tags. >> s3::Agreement after reconnecting cannot undo two earlier promises.

## Sources

- [Bieniusa and colleagues, An Optimized Conflict-free Replicated Set](https://arxiv.org/pdf/1210.3368) — “Figure 2: OR-Set: Add-wins replicated set”
