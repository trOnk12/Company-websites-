# A second caller can detect a broken deadline

Start with [the two timelines](https://pachulski.dev/course/system-design/19-map-deadline.html). On a phone, open [the captured HTTP run](hop-deadline-output.txt) and cover the lines starting with Dan. Use the first two map rows to predict his two replies.

## Run it yourself

Save [hop_deadline.py](hop_deadline.py) and open a terminal in its directory. Python 3.12 and 3.13 were exercised on Linux. Only the standard library and local connections to 127.0.0.1 are needed. The script starts two short-lived server processes on ports chosen by the operating system. All data is temporary.

```sh
python3 hop_deadline.py --next --rounds 3
```

Cara asks the gateway for east. Time zero is when the gateway begins handling Cara’s request. It gives the entire request 1,000 ms and spends about 600 ms picking a route in the two slow cases. Reading east needs another 650 ms. Which service is still busy at 1,050 ms?

Dan goes directly to the map service for north. The second client uses the start time, so it can issue the request independently of Cara’s response. If the single read slot is occupied, the service immediately sends 503 with the word “busy”. If Dan gets the slot, north takes 100 ms and he gets 200. This makes the availability test independent of the gateway’s own worker count.

## Read the evidence

Observed in the first round, in milliseconds from gateway entry. Each row uses fresh processes. “East ended” records the last clock check before releasing the slot. The subsequent attempt to acquire it provides separate evidence of actual availability.

| Run | Gateway route | Map time left on arrival | East ended | Cara received | Dan checked the slot | Dan received |
| --- | ---: | ---: | --- | --- | --- | --- |
| reset | 600.2 | 1,000.0 | finished at 1,251.9 | 504 at 1,000.9 | busy at 1,051.2 | 503 at 1,051.5 |
| shared | 600.3 | 398.0 | stopped at 1,000.1 | 504 at 1,000.8 | acquired at 1,050.9 | 200 at 1,151.5 |
| healthy | 100.3 | 898.2 | finished at 751.9 | 200 at 753.2 | acquired at 1,051.0 | 200 at 1,151.6 |

In the shared run, why are 398.0 ms left when routing took only 600.3 ms? The map handler starts at 602.0. Setting up and sending that local call took roughly 1.7 ms after routing. The service subtracts all elapsed time. The browser model makes that trip instantaneous.

- **reset** omits the header. The map service starts its own one-second timer. The gateway decides 504 and still collects east’s late 200. Closing a connection plays no part in stopping the read.
- **shared** passes the original end time in the lab’s private `X-Lab-Deadline-Ns` field. The map checks it between short waits. The map reports 503 with “stopped” to the gateway. The gateway’s own decision for Cara is 504. The two responses have different recipients.
- **healthy** uses the same limit and shortens the route. It catches a false repair that always stops the work. Cara and Dan must both receive the expected map.

## Break the repair

```sh
python3 hop_deadline.py --next --break-repair
```

This runs the shared case with only the header removed. Predict the number on Cara’s phone and whether north can start. The check must exit with status 1 and report that the map completed instead of stopping. Find Dan’s 503. Re-run the first command without the fault. All nine cases should pass. Omitting `--next` tests just Cara and the two services.

A message about missing the test window means the timing assumption failed. Repeat on a quiet machine. The checks reject a run in which Dan arrives too late to test the difference. They also require the actual reply bodies, clock values, read outcome and slot observations to agree. The outer eight-second guard prevents a stuck lab from being mistaken for a request deadline.

## Where the rule stops working

- The HTTP requests, process boundaries, contention and clock readings are real. Sleeping stands in for route selection and map reads. A database operation may require an explicit cancellation request and cleanup before its connection can be used again. Try the [database experiment](http-cancel.md).
- All processes use the same host clock. Two computers need not agree on the origin of monotonic time. The raw integer here is meaningful only in this lab. Use the deadline support of the actual transport across hosts, account for time in transit and leave a margin to send a reply.
- A deadline marks the gateway’s decision boundary. A client can receive the response later. The map’s last clock reading and the exact instant of releasing a lock also differ. This is a fixed schedule with one slot. It establishes no general latency or throughput improvement.
- For a transfer test, set Dan to 1,025 ms and choose “Slow reply” in the [browser exercise](https://pachulski.dev/course/system-design/19-map-deadline.html#find-the-interval). Predict which request gets a map even though the east read succeeds. Then design a trace for a remote database and a gateway with more than one route.

## Sources

[Google SRE, Addressing Cascading Failures](https://sre.google/sre-book/addressing-cascading-failures/) · [gRPC deadlines](https://grpc.io/docs/guides/deadlines/) · [Python monotonic clock](https://docs.python.org/3/library/time.html#time.monotonic_ns) · [HTTP 504](https://www.rfc-editor.org/rfc/rfc9110.html#section-15.6.5)
