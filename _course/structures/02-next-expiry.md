---
title: Why did a renewed ticket expire?
short: Separate the next alarm from the latest ticket
summary: Ticket 13 moves from minute 5 to minute 12. The old alarm still fires at 5. Decide what the app may safely remove.
takeaway: A min heap finds the earliest scheduled event. Compare its version with the current ticket before acting, since an older alarm can still be first.
---

## The problem

The hash table can answer when ticket 13 expires. Now the app must find which ticket expires next across the whole garage. Repeatedly reading every ticket wastes work. Keeping events in time order helps, but one driver renews while an old alarm is still waiting. If the alarm closes the renewed ticket at minute 5, the gate wrongly refuses the driver at minute 6.

## See it

```diagram next-expiry
```

## The building block

Draw the earliest event at the top, the **root**. A **min heap** fills rows from left to right with up to two children beneath each event. Each parent time is at most either child time. Follow any path down and time never decreases. That makes the top the earliest, even when two siblings appear out of order.

For example, put 5 above 12 and 8. Both children are later than 5. Removing 5 moves 8 to the top, ahead of 12.

Insert by placing the event at the next free position and swapping it upwards while it is earlier than its parent. To remove the top, move the last event there and swap it down with the earlier child until the rule holds again. Each level holds twice as many places as the one above. Looking at the top costs O(1). Repair after insertion or removal costs at most O(log n) for n queued events.

A **queue** holds items waiting for a turn. A **priority queue** serves the event with the best priority first. A min heap is one way to implement it. It orders alarms, while the hash table holds the current ticket. Give every renewal a fresh version number, even if the driver later returns to the same expiry time.

At minute 5, take the earliest due alarm out. Read the current ticket. If its version differs or the ticket is gone, discard only the alarm. Otherwise expire the ticket. Keep checking while the top is due. Run the check and removal together in one serial owner so another renewal cannot slip between them. To diagnose early expiry, log the scheduled and current versions side by side.

## Go deeper: What accumulates if one driver renews a thousand times?

Leaving outdated reminders in place saves you from finding them inside the heap. It also lets queued events grow much faster than live tickets. Compare the two counts. Rebuilding the heap from current tickets can reclaim that space.

- Could you rebuild using only the earliest alarm?::No. It contains no schedule for the other live tickets.

## The analogy

An attendant reads the earliest reminder slip. Before closing the booking, she checks whether its number still matches the latest receipt.

## Check yourself

- Version 4 renews to version 5 at the same deadline. A version 4 alarm fires. What does it remove?::Both the current ticket and its alarm >> An identical time cannot identify a version. >> the-building-block||The ticket with the earliest new time >> The alarm only concerns the named version. >> s3||*Only the version 4 alarm::The current version must be handled by its own alarm.
- Why can the earliest event be found at the top?::*No child is earlier than its parent||All siblings are in increasing order >> Siblings have no ordering requirement. >> the-building-block||The last entry must be the latest >> The final occupied position need not have the largest time. >> s3::Following any path downward cannot produce an earlier time.
- The next due event is stale and another is due now. What should the app do?::Stop because the first ticket was renewed >> Another ticket may still be due. >> the-building-block||*Drop the stale event and check the top again||Expire both tickets using their alarm times >> One event is already known to be stale. >> s3::The heap supplies the next candidate and the table checks its version.

## Sources

- [Princeton, MinPQ source, the first occupied slot is 1](https://algs4.cs.princeton.edu/code/edu/princeton/cs/algs4/MinPQ.java.html) — “return pq[1];”
