---
title: Cara gets a 504. Why does Dan lose his map?
short: One second across two services
summary: Move Dan’s request by 25 milliseconds and find the interval when two identical timeouts have different consequences.
takeaway: Pass on the time left and make the next service enforce it. To see whether that freed capacity, check who could start work next.
---

## The problem

Last time, Cara had to wait for someone else’s map. Now it’s her turn to hold up the next driver.

Cara’s phone asks for the east map. A **gateway** receives the request and asks the map service for the answer. The gateway gives the whole request one second, or 1,000 milliseconds (ms). It spends 600 ms picking where to send the request. Reading east takes another 650 ms.

At 1,000 ms the gateway gives up. It sends Cara HTTP 504, meaning the map didn’t arrive in time. Nobody else needs east.

Dan asks the map service directly for north at 1,050 ms. It can read only one map at a time. If busy, it refuses immediately with 503. If free, it spends 100 ms reading north and returns 200 with the map. Does Cara’s 504 tell you which reply Dan gets?

## See it

```diagram map-deadline
```

## The building block

Put a finger on 600 in the diagram. That’s when the map service gets the request. Now compare two instructions.

1. “Take up to a second.” Starting at 600, the service could work until 1,600. East finishes at 600 + 650 = 1,250. For the last 250 ms, the service is making a map nobody will use.
2. “Stop at 1,000.” There are 1,000 − 600 = 400 ms left. The service checks the time while it works and stops the unfinished read at 1,000. Dan can start at 1,050.

Carrying that original end time into the next call is **deadline propagation**. The second service also has to act on it. If the read runs to completion without checking for a stop, sending the limit changes nothing. This limit belongs to east only because Cara is its last caller. Recall request coalescing, where two callers share one read. Before you interrupt that read, check whether another caller still needs the result.

Here a read releases its place the instant it ends. If a new request arrives at that exact instant, it can start. If a result reaches the gateway exactly at its deadline, the gateway times out. These are rules for our model. A real service needs time to notice a deadline, release resources and send a reply.

## The analogy

A clerk promises to hand you a map by noon. At 11:56 she takes the order to the only printer. Printing takes six minutes. “Print for up to ten minutes” and “stop at noon” give the printer different instructions. You leave at noon either way. The next person in line can tell which instruction the printer followed.

## Find the interval

Keep “Slow route” selected and move Dan to 975 ms. Predict his reply under each rule, then press “Run scenario”. The two columns compare separate runs. “Limit” is the latest time allowed for east. “Free” is when the map service actually releases its place. All times start when the gateway receives Cara’s request.

Move Dan one tick to 1,000 ms and run again. Then try 1,225 and 1,250. Find the first and last 25 ms ticks where the two rules give Dan different replies. Check Cara’s row each time.

The two calls below run the same calculation with different limits. In this browser code, “const” names a result. The function called “tryLimit” takes an end time and calculates the replies. “route” is the time the gateway has spent. “deadline” is 1,000. The complete code takes five inputs in order. They are time spent routing, time to read east, time to return the result, whether the service checks the clock, and Dan’s arrival time.

```read-path limits
```

## Go deeper: Which change actually helped?

For “Slow route”, only the original limit lets Dan in from 1,000 up to but excluding 1,250 ms. The last tick inside that interval is 1,225. From 600 until just before 1,000, both runs are busy. At 1,250 both let him in.

Set Dan back to 1,050. Try “Ignore the clock”. In the Original column the gateway still sends Cara’s deadline, but the service ignores it. Look for the two different values in the limit row and the matching times in the free row.

Now choose “Fast route”. The gateway spends only 100 ms before asking for the same 650 ms read. So far the model treats the trip back as instant. Predict Cara’s reply before running it. Finally move Dan to 1,025 ms and choose “Slow reply”. The map starts at 600 and takes just 300 ms, but its answer spends 150 ms on the way back. Follow the answer all the way to the gateway.

- How can Dan get 200 while Cara gets 504 even if east finishes successfully?::In “Slow reply”, the map service is free at 900. Dan starts at 1,025 while the answer is still travelling. It reaches the gateway at 1,050, too late for Cara. A designer can set an earlier limit for the read to leave time for the trip back.

## Go deeper: Can you prove it with two running services?

