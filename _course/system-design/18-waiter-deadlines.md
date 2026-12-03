---
title: If one driver gives up, whose read should stop?
short: Let one caller leave a shared read
summary: Give two callers different deadlines and trace what survives the first timeout.
takeaway: One caller can stop waiting while a shared operation still serves another caller.
---

## The problem

The circuit breaker currently allows calls. Ada and Ben ask the same worker for the west map. Request coalescing gives them one pending storage read. Ada can wait 400 milliseconds. Ben can wait six seconds. Storage has not replied when Ada's time runs out. When Ada gets a timeout, is Ben still waiting? What must happen before his six-second deadline for him to receive the map?

## See it

```diagram waiter-deadline
```

## The building block

Suppose both callers start at time zero. Ada can wait until 400 ms. Ben can wait six seconds, or 6,000 ms. Storage completes at its own time. Each caller receives whichever arrives first for that caller, their deadline or the shared answer.

If storage replies after 400 ms and before six seconds, Ada has already received a timeout and Ben can still receive the map. A caller's deadline ends that caller's wait. The service can continue to use the same pending result for the other caller.

Think of two people waiting for the same printed train timetable. Ada leaves to catch a bus. Ben is still at the counter, so the clerk keeps printing. If expensive work should stop when everyone leaves, the clerk needs to know how many people remain. That is a separate policy.

## Run the two callers

The browser starts both waits and releases the deadline and storage events in a fixed order. The model advances on events instead of waiting for a real clock. Choose “Both callers reach one instance.” Predict both replies and the number of storage reads before clicking “Run scenario.”

Next choose “One caller on each instance.” Each service copy keeps its own pending table. Can the two callers still get the same replies? Predict which count changes. The final row includes a fresh read started after the first two callers and their storage work have finished.

```read-path waiters
```

The code first looks up the pending work for the lot. The last line creates a separate wait for each caller using both that result and the caller's own deadline. A later call after cleanup starts a new read because the model only keeps unfinished lookups.

Select “Both deadlines expire on one instance” for a third prediction. Just after Ben's deadline, how many callers are still waiting? Does the model remove the pending lookup at that instant or when storage finishes? Check the pending column, which counts the unfinished lookups still in the service's table.

## Try it

Does this outcome also occur across real HTTP connections? Save [the local experiment](https://pachulski.dev/labs/read-path/waiters.py) as waiters.py. Open a terminal in the folder where you saved it and run this command with Python 3. The script starts temporary servers on your computer. Each service copy keeps its own pending table.

```sh
python3 waiters.py
```

The script holds the storage response until both requests have joined their lookup. The next line waits for that existing read's result using the current caller's time limit. A successful map has HTTP status 200. If this caller runs out of time, the map service answers with 504 because it still lacks the storage reply needed to answer the request.

```python
try:
    return result.result(timeout=WAIT_SECONDS[budget])
except TimeoutError:
    return 504, "caller deadline"
```

## Compare your result

| Scenario | Ada | Ben | Storage reads for the first two callers | Total after the later lookup |
| --- | ---: | ---: | ---: | ---: |
| One service copy, Ada's deadline first | 504 | 200 | 1 | 2 |
| Separate copies, Ada's deadline first | 504 | 200 | 2 | 3 |
| One service copy, both deadlines first | 504 | 504 | 1 | 2 |

In the third browser case the pending count stays at one after Ben's deadline and falls to zero when storage replies. The native drill repeats all three cases. Its last case uses 400 ms and 800 ms to shorten the experiment. It verifies both timeouts and the unfinished entry before releasing the storage response. The service completes that read, removes the pending entry and starts another read for the later caller. The script prints the two caller statuses and how many reads started for the overlap.

A service that wants to stop unused work needs to track how many callers still need each result. Suppose a new west caller arrives as Ben leaves. If the service accepts the new caller on the same entry before it decides to stop the read, that caller still needs the result. If it has already removed the entry and started stopping the old read, the new caller needs a fresh lookup. Verify both the pending table and whether storage actually stops.

## Check yourself

- What expires when Ada's time runs out?::*Ada's wait for this result||The lifetime of Ben's lookup >> Ben has his own deadline and still needs the read. >> s2::A caller can stop waiting while shared work is pending.
- What changes after routing the callers to separate instances?::Ben must also time out >> The second instance can still return the released storage result. >> run-the-two-callers||*The storage read count::Each instance has an independent pending table.
- Why does the later lookup start fresh work?::*The pending entry was removed||A 200 response invalidates all map data >> This experiment keeps only unfinished reads. >> the-building-block::It deliberately has no completed-answer cache.

## Sources

- [Python · Future.result](https://docs.python.org/3/library/concurrent.futures.html#concurrent.futures.Future.result) — “this method will wait up to timeout seconds”
- [MDN · Promise.race](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Global_Objects/Promise/race)
