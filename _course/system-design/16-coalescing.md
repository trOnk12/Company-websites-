---
title: Can two cache misses share one read?
short: Share one pending map read
summary: Make overlapping requests for the same reading share the work and observe how a failed read propagates.
takeaway: Sharing a pending result by key removes duplicate work while that result is being fetched.
---

## The problem

In the routing puzzle you chose where a read would wait. Keep the destination fixed here. Two drivers ask the same running copy of the map service for the west lot. Both arrive before the first answer comes back. A third driver asks that copy of the service for east.

The map cache has no usable saved answer for either lot. An answer past its freshness limit would force the same decision as an empty cache. It can start one lookup in storage for every request. Can it give each driver the correct answer with fewer lookups?

## See it

```diagram coalescing
```

## The building block

A cache keeps a completed answer for later use. **Request coalescing** lets callers that need the same answer share work that is still underway. Picture two people at a counter asking when the same train leaves. The clerk starts one lookup and gives its answer to both. Someone asking about another train needs a separate lookup.

The first west caller finds no unfinished lookup for west. The service starts one and puts an entry for it in a table of pending lookups. Pending means the work has started and the result is still outstanding. The key is the lot name in this exercise. The value is a promise, a program object that will eventually hold an answer or a failure.

The second west caller finds that entry and waits for the same result. The east caller looks under a different key and starts a separate read. When the west lookup ends, both west callers receive its outcome. Remove the entry whether it succeeds or fails. A request arriving after cleanup can start a fresh lookup.

## Trace the pending reads

The program starts west, west and east before allowing any of those lookups to finish. It counts every call sent to its test storage. It never saves completed answers. The last row is a fourth caller, asking for west after the first three have finished. It starts another lookup when the pending entry was cleared. The call counts include all calls so far.

Select “Independent reads.” Predict the two storage counts for the burst, then run it. Change to “Share reads for each lot” and repeat with the same three requests.

```read-path coalescing
```

| Scenario | West calls in burst | East calls in burst | Later west reply | West calls after later read |
| --- | ---: | ---: | --- | ---: |
| Independent reads | 2 | 1 | Map | 3 |
| Share reads for each lot | 1 | 1 | Map | 2 |
| Shared west read fails | 1 | 1 | Map | 2 |

In the failure run only the first west lookup fails. Both west callers receive that failure and east still gets its map. By the time the later west request arrives, the test storage can answer again. Cleanup lets the new request receive that fresh result.

## Go deeper: What belongs in the sharing key?

Suppose the public map shows only free spaces, while an attendant can also see reserved names. A key containing only the lot would combine requests for different answers. Build the key from every input that changes what callers may see, or share only the public part after checking access. Giving one caller a shorter deadline can end that caller's wait while the other caller still needs the shared result.

- What happens if two running copies each keep their own pending table?::Separate copies can start one storage read each for the same lot.

## Try it

Select the scenario that keeps the failed promise. Only cleanup changes. Before running it, predict how many west calls reach storage in the later row and which reply that driver receives.

## Compare your result

The later read finds the old promise containing a failure. It fails again without calling the recovered storage. The west count stays at one. Switch back to “Shared west read fails” and confirm that the west count becomes two and the later caller succeeds.

This table tracks work while it runs. A completed-answer cache answers a different question about how long an old answer can be reused. Next consider what happens when every new storage lookup starts failing.

## Check yourself

- Which two requests share storage work?::East and west on the same worker >> Different lots need different data. >> s2||*The overlapping reads for west::Their requested result and the time of their pending lookup coincide.
- If the shared west read fails, who sees the failure?::*Both waiting west callers||Only the first west caller >> Both await the same result. >> trace-the-pending-reads::Sharing includes the outcome of failure.
- Why remove the entry when the lookup succeeds or fails?::To make each duplicate call run immediately >> Removing during the fetch would defeat sharing. >> the-building-block||*To let a later caller try again::A later read should be able to start fresh work.

## Sources

- [Go singleflight · Package overview](https://pkg.go.dev/golang.org/x/sync/singleflight) — “a duplicate function call suppression mechanism”
