---
title: Why does an idle worker watch a request wait?
short: Send the third request to a worker
summary: Route four reads and measure time spent waiting behind earlier work.
takeaway: Evenly distributed request counts can hide an uneven distribution of work.
---

## The problem

The previous puzzle changed what the service checks before it sells a ticket. Now change what the service checks before it assigns a map read.

Two workers, A and B, can each answer one request at a time. They can serve the same map. Count each read as in flight from its arrival until the caller gets an answer, including time spent waiting. Assign each arrival to a worker immediately. If that worker is busy, the request waits behind its earlier work. This model keeps the request on its assigned worker until it finishes.

| Read | Arrival | Time it needs once a worker starts |
| --- | ---: | ---: |
| 1 | 0 ms | 100 ms |
| 2 | 0 ms | 10 ms |
| 3 | 10 ms | 10 ms |
| 4 | 20 ms | 10 ms |

A starts read 1 and B starts read 2. At 10 ms read 2 finishes just as read 3 arrives. Why might read 3 still wait another 90 ms?

## See it

```diagram routing
```

## The building block

A load balancer picks a worker for each incoming request. **Round robin** means taking turns in a fixed order. With two workers the order repeats A, B, A, B. Imagine two supermarket checkouts. Sending every other shopper to the same checkout distributes shoppers evenly. A shopper with one item can still land behind a full cart.

The second rule counts outstanding requests. These are requests already assigned to a worker that have yet to finish, including the one running and any waiting. Pick the worker with the smaller count. If counts tie, pick A. At 10 ms, A has one unfinished request and B has zero. The rule only needs those counts to pick B.

## Run both routing policies

Each input pair gives arrival time and time spent doing the read in milliseconds. For example, 10 and 10 mean the request arrives at 10 ms and needs 10 ms of work. When the finish time of an assigned read equals the next arrival, count it as finished. For the new read, start at the later of its arrival and the selected worker's last scheduled finish. If read 3 starts at 100 ms, it waited 100 − 10 = 90 ms.

Choose “Round robin.” Predict the worker, start and finish of read 3, then click “Run scenario” and check its row. Switch to “Fewest outstanding requests” and make another prediction before running.

```read-path routing
```

| Rule for read 3 | Worker | Start | Finish | Wait |
| --- | --- | ---: | ---: | ---: |
| Round robin | A | 100 ms | 110 ms | 90 ms |
| Fewest outstanding | B | 10 ms | 20 ms | 0 ms |

Read 3 still takes 10 ms to run in both cases. Changing which queue it enters removes the 90 ms wait in this example.

## Go deeper: Which count can the balancer see?

A network connection can carry several requests at once. A rule that counts connections sees a different number from a rule that counts unfinished requests. If A has one connection carrying 100 reads at once and B has two carrying one read each, a least-connections policy can choose A. Check which count your actual load balancer uses. In this experiment a single model has immediate knowledge of every completion.

- Which observation would help you check the setting?::Compare per-worker active requests, connection counts and waiting times under the same burst.

## Try it

1. Select “Equal jobs, round robin.” Only read 1 changes from 100 ms to 10 ms. Predict the wait for read 3.
2. Select “Equal counts, unequal work.” Compared with the second rule's original run, only read 2 changes from 10 ms to 11 ms. At time 10, which worker wins the tie? How long does read 3 wait?

## Compare your result

In the equal-jobs scenario, both workers finish their first reads at 10 ms. A starts read 3 immediately. In the equal-counts scenario, both workers still have one request at 10 ms. A wins the tie, and read 3 waits 90 ms even though B becomes free one millisecond later. Equal counts can hide different amounts of remaining work.

Using finish times to evaluate a rule after the fact is easy in a model. A real system would have to estimate the remaining work before picking a worker. Test a new rule on the same recorded workload and keep the waiting time, time spent doing the read, and whether the reply arrived after its deadline.

## Check yourself

- At time 10, where does round robin send request three?::*A, whose first read is running||B, which just became idle >> Taking turns does not look at the queue. >> s3::The first two assignments were A and B.
- What explains a 90-millisecond wait?::The third read needs 90 milliseconds of execution >> Its own service time is ten milliseconds. >> s4||*Earlier work occupies its chosen worker::The request arrived at 10 but A became free at 100.
- What does the second policy need to observe?::*How many assigned requests still await completion||The predicted duration of each arriving read >> The experiment counts unfinished requests at dispatch. >> the-building-block::A completion changes what the next dispatch sees.

## Sources

- [NGINX · Load balancing methods](https://nginx.org/en/docs/http/load_balancing.html) — “least number of active connections”
- [Site Reliability Engineering · Load Balancing in the Datacenter](https://sre.google/sre-book/load-balancing-datacenter/) — explains how uneven work can leave otherwise usable capacity idle. The four-read schedule here is an original example.
