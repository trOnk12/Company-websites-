#!/usr/bin/env python3
"""Reproduce a slow but correct feed and two writers contending on one bookmark."""
import argparse
import concurrent.futures
import json
import math
import os
import statistics
import sys
import threading
import time
import uuid

import psycopg
from psycopg import sql

ROWS = 200_000
RARE = 2_000
SCOPES = {"rare": "WHERE owner_id = 99", "common": "WHERE owner_id = 1", "global": ""}
QUERIES = {key: "SELECT id, sort_key, revision FROM feed " + where
           + " ORDER BY sort_key DESC, id DESC LIMIT 20" for key, where in SCOPES.items()}
UPDATE = "UPDATE feed SET revision = revision + 1, sort_key = sort_key + 1 WHERE id = %s RETURNING revision, sort_key"


def connect(dsn, schema):
    conn = psycopg.connect(dsn, autocommit=True, connect_timeout=5)
    conn.execute(sql.SQL("SET search_path TO {}, pg_catalog").format(sql.Identifier(schema)))
    conn.execute("SET default_transaction_isolation = 'read committed'")
    conn.execute("SET statement_timeout = '15s'")
    return conn


def expected(scope, revision):
    last = RARE if scope == "rare" else ROWS
    return [(i, i + revision if i == ROWS else i, revision if i == ROWS else 0)
            for i in range(last, last - 20, -1)]


def inspect(conn, query, params=()):
    top = conn.execute("EXPLAIN (ANALYZE, BUFFERS, WAL, FORMAT JSON, TIMING OFF) " + query,
                       params).fetchone()[0][0]
    root = top["Plan"]
    def walk(node):
        yield node
        for child in node.get("Plans", []):
            yield from walk(child)
    return {"indexes": sorted({n["Index Name"] for n in walk(root) if "Index Name" in n}),
            "shared_visits": root.get("Shared Hit Blocks", 0) + root.get("Shared Read Blocks", 0),
            "shared_reads": root.get("Shared Read Blocks", 0),
            "wal_records": root.get("WAL Records", 0),
            "wal_fpi": root.get("WAL FPI", 0),
            "wal_bytes": root.get("WAL Bytes", 0)}


def sizes(conn):
    return dict(conn.execute("SELECT indexrelid::regclass::text, pg_relation_size(indexrelid) "
                             "FROM pg_index WHERE indrelid = 'feed'::regclass ORDER BY 1").fetchall())


def write(conn):
    return conn.execute(UPDATE, (ROWS,)).fetchone()


def prove_blocking(observer, a, b):
    # A owns the row lock until it commits. Prove that B actually waits for A,
    # rather than inferring a lock from elapsed time.
    a.execute("BEGIN")
    try:
        assert write(a) == (1, ROWS + 1)
        with concurrent.futures.ThreadPoolExecutor(max_workers=1) as pool:
            future = pool.submit(write, b)
            deadline = time.monotonic() + 5
            blocked = False
            try:
                while time.monotonic() < deadline and not future.done():
                    blockers = observer.execute("SELECT pg_blocking_pids(%s)",
                                                (b.info.backend_pid,)).fetchone()[0]
                    if a.info.backend_pid in blockers:
                        blocked = True
                        break
                    time.sleep(0.01)
                assert blocked, "Did not observe B waiting for A"
                assert observer.execute(QUERIES["global"]).fetchall() == expected("global", 0)
            finally:
                a.execute("COMMIT")
            assert future.result(timeout=15) == (2, ROWS + 2)
    finally:
        if a.info.transaction_status != psycopg.pq.TransactionStatus.IDLE:
            a.execute("ROLLBACK")
    assert observer.execute(QUERIES["global"]).fetchall() == expected("global", 2)
    return {"B_blocked_by_A": True, "visible_revision_while_A_uncommitted": 0,
            "revision_after_both_commits": 2}


def stats(samples):
    ordered = sorted(samples)
    return {"samples": len(ordered), "p50_ms": round(statistics.median(ordered), 3),
            "p95_ms": round(ordered[math.ceil(0.95 * len(ordered)) - 1], 3),
            "max_ms": round(ordered[-1], 3)}


