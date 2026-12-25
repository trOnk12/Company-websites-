#!/usr/bin/env python3
"""A real PostgreSQL pool: cancelling a statement is not returning its connection."""

import argparse
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass
import secrets
import time

import psycopg
from psycopg import errors, pq
from psycopg_pool import ConnectionPool, PoolTimeout
import psycopg_pool

ACQUIRE_TIMEOUT = 5
ACTIVITY = """
    SELECT state, wait_event_type, wait_event
    FROM pg_stat_activity WHERE pid = %s
"""
LOCK_WAIT = ("active", "Lock", "advisory")
ABORTED = ("idle in transaction (aborted)", "Client", "ClientRead")


def require(ok, message):
    if not ok:
        raise RuntimeError(message)


def until(read, expected, label, timeout=2):
    stop = time.monotonic() + timeout
    while True:
        actual = read()
        if actual == expected:
            return actual
        if time.monotonic() >= stop:
            raise RuntimeError(f"{label}: expected {expected!r}, saw {actual!r}")
        time.sleep(0.01)


def activity(observer, pid):
    return observer.execute(ACTIVITY, (pid,)).fetchone()


def blocked_read(conn, key):
    conn.execute("SET LOCAL statement_timeout = '20s'")
    return conn.execute("SELECT pg_advisory_xact_lock(%s)", (key,)).fetchone()


def cancel_and_observe(conn, future, observer, started):
    # cancel_safe sends a request; the future's result confirms its effect.
    conn.cancel_safe(timeout=3)
    try:
        future.result(timeout=3)
    except errors.QueryCanceled as problem:
        require(problem.sqlstate == "57014", "unexpected SQLSTATE")
        require(time.monotonic() - started < 17,
                "cannot distinguish explicit cancellation from fallback timeout")
    else:
        raise RuntimeError("old query completed rather than being cancelled")
    require(conn.info.transaction_status == pq.TransactionStatus.INERROR,
            "old transaction should have failed")
    until(lambda: activity(observer, conn.info.backend_pid), ABORTED,
          "cancelled backend")
    print(f"  cancelled pid={conn.info.backend_pid}: SQLSTATE 57014, {ABORTED[0]}")


@dataclass
class Trace:
    name: str
    requested: float
    acquired: float | None = None
    finished: float | None = None
    pid: int | None = None
    value: str | None = None


def new_read(pool, name):
    trace = Trace(name, time.monotonic())
    try:
        with pool.connection(timeout=ACQUIRE_TIMEOUT) as conn:
            trace.acquired = time.monotonic()
            trace.pid = conn.info.backend_pid
            trace.value = conn.execute("SELECT 'east'").fetchone()[0]
            trace.finished = time.monotonic()
    except PoolTimeout:
        require(trace.acquired is None, "timeout happened after checkout")
        trace.finished = time.monotonic()
    return trace


def report(trace):
    end_wait = trace.acquired if trace.acquired is not None else trace.finished
    wait_ms = (end_wait - trace.requested) * 1000
    if trace.acquired is None:
        print(f"  {trace.name}: PoolTimeout acquisition={wait_ms:.1f}ms sql=not-started")
    else:
        sql_ms = (trace.finished - trace.acquired) * 1000
        print(f"  {trace.name}: pid={trace.pid} result={trace.value} "
              f"acquisition={wait_ms:.1f}ms query={sql_ms:.1f}ms")


