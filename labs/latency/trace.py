#!/usr/bin/env python3
"""Reproduce connection-pool wait and slow-query traces with one SQLite connection."""

from __future__ import annotations

import argparse
import queue
import sqlite3
import threading
import time


def open_pool() -> queue.Queue[sqlite3.Connection]:
    connection = sqlite3.connect(":memory:", check_same_thread=False)
    connection.executescript(
        """
        CREATE TABLE booking (amount INTEGER NOT NULL);
        INSERT INTO booking VALUES (7), (11);
        """
    )
    connection.create_function(
        "pause_ms", 1, lambda milliseconds: time.sleep(milliseconds / 1000) or 0
    )
    pool: queue.Queue[sqlite3.Connection] = queue.Queue(maxsize=1)
    pool.put(connection)
    return pool


def request(
    pool: queue.Queue[sqlite3.Connection],
    query_delay_ms: int,
    started: threading.Event,
    acquired: threading.Event,
    finished: threading.Event,
    measurement: dict[str, float | int],
) -> None:
    began = time.perf_counter()
    started.set()
    connection = pool.get()
    got_connection = time.perf_counter()
    acquired.set()
    try:
        total = connection.execute(
            "SELECT SUM(amount) + pause_ms(?) FROM booking", (query_delay_ms,)
        ).fetchone()[0]
        query_done = time.perf_counter()
        measurement.update(
            wait_ms=(got_connection - began) * 1000,
            query_ms=(query_done - got_connection) * 1000,
            result=total,
        )
    finally:
        pool.put(connection)
        finished.set()


def pool_wait_trace() -> list[str]:
    pool = open_pool()
    owner = pool.get()
    started, acquired, finished = (threading.Event() for _ in range(3))
    measurement: dict[str, float | int] = {}
    worker = threading.Thread(
        target=request,
        args=(pool, 5, started, acquired, finished, measurement),
        name="request-pool-wait",
    )
    worker.start()
    assert started.wait(timeout=1), "request thread did not start"
    time.sleep(0.08)
    before = (
        f"pool_wait before_release acquired={'yes' if acquired.is_set() else 'no'} "
        f"available={pool.qsize()}"
    )
    pool.put(owner)
    worker.join(timeout=1)
    assert not worker.is_alive()
    assert measurement["wait_ms"] > measurement["query_ms"] * 5
    after = (
        f"pool_wait after_release wait_dominates=yes result={measurement['result']} "
        f"available={pool.qsize()}"
    )
    pool.get().close()
    return [before, after]


def slow_query_trace() -> list[str]:
    pool = open_pool()
    started, acquired, finished = (threading.Event() for _ in range(3))
    measurement: dict[str, float | int] = {}
    worker = threading.Thread(
        target=request,
        args=(pool, 80, started, acquired, finished, measurement),
        name="request-slow-query",
    )
    worker.start()
    assert acquired.wait(timeout=1), "request did not acquire the connection"
    time.sleep(0.01)
    during = (
        f"slow_query during_query acquired={'yes' if acquired.is_set() else 'no'} "
        f"response={'complete' if finished.is_set() else 'pending'} available={pool.qsize()}"
    )
    worker.join(timeout=1)
    assert not worker.is_alive()
    assert measurement["query_ms"] > max(measurement["wait_ms"] * 5, 50)
    after = (
        f"slow_query after_query query_dominates=yes result={measurement['result']} "
        f"available={pool.qsize()}"
    )
    pool.get().close()
    return [during, after]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--scenario", choices=("all", "pool-wait", "slow-query"), default="all"
    )
    args = parser.parse_args()
    lines: list[str] = []
    if args.scenario in ("all", "pool-wait"):
        lines.extend(pool_wait_trace())
    if args.scenario in ("all", "slow-query"):
        lines.extend(slow_query_trace())
    print("\n".join(lines))


if __name__ == "__main__":
    main()
