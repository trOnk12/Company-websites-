---
title: When is it worth calling a failing dependency again?
short: Refuse calls and admit one recovery probe
summary: Use failure replies and a quiet interval to control how many calls reach a recovering dependency.
takeaway: A circuit breaker refuses work while open and limits the probes that test recovery.
---

## The problem

The previous puzzle let callers share one storage lookup. Storage is a dependency, the part the map service relies on to answer. A later caller could start a new lookup after the first failed. Suppose those new attempts keep failing. The first failure arrives at 5 ms, the second at 10 ms, and the next caller arrives at 50 ms.

A retry budget can limit how often a caller tries again. Even if nobody retries, each new caller can still reach failing storage and occupy a worker. How can the service stop sending new work for a while and then test whether storage can answer again?

## See it

```diagram breaker
```

## The building block

A **circuit breaker** uses recent call outcomes to decide which new calls may go through. Think of an electrical switch. When it is closed, calls can pass. In this example two consecutive storage failures open the switch. New attempts receive an immediate refusal for the next 100 ms.

Once that interval ends, the next caller may send one trial call, known as a probe. The switch is half-open while waiting for that call's result. The probe's success closes it and ordinary calls can pass again. Its failure opens a new quiet interval. Other callers are refused while the one trial is underway.

A timeout tells one caller when to stop waiting. The breaker decides whether a new call may start. A trial call also needs its own time limit. Define what counts as a failure first. A correct answer of “lot full” shows storage can answer the question.

## Try a successful and a failed probe

Each time in the code is milliseconds on one local clock. The model delivers failures at 5 and 10, opens at 10 and sends a request at 50. Predict whether storage receives it. Select “Recovery probe succeeds” and click “Run scenario.” Compare 111, when the trial is still waiting for a reply, with 116. Then select “Recovery probe fails” and run again.

```read-path breaker
```

The caller at 50 is refused locally. The caller at 110 holds the one probe slot. The caller at 111 cannot start a second trial. A successful reply at 115 closes the breaker, allowing the attempt at 116. A failed reply opens it for another 100 milliseconds, until 215. The rows separate attempts from responses so the interval while the probe is unanswered stays visible.

## Go deeper: What does the simple policy leave out?

The model orders the first two calls and their replies. In a busy service older calls might still finish after the breaker opens. For example, a trial that timed out at 130 ms might reply at 131 ms. Check that the reply belongs to a trial still allowed to decide the switch's state before applying it. Each running copy of the map service keeps its own switch unless the design shares that state.

- If ten instances each admit one probe, how many probes might the dependency see?::Up to ten in that recovery interval. The one-probe rule in this fixture belongs to one instance.

## Try it

1. Select “Recovery probe never replies.” The probe begins at 110 ms. Predict the state at 116 ms and whether the next call reaches storage.
2. Select “Missing reply with a probe deadline.” The trial now has 20 ms to answer. Predict when the breaker opens again and the earliest time it can try another call. Run it and compare the rows at 130, 229 and 230 ms.

## Compare your result

The first run stays in the probing state. The missing reply leaves the one slot occupied and the caller at 116 ms is refused. In the second run that caller is still refused, and the probe deadline fires at 130 ms. The breaker counts the expiry as a failure. It refuses at 229 ms and admits a new trial at 230 ms. The new trial succeeds at 235 ms, allowing the ordinary call at 236 ms.

Here the deadline is an event injected by the test. It releases the breaker's trial slot. The storage operation may still be running, so a real implementation tracks which trial was admitted. A late reply from the expired trial must leave the newer interval alone.

## Check yourself

- What happens to the request at time 50?::*It gets a local refusal||It joins the storage queue >> An open breaker stops new dependency calls. >> s2::The quiet interval lasts until time 110.
- Why refuse the request at 111?::Its caller has a short deadline >> The fixture limits concurrent trials independently of caller deadlines. >> s3||*Another probe is already running::The half-open policy reserves one trial slot.
- When may new work enter after a successful probe?::*After its success is observed||As soon as its request is sent >> An unanswered probe has not established recovery. >> s4::The reply at 115 changes the state.

## Sources

- [Azure Architecture Center · Circuit Breaker pattern](https://learn.microsoft.com/en-us/azure/architecture/patterns/circuit-breaker) — “A limited number of requests from the application are allowed to pass through”