def round_trip(pool, holder, observer, retain_lease, newcomers):
    key = secrets.randbits(62)
    holder.execute("SELECT pg_advisory_xact_lock(%s)", (key,))
    checked_out = []
    try:
        for _ in range(2):
            checked_out.append(pool.getconn(timeout=3))
        a, b = checked_out
        pid_a, pid_b = a.info.backend_pid, b.info.backend_pid
        require(pid_a != pid_b, "expected two distinct pooled PostgreSQL sessions")
        require(all(c.info.hostaddr for c in (a, b)), "use a TCP host")
        started = time.monotonic()
        with ThreadPoolExecutor(max_workers=2 + newcomers) as executor:
            old_a = executor.submit(blocked_read, a, key)
            old_b = executor.submit(blocked_read, b, key)
            for pid in (pid_a, pid_b):
                until(lambda: activity(observer, pid), LOCK_WAIT, f"pid={pid}")
                blockers = observer.execute("SELECT pg_blocking_pids(%s)", (pid,)).fetchone()[0]
                require(bool(blockers), "no observed blocker for a waiting query")
                print(f"  pid={pid} {LOCK_WAIT} blockers={blockers}")
            before = pool.get_stats().get("requests_errors", 0)
            pending = [executor.submit(new_read, pool, f"new-{i+1}")
                       for i in range(newcomers)]
            until(lambda: pool.get_stats()["requests_waiting"], newcomers, "pool queue")
            require(pool.get_stats()["pool_available"] == 0, "unexpected free connection")
            print(f"  pool_available=0 requests_waiting={newcomers}")
            cancel_and_observe(a, old_a, observer, started)
            require(pool.get_stats()["requests_waiting"] == newcomers,
                    "cancellation alone changed the queue")
            require(pool.get_stats()["pool_available"] == 0, "cancellation released a lease")
            until(lambda: activity(observer, pid_b), LOCK_WAIT, "B still waiting")
            # This independent observer is intentionally outside the application pool.
            require(observer.execute("SELECT 'east'").fetchone() == ("east",),
                    "database cannot answer an independent query")
            print(f"  after cancel: available=0 waiting={newcomers}; B still waits; "
                  "observer reads east")
            a.rollback()
            require(a.info.transaction_status == pq.TransactionStatus.IDLE,
                    "rollback did not restore transaction state")
            until(lambda: activity(observer, pid_a),
                  ("idle", "Client", "ClientRead"), "rolled back backend")
            require(pool.get_stats()["requests_waiting"] == newcomers,
                    "rollback alone changed the pool queue")
            require(pool.get_stats()["pool_available"] == 0, "rollback released a lease")
            print(f"  after rollback: backend idle; available=0 waiting={newcomers}; lease held")
            if not retain_lease:
                pool.putconn(a)
                checked_out.remove(a)
                print("  returned A before newcomer deadlines")
            else:
                print("  MUTATION: keep A checked out until newcomers expire")
            traces = [item.result(timeout=ACQUIRE_TIMEOUT + 2) for item in pending]
            for trace in traces:
                report(trace)
            errors_delta = pool.get_stats().get("requests_errors", 0) - before
            until(lambda: activity(observer, pid_b), LOCK_WAIT, "B still waiting after burst")
            if retain_lease:
                require(all(t.acquired is None and t.pid is None and t.value is None
                            for t in traces), "retained lease did not reproduce starvation")
                require(errors_delta == newcomers, "pool timeout accounting mismatch")
                pool.putconn(a)
                checked_out.remove(a)
            else:
                require(all(t.pid == pid_a and t.value == "east" for t in traces),
                        "each newcomer must use the released backend and read east")
                require(errors_delta == 0, "unexpected pool acquisition failure")
            print(f"  requests_errors_delta={errors_delta}")
            cancel_and_observe(b, old_b, observer, started)
            b.rollback()
            pool.putconn(b)
            checked_out.remove(b)
        holder.rollback()
        # Check both connections at once; a single successful query could hide a leak.
        with pool.connection(timeout=3) as first, pool.connection(timeout=3) as second:
            require({first.info.backend_pid, second.info.backend_pid} == {pid_a, pid_b},
                    "pool silently replaced a session instead of reusing both")
            require(first.execute("SELECT 1").fetchone() == second.execute("SELECT 1").fetchone() == (1,),
                    "pool recovery probe failed")
        until(lambda: pool.get_stats()["pool_available"], 2, "recovered pool")
        print(f"  recovery: both original backends usable; available=2, waiting=0")
        require(pool.get_stats()["requests_waiting"] == 0, "pool queue did not drain")
        return not retain_lease
    finally:
        # The 20s server statement timeout bounds ordinary lock-wait failure.
        # It is not a bound for network failure or a stuck client.
        for conn in checked_out:
            # putconn applies the pool's reset policy if explicit cleanup failed.
            pool.putconn(conn)
        holder.rollback()


def run(dsn, rounds, newcomers, retain_lease):
    # All data is synthetic; it creates no application tables and changes no server settings.
    with (
        psycopg.connect(dsn, connect_timeout=4) as holder,
        psycopg.connect(dsn, connect_timeout=4, autocommit=True) as observer,
        ConnectionPool(dsn, min_size=2, max_size=2, open=False,
                       kwargs={"connect_timeout": 4}) as pool,
    ):
        require(holder.info.hostaddr and observer.info.hostaddr, "use a TCP host")
        pool.wait(timeout=8)
        print(f"PostgreSQL {observer.info.server_version}; Psycopg {psycopg.__version__}; "
              f"psycopg_pool {psycopg_pool.__version__}; pool size=2")
        outcomes = []
        for i in range(rounds):
            print(f"Round {i+1}/{rounds}")
            outcomes.append(round_trip(pool, holder, observer, retain_lease, newcomers))
        require(all(outcomes), "ACCEPTANCE FAILED: newcomers expired despite completed rollback")
        print(f"PASS: {rounds * newcomers} queued reads completed on the original backends")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("dsn", help="e.g. 'host=127.0.0.1 dbname=course_lab'")
    parser.add_argument("--rounds", type=int, choices=range(1, 11), default=3)
    parser.add_argument("--newcomers", type=int, choices=range(1, 9), default=2)
    parser.add_argument("--mutate", choices=["retain-lease"])
    args = parser.parse_args()
    run(args.dsn, args.rounds, args.newcomers, args.mutate == "retain-lease")
