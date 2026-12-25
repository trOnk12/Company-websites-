#!/usr/bin/env python3
"""Move one competitor and measure a request handler's own Linux runqueue wait."""

import argparse
import multiprocessing
import os
from pathlib import Path
import platform
import socket
import threading
import time


COUNT = 4_000_000
MS = 1_000_000  # nanoseconds


def require(condition, reason):
    if not condition:
        raise SystemExit(reason)


def schedstat(path):
    # Cumulative running time and ready-to-run wait, both in nanoseconds.
    running, waiting, _ = map(int, path.read_text().split())
    return running, waiting


def serve(channel, cpu, wrong_tid):
    """Keep the same native thread for every request on this private Unix socket."""
    with channel:
        os.sched_setaffinity(0, {cpu})
        tid = threading.get_native_id()
        observed = os.getpid() if wrong_tid else tid
        path = Path(f"/proc/self/task/{observed}/schedstat")
        channel.send(b"ready")
        while request := channel.recv(128):
            number, count = map(int, request.split())
            running, waiting = schedstat(path)
            start = time.monotonic_ns()
            cpu_start = time.thread_time_ns()
            total = 0
            for value in range(1, count + 1):
                total += value
            used = time.thread_time_ns() - cpu_start
            wall = time.monotonic_ns() - start
            end_run, end_wait = schedstat(path)
            reply = (number, count, total, tid, path.parent.name, wall, used,
                     end_run - running, end_wait - waiting)
            channel.send(" ".join(map(str, reply)).encode())


def compete(control):
    """Stay runnable until the client signals completion, at most two seconds."""
    with control:
        while control.poll(5):
            cpu = control.recv()
            if cpu is None:
                return
            os.sched_setaffinity(0, {cpu})
            deadline = time.monotonic() + 2
            start = time.process_time_ns()
            control.send("ready")
            while not control.poll():
                if time.monotonic() >= deadline:
                    return
                for _ in range(10_000):
                    pass
            if control.recv() != "stop":
                return
            control.send(time.process_time_ns() - start)


def cgroup(tid):
    """Read the worker's visible v2 group. Never infer a quota from its name."""
    try:
        lines = Path(f"/proc/self/task/{tid}/cgroup").read_text().splitlines()
    except OSError:
        return None, None, None
    member = next((line[3:] for line in lines if line.startswith("0::")), None)
    if not member or not member.startswith("/") or ".." in Path(member).parts:
        return None, None, None
    group = Path("/sys/fs/cgroup") / member.lstrip("/")
    quota = throttled = None
    try:
        # A namespace or a nonstandard mount may hide the worker's actual group.
        with (group / "cgroup.threads").open() as threads:
            if not any(line.strip() == str(tid) for line in threads):
                return member, None, None
    except OSError:
        return member, None, None
    try:
        quota = (group / "cpu.max").read_text().strip()
    except OSError:
        pass
    try:
        stats = dict(line.split() for line in (group / "cpu.stat").read_text().splitlines())
        if "nr_throttled" in stats:
            throttled = int(stats["nr_throttled"])
    except OSError:
        pass
    return member, quota, throttled


def describe_group(before, after):
    def label(path):
        if path is None:
            return "unavailable"
        return "/" if path == "/" else "path-redacted"

    left, right = before[2], after[2]
    delta = "unavailable" if None in (left, right) else right - left
    print(f"  cgroup v2 {label(before[0])} -> {label(after[0])}, "
          f"cpu.max [{before[1] or 'unavailable'}] -> [{after[1] or 'unavailable'}], "
          f"nr_throttled delta={delta}")


