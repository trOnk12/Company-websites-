# Distributed system design practice map

The 19 puzzles share one reservation service. Each starts from a concrete decision, asks for a prediction, and gives the learner an observation that can confirm or disprove it. The worked answer should appear after the prediction. Optional depth may introduce a second tool or a production concern. The main checks should remain answerable from the main puzzle.

Use the last column to review a lesson. Ask the learner to change the stated input before they run the exercise. Require the exact result and an explanation of what caused it. Completing a teaching exercise records one demonstrated skill. The [roadmap](ROADMAP.md) tracks the additional field evidence.

| Puzzle | What the learner demonstrates | Change one thing and check the result |
| --- | --- | --- |
| [00 · The last space](00-promise.md) | Separate a request and a confirmed booking. Read a booking table one row at a time. | Swap which phone arrives first and inspect the saved booking. In SQL, change the filter to the wrong column and explain the empty answer. Restore the filter, move Ben to B13 and find only Ada for B12. |
| [01 · The concert rush](01-demand.md) | Derive arrivals per second and work in flight from a stated duration. | Compress the same demand into five minutes. Check 800 arrivals/s and 120 requests in flight under the fixed-duration assumption. |
| [02 · A lost reply](02-write-boundary.md) | Look up a committed booking through a new database connection. | Replace the marked commit with a rollback. The second connection finds no booking. |
| [03 · One winner](03-conditional-write.md) | Separate a result containing zero, an empty update result and the number of rows the write affected. Check the stored grant to tell who won. | Remove the positive-count check only from the update. Verify that the earlier count stays zero while the write stores −1. Restore the check and start with one space. Verify that one updated row now contains zero and the write count is one. |
| [04 · One identity per tap](04-retry-identity.md) | Distinguish an exact retry, a changed request and a different owner. | Change the second request to another user. The same number can identify a separate action. |
| [05 · One position in history](05-history.md) | Resume after the exact last record on a page. | Insert a newer record and change the order of an unseen one. Compare offset, time-only and pair-cursor results. |
| [06 · Read a confirmed change](06-freshness.md) | Check whether a copy has applied the caller's confirmed write. | Ask for position 42 while the copy is at 41. It is ineligible for that read. |
| [07 · Send an event after a crash](07-outbox.md) | Count event deliveries and durable effects separately. | Remove duplicate handling and see a uniqueness error. Move the published mark early and observe a missing effect. |
| [08 · Drain an overloaded queue](08-overload.md) | Account for arrivals, completions, waiting work and refusals. | End retries at second 70. Predict the queue at seconds 75 and 120. |
| [09 · One hot lot](09-partitioning.md) | Calculate load on the busiest owner rather than the average. | Double the owner count while keeping the west key fixed. Its owner still receives 700 requests. |
| [10 · A split among members](10-consensus.md) | Distinguish writing locally, majority confirmation and surviving history. | Let an isolated member acknowledge its entry. Identify the client promise that the repaired history loses. |
| [11 · A late payment](11-payment.md) | Separate seat ownership, charge success and refund completion. | Move the charge before expiry. Explain why the refund obligation disappears in this schedule. |
| [12 · One slow request](12-diagnosis.md) | Split elapsed time into waiting, query and response intervals. | Change only the time at which the request gets a connection. Diagnose the new trace with the same 950 ms total. |
| [13 · Recover the right receipts](13-recovery.md) | Verify restored ID-and-amount pairs and reconcile a verified later sale. | Fix the receipt ID and leave a wrong amount. Both directions still report a difference. |
| [14 · Two tickets, one chair](14-design-review.md) | Check the exact event, seat and active status behind a valid total. | Cancel Ada before Ben arrives. A new ticket can be active while Ada's cancelled row stays in history. |
| [15 · Choose the worker](15-routing.md) | Calculate waiting time separately from the work done on the request. | Increase read 2 by one millisecond under the second policy. Account for the tie and the returning 90 ms wait. |
| [16 · Share one lookup](16-coalescing.md) | Count requests, storage calls and results for each lot. | Keep one failed promise. The later west request fails without making a fresh storage call. |
| [17 · Give storage a quiet interval](17-circuit-breaker.md) | Decide when to refuse, allow one trial and resume work. | Give a missing probe 20 ms. Confirm the failure at 130 ms and the next trial at 230 ms. |
| [18 · End one caller's wait](18-waiter-deadlines.md) | Track each caller and the shared read independently. | Let both callers' deadlines expire. Reproduce and repair old-read cleanup that drops a newer entry. Then try reusing a PostgreSQL connection immediately after cancellation, and verify that rollback restores it. |

The [final project](practicum.json) combines the write and read paths. Keep the predictions, observed results and the decision they justify. The learning examples cover fixed schedules. Open field evidence includes a real load balancer under replayed traffic, trial expiry during concurrent production requests, and a storage operation that can actually stop when its final caller leaves.
