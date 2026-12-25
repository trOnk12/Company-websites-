# Whose clock changed?

A team moves a competing job to a different logical CPU. The ready wait falls by almost 119 ms. Can the team claim that the calculation got at least 30 ms faster?

Try the [interactive report](https://pachulski.dev/course/android/chapter-read-linux-resource-evidence.html#lesson-10) first. On a phone, use the [saved run](service-wait-output.txt) to check the report against the original observations.

## A quick decision

In the first pair on Linux 6.18.64 the same worker adds the integers from 1 through 4,000,000 twice. Each time the answer is 8,000,002,000,000. The client also checks the request number, count and identity of the worker. Compare one row at a time.

| Clock in milliseconds | Competitor on the same logical CPU | Competitor moved | Before minus after |
| --- | ---: | ---: | ---: |
| Ready to run but waiting | 118.9 | 0.0 | 118.9 |
| Running on the worker’s CPU clock | 120.1 | 234.8 | −114.7 |
| Elapsed inside the calculation | 238.9 | 234.8 | 4.1 |

The trace prints “Separate minus shared”. The report shows a saving as shared minus separate, so −4.1 in the trace means 4.1 ms saved. The worker spent much less time waiting, but it used more CPU time for the same answer. The calculation finished only 4.1 ms sooner. The next two pairs saved 3.5 and 4.2 ms. None clears the 30 ms goal. On another host both measures might improve. The observations do not explain why CPU cost rose.

Compare [the earlier single-job experiment](README.md). That loop stops after consuming a prescribed amount of CPU time. Here the number of additions is fixed. Those are different things to hold constant.

## Would the conclusion survive a second run?

Use the [repeat trace](service-wait-repeat.txt). A browser regression run was active on the host. CPU topology, competing work and any group limit were uncontrolled. The program and arithmetic target stayed the same. Take the second pair first. The calculation took 269.4 ms before and 217.7 ms after. Saving 51.7 ms clears the goal. Would you promise 30 ms on every calculation?

Check all three pairs. The savings were 31.2, 51.7 and 0.5 ms. Ready wait still fell by more than 100 ms in each. This second run rules out both shortcuts. Seeing one success cannot guarantee the improvement every time. Seeing the original three misses cannot establish that the change never helps.

## Reproduce the measurement

Save [service_wait.py](service_wait.py) on Linux with Python 3.12, two eligible logical CPUs, Unix sockets and readable scheduler wait accounting. Open a terminal in its folder. The experiment uses the standard library. It sets CPU eligibility only for its own worker and short-lived competitor and leaves machine limits unchanged.

```sh
python3 -u service_wait.py --rounds 3
```

1. The client and a worker thread exchange request and response messages through a private socket pair. A separate process competes for CPU time. The worker stays on the first eligible logical CPU. The competitor shares it for the first request of a pair and moves to the second for the next. Two logical CPUs may share hardware.
2. The worker reads its own scheduler counters just before and just after the calculation. The first field counts time running. The second counts time ready but waiting. Subtract the initial counter from the final one and divide by 1,000,000 to convert nanoseconds to milliseconds.
3. Independently, the worker measures its own CPU time and elapsed time around the arithmetic loop. The comparison excludes request parsing and response transmission. Scheduler snapshots cover a slightly wider interval. Displayed values are rounded after collection. A displayed 0.0 can hide a tiny wait.
4. Predict which changes reach 30 ms before reading the summary lines. The script checks whether a clearly measurable drop in ready wait occurred. It reports separately whether elapsed time fell by the same threshold. A passing run can show that the proposed speedup failed.

An inconclusive run can result from background load, unavailable accounting or the two placements having similar waits. Record the measurements and the failed condition. Do not select only runs that support a speedup.

## Reverse the order

Try [the phone report](https://pachulski.dev/course/android/chapter-read-linux-resource-evidence.html#lesson-11). A reviewer claims that putting the programs on different CPUs saved 8.9 ms. If you have Linux, run the same calculation with the competitor on the other CPU first.

```sh
python3 -u service_wait.py --rounds 3 --reverse
```

Open [the recording](service-wait-reversed.txt) at round 3. Cover the summary line. In request 5, the worker can run on CPU 0 and the competitor on CPU 1. In request 6, both can run only on CPU 0. Which request is the old configuration, even though we ran it second?

| Measurement | Request 5, apart | Request 6, shared | Saving when moving apart |
| --- | ---: | ---: | ---: |
| Elapsed | 236.8 | 227.9 | −8.9 ms |
| Waiting while ready | 2.1 | 114.7 | 112.6 ms |
| Thread CPU | 234.6 | 113.2 | −121.4 ms |

Request 6 is the reference. Changing to request 5 adds 8.9 ms. The summary in the recording always subtracts shared from apart. It prints +8.9 ms because it reports the change in duration. The phone report subtracts apart from shared because it reports time saved. The two signs describe the same slowdown.

Do this independently for round 1. The displayed CPU times give 107.9 − 212.8 = −104.9 ms saved. The program subtracts the full readings and rounds at the end, so the printed change is +104.8 ms. Use the same precision when comparing calculations.

The program labels readings by the competitor’s CPU. Reversing the trial order leaves the subtraction intact. If ready wait drops by less than 30 ms, the script keeps that observation, completes the other pairs and exits with an inconclusive result listing the affected rounds. An invalid thread identity or a changed group limit still stops the test immediately.

Try deleting a placement label in the report. SQL [CASE](https://sqlite.org/lang_expr.html#the_case_expression) chooses the matching branch for each row. Neither label matches a question mark. Without an `ELSE` branch, the result is `NULL`. Recover the order from the two CPU assignments before restoring the label. Guessing the order can reverse a real result.

This is a test of the report’s arithmetic. Runs on the host took place at different times under different background loads. The reversed run alone cannot tell us whether the order influenced the measurements.

### Would you approve the change now?

A colleague sends [two more runs](service-wait-both-orders.txt) from a session with browser tests in progress. Start with the first two requests. Which time is shared? Did this pair clear the target? Decide whether to approve a promise of at least 30 ms saved on **every** calculation.

Request 2 is shared. Subtract 233.7 from 310.1 to find a saving of 76.4 ms. This time all three apart-first pairs saved at least 30 ms. So did all three shared-first pairs. These six successes cannot erase the earlier slowdown. They also cannot establish that the browser tests caused a change. We did not isolate background load, CPU topology or limits. For a deployment decision, alternate the order under a known workload and measure the complete request from the client.

For a repeatable check of the arithmetic, save [test_service_wait.py](test_service_wait.py) next to [service_wait.py](service_wait.py) and run `python3 test_service_wait.py`. It supplies invented wait differences of 29, 30 and 40 ms in both orders. Only the first misses the threshold. The test checks that we still see the next two pairs. The real measurements above come from the Linux worker.

## A false zero

Which thread did the work? The program can deliberately measure the main thread while it waits for the worker’s reply.

```sh
python3 -u service_wait.py --wrong-tid
```

The check must reject the sample with exit 1. In the saved fault run, worker 12 consumed 116.5 ms of CPU time, yet the sampled counters for thread 9 showed zero running time and zero ready wait to the displayed precision. Both threads belong to one process. A process ID alone cannot distinguish them.

For the repair, remove the option. The worker reads its native thread ID and uses that ID in the path. Read twice while the same worker is alive. Linux can reuse IDs after a thread exits.

```python
import threading
from pathlib import Path

tid = threading.get_native_id()
path = Path(f"/proc/self/task/{tid}/schedstat")
running_ns, waiting_ns, slices = map(int, path.read_text().split())
```

Check that the sampled ID matches the handler. Then compare the change in the first field with the thread CPU clock. Agreement within a measurement tolerance is an additional check that you sampled the right work.

## Remaining evidence

The captured run reports the same visible group path at both boundaries. This machine did not expose a readable group CPU limit or count of throttled periods. Missing counters do not mean zero throttling. On a host with a known finite cgroup v2 CPU limit, capture membership, `cpu.max` and the change in `nr_throttled` from `cpu.stat` for each pair. The script checks visible worker membership and the local limit at sample boundaries when available. Group counters include other threads, and a parent group may impose another limit.

Before using the result to choose a deployment, interleave both orders under known CPU topology and controlled quotas with a representative service workload. Measure the time seen by the client as well as the calculation. These pairs show why a drop in ready wait alone cannot justify a placement change.

## Read the definitions

- [Linux kernel scheduler statistics](https://docs.kernel.org/scheduler/sched-stats.html#proc-pid-schedstat) defines the running and waiting fields.
- [Linux thread directories](https://man7.org/linux/man-pages/man5/proc_tid.5.html) and [Python native thread identity](https://docs.python.org/3/library/threading.html#threading.get_native_id) connect the handler to its counters.
- [Python thread clocks](https://docs.python.org/3/library/time.html#time.thread_time_ns) and [Linux cgroup v2](https://docs.kernel.org/admin-guide/cgroup-v2.html) describe the two levels of measurement.
- SQLite’s [WITH clause](https://www.sqlite.org/lang_with.html) and [rounding function](https://www.sqlite.org/lang_corefunc.html#round) explain the four comparisons and repeat query.
- Remzi and Andrea Arpaci-Dusseau, [Operating Systems: Three Easy Pieces, Scheduling Introduction](https://pages.cs.wisc.edu/~remzi/OSTEP/cpu-sched.pdf), motivates declaring a completion metric and the workload assumptions before comparing schedules.