def run(dsn, schema, args):
    names = ("writer-A", "writer-B", *SCOPES)
    with connect(dsn, schema) as admin:
        admin.execute("CREATE TABLE feed (id int PRIMARY KEY, owner_id int NOT NULL, "
                      "sort_key bigint NOT NULL, revision int NOT NULL)")
        admin.execute("INSERT INTO feed SELECT i, CASE WHEN i <= %s THEN 99 ELSE 1 END, i, 0 "
                      "FROM generate_series(1, %s) AS i", (RARE, ROWS))
        admin.execute("CREATE INDEX feed_time ON feed (sort_key DESC, id DESC)")
        if args.layout == "both":
            admin.execute("CREATE INDEX feed_owner ON feed (owner_id, sort_key DESC, id DESC)")
        admin.execute("ANALYZE feed")
        # Inspect the first pass, then repeat; neither guarantees a cold OS cache.
        first = {scope: inspect(admin, q) for scope, q in QUERIES.items()}
        warmed = {scope: inspect(admin, q) for scope, q in QUERIES.items()}
        initial_sizes = sizes(admin)
        settings = {key: admin.execute(sql.SQL("SHOW {}").format(sql.Identifier(key))).fetchone()[0]
                    for key in ("server_version", "shared_buffers", "fsync", "full_page_writes",
                                "synchronous_commit", "checkpoint_timeout", "max_wal_size")}
        clients = {}
        try:
            clients = {key: connect(dsn, schema) for key in names}
            blocking = prove_blocking(admin, clients["writer-A"], clients["writer-B"])
            start_lsn = admin.execute("SELECT pg_current_wal_insert_lsn()").fetchone()[0]
            durations = {key: [] for key in names}
            start = time.monotonic()
            late = 0
            checkpoint_ms = None
            interval = args.interval_ms / 1000
            with concurrent.futures.ThreadPoolExecutor(max_workers=len(names)) as pool:
                for step in range(args.rounds):
                    target = start + step * interval
                    delay = target - time.monotonic()
                    if delay > 0:
                        time.sleep(delay)
                    if time.monotonic() > target + interval:
                        late += 1
                    before = 2 + step * 2
                    barrier = threading.Barrier(len(names), timeout=15)
                    def client(name):
                        conn = clients[name]
                        barrier.wait()
                        tick = time.perf_counter()
                        if name.startswith("writer-"):
                            value = write(conn)
                        else:
                            value = conn.execute(QUERIES[name]).fetchall()
                        return value, (time.perf_counter() - tick) * 1000
                    futures = {name: pool.submit(client, name) for name in names}
                    result = {name: future.result() for name, future in futures.items()}
                    revisions = sorted(result[name][0] for name in names[:2])
                    assert revisions == [(before + j, ROWS + before + j) for j in (1, 2)], revisions
                    for scope in SCOPES:
                        actual = result[scope][0]
                        assert actual in [expected(scope, before + j) for j in (0, 1, 2)], (scope, step, actual)
                    for name, (_, elapsed) in result.items():
                        durations[name].append(elapsed)
                    if args.checkpoint_midway and step + 1 == args.rounds // 2:
                        tick = time.perf_counter()
                        admin.execute("CHECKPOINT")
                        checkpoint_ms = round((time.perf_counter() - tick) * 1000, 3)
            elapsed = time.monotonic() - start
            end_lsn = admin.execute("SELECT pg_current_wal_insert_lsn()").fetchone()[0]
            wal = int(admin.execute("SELECT pg_wal_lsn_diff(%s, %s)", (end_lsn, start_lsn)).fetchone()[0])
            final_revision = 2 + 2 * args.rounds
            with connect(dsn, schema) as fresh:
                # Check all rows, not just the first page or its count.
                all_rows = fresh.execute("SELECT id, owner_id, sort_key, revision FROM feed ORDER BY id").fetchall()
                assert all_rows == [(i, 99 if i <= RARE else 1, i + final_revision if i == ROWS else i,
                                     final_revision if i == ROWS else 0) for i in range(1, ROWS + 1)]
                after = {scope: inspect(fresh, q) for scope, q in QUERIES.items()}
            # One additional statement, outside the paced workload. EXPLAIN executes it.
            probe = inspect(admin, UPDATE, (ROWS,))
            assert admin.execute(QUERIES["global"]).fetchall() == expected("global", final_revision + 1)
            budget = (after["rare"]["indexes"] == ["feed_owner"] and after["rare"]["shared_visits"] <= 64
                      and after["global"]["indexes"] == ["feed_time"] and after["global"]["shared_visits"] <= 64)
            return {"layout": args.layout, "rows": ROWS, "rare_rows": RARE, "settings": settings,
                    "first_plans": first, "warm_plans": warmed, "after_plans": after,
                    "index_bytes_at_seed": initial_sizes, "index_bytes_after": sizes(admin),
                    "observed_lock": blocking, "rounds": args.rounds, "interval_ms": args.interval_ms,
                    "elapsed_seconds": round(elapsed, 3), "late_rounds": late,
                    "checkpoint_midway": args.checkpoint_midway, "checkpoint_ms": checkpoint_ms,
                    "clients": {name: stats(values) for name, values in durations.items()},
                    "verified_page_reads": args.rounds * 3, "verified_committed_updates": args.rounds * 2,
                    "final_rows_verified": len(all_rows), "final_revision_before_probe": final_revision,
                    "cluster_wal_bytes_during_rounds": wal, "extra_update_probe": probe,
                    "page_budget_pass": budget}
        finally:
            for conn in clients.values():
                conn.close()


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--layout", choices=("both", "time-only"), default="both")
    p.add_argument("--rounds", type=int, default=120)
    p.add_argument("--interval-ms", type=int, default=500)
    p.add_argument("--checkpoint-midway", action="store_true", help="requires a dedicated disposable server")
    args = p.parse_args()
    dsn = os.environ.get("LAB_DSN")
    if not dsn or not __debug__ or not 2 <= args.rounds <= 1200 or not 0 <= args.interval_ms <= 5000:
        p.error("Set LAB_DSN to an isolated disposable database, keep assertions on, and use valid rounds/interval.")
    if os.environ.get("LAB_DISPOSABLE_SERVER") != "yes":
        p.error("Confirm a dedicated disposable server with LAB_DISPOSABLE_SERVER=yes.")
    schema = "bookmark_contention_" + uuid.uuid4().hex
    with psycopg.connect(dsn, autocommit=True, connect_timeout=5) as admin:
        admin.execute(sql.SQL("CREATE SCHEMA {}").format(sql.Identifier(schema)))
        try:
            report = run(dsn, schema, args)
            print(json.dumps(report, indent=2), flush=True)
        finally:
            admin.execute(sql.SQL("DROP SCHEMA {} CASCADE").format(sql.Identifier(schema)))
    print("PASS: row identities, versions and competing updates." if report["page_budget_pass"]
          else "FAIL: exact rows, but read page-visit budget or index selection failed.")
    return 0 if report["page_budget_pass"] else 2


if __name__ == "__main__":
    sys.exit(main())