def request(client, number, tid, cpu, control, pid, other, baseline):
    control.send(other)
    require(control.poll(3) and control.recv() == "ready", "Competitor did not start.")
    require(os.sched_getaffinity(tid) == {cpu} and os.sched_getaffinity(pid) == {other},
            "Unexpected CPU eligibility before the request.")
    before = cgroup(tid)
    client.send(f"{number} {COUNT}".encode())
    reply = client.recv(256)
    after = cgroup(tid)
    require(os.sched_getaffinity(tid) == {cpu} and os.sched_getaffinity(pid) == {other},
            "CPU eligibility changed during the request.")
    control.send("stop")
    require(control.poll(2), "Competitor did not acknowledge the stop.")
    competitor_work = control.recv()

    sequence, count, total, worker, observed, wall, used, running, wait = map(int, reply.split())
    require((sequence, count, total, worker) == (number, COUNT, COUNT * (COUNT + 1) // 2, tid),
            "Rejected reply with the wrong request, work, answer or handler.")
    print(f"request={sequence} worker_tid={worker} sampled_tid={observed} "
          f"worker_cpu={cpu} competitor_cpu={other} sum={total}")
    print(f"  wall={wall / MS:.1f} ms thread_cpu={used / MS:.1f} ms "
          f"sched_run={running / MS:.1f} ms ready_wait={wait / MS:.1f} ms")
    describe_group(before, after)
    require(observed == tid, "Rejected sample. The sampled TID differs from the handler TID.")
    require(before[:2] == after[:2] == baseline[:2], "Cgroup membership or cpu.max changed.")
    require(competitor_work > 10 * MS and used > 30 * MS and wait >= 0
            and abs(running - used) < max(15 * MS, used // 5),
            "Inconclusive. Check CPU work, load and scheduler accounting.")
    return wall, used, wait


def measure_pairs(rounds, cpu, second, reverse, measure):
    """Report separate minus shared, regardless of which request ran first."""
    order = (second, cpu) if reverse else (cpu, second)
    # A small wait difference is a valid observation. Keep measuring the
    # remaining pairs, but never let a later large difference hide it.
    inconclusive = []
    for index in range(rounds):
        print(f"Round {index + 1}")
        # Use the competitor's CPU to identify each result in either order.
        measurements = {}
        for offset, other in enumerate(order, 1):
            number = 2 * index + offset
            measurements[other] = measure(number, other)
        shared, separate = measurements[cpu], measurements[second]
        wall, used, wait = [(b - a) / MS for a, b in zip(shared, separate)]
        print(f"Separate minus shared (ms)  wall={wall:+.1f} "
              f"thread_cpu={used:+.1f} ready_wait={wait:+.1f}")
        if wait > -30:
            inconclusive.append(index + 1)
            print("Ready wait did not fall by at least 30 ms. Keep this pair.")
        elif wall <= -30:
            print("Both ready wait and elapsed time fell by at least 30 ms.")
        else:
            print("Ready wait fell by at least 30 ms. Elapsed time did not.")
    return inconclusive


def run(rounds, wrong_tid, reverse=False):
    require(hasattr(os, "sched_getaffinity") and Path("/proc/self/schedstat").is_file(),
            "Use Linux with CPU affinity and readable per-thread scheduler statistics.")
    allowed = sorted(os.sched_getaffinity(0))
    require(len(allowed) >= 2, "Two eligible logical CPUs are required.")
    cpu, second = allowed[:2]
    print(f"Linux {platform.release()}, Python {platform.python_version()}, sum 1..{COUNT}")
    if reverse:
        print("Each round starts on separate CPUs and finishes on a shared CPU.")
    context = multiprocessing.get_context("spawn")
    control, child = context.Pipe()
    competitor = context.Process(target=compete, args=(child,), daemon=True)
    competitor.start()
    child.close()
    client, server = socket.socketpair(type=socket.SOCK_SEQPACKET)
    worker = threading.Thread(target=serve, args=(server, cpu, wrong_tid))
    worker.start()
    try:
        client.settimeout(3)
        require(client.recv(128) == b"ready", "Handler did not start.")
        tid = worker.native_id
        require(tid != os.getpid(), "Expected a dedicated service thread.")
        print(f"client_pid={os.getpid()} worker_tid={tid} competitor_pid={competitor.pid}")
        baseline = cgroup(tid)

        def measure(number, other):
            return request(client, number, tid, cpu, control, competitor.pid, other, baseline)

        inconclusive = measure_pairs(rounds, cpu, second, reverse, measure)
        if not baseline[1] or baseline[1].startswith("max "):
            print("No finite worker cpu.max verified. Fixed-quota evidence remains open.")
        else:
            print("Equal finite worker cpu.max at sample boundaries. Ancestor limits untested.")
        require(not inconclusive,
                f"Inconclusive. Ready wait fell by less than 30 ms or rose in rounds {inconclusive}.")
    finally:
        client.close()
        worker.join(3)
        if competitor.is_alive():
            control.send(None)
        control.close()
        competitor.join(1)
        if competitor.is_alive():
            competitor.kill()
            competitor.join()
        competitor.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rounds", type=int, choices=range(1, 4), default=1)
    parser.add_argument("--reverse", action="store_true",
                        help="start each pair on separate CPUs and still report separate minus shared")
    parser.add_argument("--wrong-tid", action="store_true", help="sample the client as a negative control")
    args = parser.parse_args()
    try:
        run(args.rounds, args.wrong_tid, args.reverse)
    except (OSError, EOFError) as error:
        raise SystemExit(f"Inconclusive. Check procfs, CPU affinity and timeouts ({type(error).__name__}).")
