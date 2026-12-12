#!/usr/bin/env python3
"""Separate time spent running, ready to run, and asleep on Linux."""

import multiprocessing
import os
from pathlib import Path
import time


CPU_BUDGET_NS = 200_000_000
SAMPLE_MARGIN_NS = 50_000_000
SCHEDSTAT = Path("/proc/self/schedstat")


def ready_wait_ns() -> int:
    # Field two accumulates time spent ready but waiting for a CPU.
    return int(SCHEDSTAT.read_text().split()[1])


def compete(cpu, ready):
    os.sched_setaffinity(0, {cpu})
    ready.send(True)
    ready.close()
    while True:
        pass


def sample(probe_cpu: int, competitor_cpu: int, sleep_seconds: float = 0):
    ctx = multiprocessing.get_context("fork")
    receive, send = ctx.Pipe(duplex=False)
    competitor = ctx.Process(target=compete, args=(competitor_cpu, send), daemon=True)
    competitor.start()
    send.close()
    try:
        if not receive.poll(3) or not receive.recv():
            raise RuntimeError("The competing process did not confirm its CPU assignment.")
        wait_before = ready_wait_ns()
        start = time.perf_counter_ns()
        if sleep_seconds:
            time.sleep(sleep_seconds)
        cpu_before = time.process_time_ns()
        while time.process_time_ns() - cpu_before < CPU_BUDGET_NS:
            pass
        workload_cpu = time.process_time_ns() - cpu_before
        elapsed = time.perf_counter_ns() - start
        ready_wait = ready_wait_ns() - wait_before
        print(
            f"probe CPU {probe_cpu}, competitor CPU {competitor_cpu}, "
            f"sleep {sleep_seconds * 1000:.0f} ms: "
            f"elapsed {elapsed / 1e6:.1f} ms, "
            f"workload CPU {workload_cpu / 1e6:.1f} ms, "
            f"ready wait {ready_wait / 1e6:.1f} ms"
        )
        return elapsed, ready_wait
    finally:
        receive.close()
        competitor.terminate()
        competitor.join(2)
        if competitor.is_alive():
            competitor.kill()
            competitor.join()
        competitor.close()


def main():
    if not hasattr(os, "sched_getaffinity") or not SCHEDSTAT.is_file():
        raise SystemExit("Use Linux with CPU affinity support and /proc/self/schedstat.")
    allowed = os.sched_getaffinity(0)
    if len(allowed) < 2:
        raise SystemExit("The drill needs two logical CPUs in the current affinity mask.")
    probe_cpu, other_cpu = sorted(allowed)[:2]
    os.sched_setaffinity(0, {probe_cpu})
    try:
        shared_elapsed, shared_wait = sample(probe_cpu, probe_cpu)
        split_elapsed, split_wait = sample(probe_cpu, other_cpu)
        sleep_elapsed, sleep_wait = sample(probe_cpu, other_cpu, sleep_seconds=0.2)
    finally:
        os.sched_setaffinity(0, allowed)

    if not (
        shared_elapsed - split_elapsed >= SAMPLE_MARGIN_NS
        and shared_wait - split_wait >= SAMPLE_MARGIN_NS
        and sleep_elapsed - split_elapsed >= 150_000_000
        and sleep_wait - split_wait < SAMPLE_MARGIN_NS
    ):
        raise SystemExit(
            "Inconclusive on this host. Repeat on idle Linux with scheduler wait accounting, "
            "two usable CPUs and enough CPU quota for both processes."
        )
    print("Confirmed: separating the CPUs reduced ready wait; sleeping raised elapsed time.")


if __name__ == "__main__":
    main()