Open the [recorded requests](https://pachulski.dev/labs/read-path/hop-deadline-output.txt) on your phone. The gate is the gateway. In round one, “reset” means a fresh second. “shared” keeps the original limit. Cover Dan’s results and find the time when east completed or stopped. Predict which run can take north. Then check Dan’s actual HTTP reply.

On a computer, save [the Python experiment](https://pachulski.dev/labs/read-path/hop_deadline.py) in an empty folder as hop_deadline.py. Open a terminal there. With Python 3.12 or 3.13 installed, run the following command. It starts two local server programs and simulates the time needed to pick a route and read each map.

```sh
python3 hop_deadline.py --next
```

In the shared run, the gateway sends the end time in an extra field on the request, called a **header**. The numbers are in nanoseconds, a million per millisecond. Both programs on this computer can read the same **monotonic clock**, a clock that never runs backwards.

```python
from time import monotonic_ns as now
HEADER = "X-Lab-Deadline-Ns"
BUDGET = 1_000_000_000

# Gateway. Save this value before routing.
deadline = now() + BUDGET
headers = {HEADER: str(deadline)}

# Map service. Run this check between pieces of work.
def expired(request, start):
    header = request.headers.get(HEADER)
    limit = int(header) if header is not None else start + BUDGET
    return now() >= limit
```

The first line names the clock “now”. The gateway uses “str” to write text. The map service uses “int” to read a number. Read the line with “else” as a choice. Use the number if the field is present. If it is missing (“None”), count from “start”, when east begins. The last line checks whether time has run out. The gateway never forces the map to stop by closing the connection. In “reset” it collects the late map even after sending Cara a 504. In “shared” the map service reports 503 with “stopped” to the gateway. The gateway chooses its own 504 for Cara. Remove just the shared run’s header with the command below. The check should fail. Look for Dan’s 503 where you expected 200. Run the first command again to restore the missing field.

```sh
python3 hop_deadline.py --next --break-repair
```

Across separate computers the two clocks can count from different starting points. Passing the raw number above would be unsafe. For example, gRPC, a library for calling another service, can send the time remaining after subtracting time already spent. The receiving program still needs to stop work. See the [experiment notes](https://pachulski.dev/labs/read-path/hop-deadline.md) for what the timing proves.

- Why would a test that only checks Cara’s status accept the broken version?::Both slow runs return 504. Look for the map service stopping east and for north starting successfully before east would otherwise have finished. The last run also checks that a fast request can still succeed.

## Check yourself

- This time routing takes 450 ms. East needs 700 ms. Dan arrives at 1,100 ms. Which rule gives Dan a map?::Both rules >> A fresh second lets east run until it finishes at 1,150. Dan is 50 ms too early. >> s3||*Only the original limit||Neither rule >> East can stop at 1,000 even though finishing would take longer. >> the-building-block::The original limit frees the service at 1,000. With a fresh second it is busy until 1,150.
- The map service receives a limit of 1,000 but releases its place at 1,250. Which change could explain this in our slow route?::*It stopped checking the clock during the read||Dan arrived at 1,275 instead of 1,050 >> Dan can observe a free service later, but moving his arrival cannot change the time east ends. >> find-the-interval::Passing the end time and checking it are two separate actions.
- Now Ben also needs east. He can wait until 1,500 and shares Cara’s read. East will finish at 1,250. What preserves Ben’s chance to get the map?::End the read for both callers when Cara’s wait ends >> That would take the result away from Ben even though he still needs it. >> the-building-block||*End Cara’s wait at 1,000 and keep reading for Ben::The first example had nobody left to serve. With two callers, give the shared work its own limit that accounts for both waits.

## Sources

- [Google, Site Reliability Engineering · Addressing Cascading Failures](https://sre.google/sre-book/addressing-cascading-failures/) — “You may want to reduce the outgoing deadline a bit”
- [gRPC · Deadlines](https://grpc.io/docs/guides/deadlines/) — “gRPC converts the deadline to a timeout from which the already elapsed time is already deducted.”
- [Python · Monotonic time](https://docs.python.org/3/library/time.html#time.monotonic) — “the clock is now the same for all processes.”
- [HTTP Semantics · 504 Gateway Timeout](https://www.rfc-editor.org/rfc/rfc9110.html#section-15.6.5) — “did not receive a timely response from an upstream server”
