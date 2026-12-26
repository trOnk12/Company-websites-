---
title: The shorter route takes nine minutes
short: Decide when a route is final
summary: A driver can take two ramps in nine minutes or three ramps in four. Change one travel time and decide when the app can stop searching.
takeaway: Dijkstra finalises the cheapest current candidate when all weights are nonnegative. A destination can improve after discovery, so do not finish when first adding it.
---

## The problem

Breadth-first search found A to B to E in two moves. Now A to B takes one minute and B to E takes eight. Through C and D the three ramps take two, one and one. The number beside a ramp is its **weight**, the cost paid for using it. The driver wants the lowest sum.

## See it

```diagram fastest-route
```

## The building block

Use **Dijkstra**’s algorithm. Keep the cheapest known time for each junction and a min heap of candidate arrivals. Start at A with time zero. Each turn, take the earliest candidate out. If its time no longer equals the best known time, skip it like an old expiry alarm.

A gives B at 1 and C at 2. B comes out first and offers E at 9. That is a real route. Leave it waiting. C offers D at 3. D offers E at 4. Record 4 and push another entry for E. The entry at 4 comes out before the one at 9. Now it is safe to stop. If you continued, you would skip the stale 9.

Why is removal decisive? Every path to an unsettled place has to cross out of the places already finalised. We offered those crossings when we visited them. The cheapest waiting time cannot be beaten by taking a more expensive crossing and adding only nonnegative times.

For a reproducible route bug, log each offer and each removal separately. Finishing on the first offer prints 9 instead of 4. Keep the previous junction on each improvement to recover directions. Use a wide enough integer type for totals and check overflow if costs can be large.

With R reachable ramps, at most R improvements follow the initial insertion. A heap that keeps stale entries can grow to O(R + 1) entries. Each insertion or removal costs at most O(log(R + 2)). For identical positive weights, the simpler queue from the previous puzzle avoids that overhead.

## Go deeper: Why exclude negative weights?

Imagine A to E costs 2, A to B costs 5 and B to E costs minus 6 as a credit. Removing E at 2 now ends the search too early. The later route costs minus 1. The proof depended on extending a route never reducing its cost.

- Is a ramp costing zero a problem?::No. A free ramp can tie the best time but cannot reduce the cost of the path so far.

## The analogy

The attendant pins proposed arrival times to a board. A second slip for the same driver can arrive earlier. She checks the current booking before accepting the next slip.

## Check yourself

- Make B to E cost 4. What is the fastest total?::Five minutes via B >> One plus four costs more than two plus one plus one. >> the-building-block||*Four minutes via C and D||Three minutes via C and D >> Three counts ramps rather than their minutes. >> s3::The longer walk still saves one minute.
- Why keep searching after the first offer of E at 9?::The oldest offer must be confirmed twice >> A second offer is not required for a valid result. >> the-building-block||Every possible walk must be listed >> Nonnegative costs give a safe stopping point earlier. >> s3||*A cheaper arrival can still be waiting::The heap still contains C at 2.
- Which earlier check lets the planner ignore E at 9 after recording 4?::*Compare the queued value with the current one||Mark the first discovery permanent >> That rule needs equal costs. >> the-building-block||Check only that E is a known junction >> Both offers name the same junction. >> s3::Like an outdated ticket alarm, a once valid candidate can become stale.

## Sources

- [NetworkX, weighted search](https://networkx.org/documentation/stable/reference/algorithms/shortest_paths.html) — “General-purpose choice for non-negative weights”
