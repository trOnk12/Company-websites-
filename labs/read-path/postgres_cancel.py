#!/usr/bin/env python3
"""Verify query cancellation and connection reuse on disposable PostgreSQL 17."""

import argparse
from concurrent.futures import ThreadPoolExecutor
import secrets
import time

import psycopg
from psycopg import errors, pq


LOCK_READ = "SELECT 'west', pg_advisory_xact_lock(%s)"
ACTIVITY = """
    SELECT state, wait_event_type, wait_event
    FROM pg_stat_activity
    WHERE pid = %s
"""


def require(condition, reason):
    if not condition:
        raise RuntimeError(reason)


def wait_for_activity(observer, pid, expected):
    deadline = time.monotonic() + 4
    while time.monotonic() < deadline:
        activity = observer.execute(ACTIVITY, (pid,)).fetchone()
        if activity == expected:
            return
        time.sleep(0.02)
    raise RuntimeError(f"Expected backend {pid} to show {expected}, last seen: {activity}")


def read_west(connection, key):
    return connection.execute(LOCK_READ, (key,)).fetchone()[0]


def run(dsn, skip_rollback):
    # All three connections use TCP. The lock exists only during this drill.
    with (
        psycopg.connect(dsn, connect_timeout=4) as holder,
        psycopg.connect(dsn, connect_timeout=4) as worker,
        psycopg.connect(dsn, connect_timeout=4, autocommit=True) as observer,
    ):
        require(all(conn.info.hostaddr for conn in (holder, worker, observer)),
                "Supply a TCP host such as host=127.0.0.1 in the connection string.")
        pid = worker.info.backend_pid
        key = secrets.randbits(62)
        holder.execute("SELECT pg_advisory_xact_lock(%s)", (key,))
        # A safety limit bounds cleanup even if the cancellation path fails.
        worker.execute("SET LOCAL statement_timeout = '15s'")

        with ThreadPoolExecutor(max_workers=1) as executor:
            started = time.monotonic()
            pending = executor.submit(read_west, worker, key)
            wait_for_activity(observer, pid, ("active", "Lock", "advisory"))
            print(f"Before cancellation: backend {pid} is active and waiting for the advisory lock")
            require(observer.execute("SELECT 'east'").fetchone() == ("east",),
                    "Independent session was unable to read while west waited")
            print("Independent connection read east while west was waiting")
            worker.cancel_safe(timeout=4)
            print("Driver returned from sending a cancellation request")
            try:
                pending.result(timeout=5)
            except errors.QueryCanceled as error:
                require(error.sqlstate == "57014", "Unexpected cancellation SQLSTATE")
                require(time.monotonic() - started < 12,
                        "Could not distinguish cancellation from the 15-second safety timeout")
                print("The original query ended with SQLSTATE 57014 before the safety timeout")
            else:
                raise RuntimeError("The original query returned a result instead of cancelling")

        require(worker.info.transaction_status == pq.TransactionStatus.INERROR,
                "Expected the explicit transaction to be in the failed state")
        wait_for_activity(observer, pid, ("idle in transaction (aborted)", "Client", "ClientRead"))
        print("Observer sees the same backend idle in an aborted transaction")

        # Finish the holder so a new west request can acquire the same lock.
        holder.rollback()
        if not skip_rollback:
            worker.rollback()
        try:
            repaired = read_west(worker, key)
        except errors.InFailedSqlTransaction as error:
            require(skip_rollback and error.sqlstate == "25P02",
                    "Connection reuse unexpectedly failed after rollback")
            print("Without rollback: the new request failed with SQLSTATE 25P02")
            worker.rollback()
            repaired = read_west(worker, key)
        else:
            require(not skip_rollback, "Expected immediate reuse without rollback to fail")

        require(repaired == "west", "The replacement query returned the wrong region")
        require(worker.execute("SELECT pg_backend_pid()").fetchone() == (pid,),
                "The replacement query used a different database session")
        print(f"After rollback: the same backend {pid} returned west")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("dsn", help="e.g. 'host=127.0.0.1 dbname=course_lab'")
    parser.add_argument("--skip-rollback", action="store_true", help="try reusing the failed transaction first")
    args = parser.parse_args()
    run(args.dsn, args.skip_rollback)
