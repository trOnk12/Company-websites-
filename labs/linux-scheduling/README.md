# Is the slow job waiting for a CPU?

Run `python3 runqueue.py` on Linux with Python 3, at least two logical CPUs
available to the process, and kernel scheduler wait accounting. It needs no
packages or elevated privileges. Use a quiet host with enough CPU budget for
both processes. The drill limits only its own threads and stops the generated
competitor after each measurement.

The measured job consumes 200 ms of CPU time in every case. Before running the
script, predict whether it will finish within 300 ms, and whether time ready to
run will rise:

1. Both jobs have the same allowed CPU.
2. The competitor gets a different CPU. The measured job stays where it was.
3. Keep the two CPUs and have the measured job sleep for 200 ms before the loop.

## What we observed

Eleven repetitions on Linux 6.18.64 with Python 3.12.16 on logical CPUs 0 and 1
gave these ranges in milliseconds. Values are rounded to the script's display
precision.

| Case | Elapsed | Workload CPU | Ready-to-run wait |
| --- | ---: | ---: | ---: |
| Shared CPU | 396.0–403.8 | 200.0 | 195.9–203.8 |
| Separate CPUs | 200.0–200.4 | 200.0 | 0.0–0.4 |
| Separate CPUs and sleep | 400.1–404.7 | 200.0 | 0.0–4.5 |

Both slow cases miss the example deadline. Only the first spends roughly half
its elapsed time ready for the CPU. The last case spends about the same amount
of time asleep. With real services, a similar unexplained delay could be time
spent blocked on a lock, network I/O or another dependency. Capture evidence
for the affected thread and the specific slow interval before changing its CPU
placement.

The script compares runs with margins, since the timing varies. A report of
“Inconclusive” can indicate background load, a shared CPU quota, or unavailable
wait statistics. For a service with several threads, read the wait counter for
the thread that did the work, using `/proc/<pid>/task/<tid>/schedstat`. The
single-threaded drill measures its own process through `/proc/self/schedstat`.

## What happens if the amount of work is fixed instead?

Try the [service thread experiment](service-wait.md). Hold the sum constant and predict whether reducing ready wait by more than 100 ms saves even 30 ms of elapsed time. The [interactive report](https://pachulski.dev/course/android/chapter-read-linux-resource-evidence.html#lesson-10) uses the recorded readings. In the fault run, look for a measurement of the wrong thread.

Then [audit the claimed 8.9 ms saving](https://pachulski.dev/course/android/chapter-read-linux-resource-evidence.html#lesson-11). In the [reversed recording](service-wait-reversed.txt), identify which two CPU assignments belong together before subtracting.

## Sources

- [Linux scheduler statistics](https://docs.kernel.org/scheduler/sched-stats.html#proc-pid-schedstat) names the second field “time spent waiting on a runqueue (in nanoseconds)”.
- [The Linux v6.18 procfs implementation](https://github.com/torvalds/linux/blob/v6.18/fs/proc/base.c#L478-L492) writes the task's `run_delay` there and writes three zeros when collection is inactive.
- [Linux affinity manual](https://man7.org/linux/man-pages/man2/sched_setaffinity.2.html#DESCRIPTION) defines the CPUs on which a thread is “eligible to run”.
- [Python 3.12 time functions](https://docs.python.org/3.12/library/time.html#time.process_time) documents the process CPU clock and its exclusion of sleep.
- Arpaci-Dusseau and Arpaci-Dusseau, [*Operating Systems: Three Easy Pieces*, “Scheduling: Introduction”](https://pages.cs.wisc.edu/~remzi/OSTEP/cpu-sched.pdf), motivates holding a CPU-only workload constant while comparing elapsed completion times. This lab uses the actual Linux scheduler and changes CPU placement.
