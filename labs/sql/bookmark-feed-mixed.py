#!/usr/bin/env python3
"""Compare three index layouts on permanent, disposable PostgreSQL tables."""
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

BASE = 1_000_000
BATCH = 10
EXTRA = 1_000
SCOPES = {"rare": "WHERE owner_id = 99", "common": "WHERE owner_id = 1", "global": ""}
QUERIES = {
    scope: "SELECT id, created_at, title FROM feed " + where
    + " ORDER BY created_at DESC, id DESC LIMIT 20"
    for scope, where in SCOPES.items()
}
INSERT = """INSERT INTO feed
SELECT n, CASE WHEN n <= 10000 THEN 99 ELSE 1 END,
       timestamp '2025-01-01' + (n / 4) * interval '1 second',
       'Bookmark ' || n
FROM generate_series(%s, %s) AS n"""


def connect(dsn, schema):
    conn = psycopg.connect(dsn, autocommit=True, connect_timeout=10)
    conn.execute(sql.SQL("SET search_path TO {}, pg_catalog").format(sql.Identifier(schema)))
    conn.execute("SET default_transaction_isolation = 'read committed'")
    conn.execute("SET statement_timeout = '60s'")
    return conn


def walk(plan):
    yield plan
    for child in plan.get("Plans", []):
        yield from walk(child)


def inspect(conn, query):
    top = conn.execute("EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON, TIMING OFF) " + query).fetchone()[0][0]
    root = top["Plan"]
    nodes = list(walk(root))
    return {
        "indexes": sorted({n["Index Name"] for n in nodes if "Index Name" in n}),
        "nodes": [n["Node Type"] for n in nodes],
        "shared_visits": root.get("Shared Hit Blocks", 0) + root.get("Shared Read Blocks", 0),
        "execution_ms": round(top["Execution Time"], 3),
    }


def tail(last):
    return list(range(last, last - 20, -1))


def ids(conn, scope):
    rows = conn.execute(QUERIES[scope]).fetchall()
    assert len(rows) == 20
    assert all(row[2] == f"Bookmark {row[0]}" for row in rows)
    return [row[0] for row in rows]


def percentiles(values):
    ordered = sorted(values)
    return {
        "samples": len(values),
        "p50_ms": round(statistics.median(ordered), 3),
        "p95_ms": round(ordered[math.ceil(0.95 * len(ordered)) - 1], 3),
    }


def mixed(dsn, schema, rounds):
    barrier = threading.Barrier(4, timeout=90)

    def client(kind):
        durations = []
        try:
            with connect(dsn, schema) as conn:
                for r in range(1, rounds + 1):
                    last = BASE + r * BATCH
                    barrier.wait()
                    start = time.perf_counter()
                    if kind == "write":
                        count = conn.execute(INSERT, (last - BATCH + 1, last)).rowcount
                        assert count == BATCH
                    else:
                        actual = ids(conn, kind)
                        expected = [tail(10_000)] if kind == "rare" else [tail(last - BATCH), tail(last)]
                        assert actual in expected, (kind, r, actual, expected)
                    durations.append((time.perf_counter() - start) * 1000)
                    barrier.wait()
            return percentiles(durations)
        except BaseException:
            barrier.abort()
            raise

    with concurrent.futures.ThreadPoolExecutor(max_workers=4) as executor:
        futures = {kind: executor.submit(client, kind) for kind in (*SCOPES, "write")}
        return {kind: future.result() for kind, future in futures.items()}


def variant(dsn, schema, layout, rounds, mutate):
    has_time = layout in ("time-only", "both")
    has_owner = layout in ("owner-only", "both") and not (mutate and layout == "both")
    with connect(dsn, schema) as conn:
        conn.execute("""CREATE TABLE feed (
            id bigint PRIMARY KEY, owner_id int NOT NULL,
            created_at timestamp NOT NULL, title text NOT NULL
        )""")
        assert conn.execute(INSERT, (1, BASE)).rowcount == BASE
        if has_time:
            conn.execute("CREATE INDEX feed_time ON feed (created_at DESC, id DESC)")
        if has_owner:
            conn.execute("CREATE INDEX feed_owner ON feed (owner_id, created_at DESC, id DESC)")
        conn.execute("ANALYZE feed")
        assert conn.execute("SELECT relpersistence FROM pg_class WHERE oid = 'feed'::regclass").fetchone()[0] == "p"
        before = {scope: inspect(conn, q) for scope, q in QUERIES.items()}
        for scope in SCOPES:
            assert ids(conn, scope) == tail(10_000 if scope == "rare" else BASE)
        sizes = dict(conn.execute("""SELECT indexrelid::regclass::text,
            pg_relation_size(indexrelid) FROM pg_index
            WHERE indrelid = 'feed'::regclass ORDER BY 1""").fetchall())
    latencies = mixed(dsn, schema, rounds)
    last = BASE + rounds * BATCH
    # Fresh connection proves that successful writes really became visible.
    with connect(dsn, schema) as conn:
        assert conn.execute("SELECT count(*), max(id) FROM feed").fetchone() == (last, last)
        assert ids(conn, "global") == tail(last)
        assert ids(conn, "rare") == tail(10_000)
        # EXPLAIN ANALYZE executes the insert: the extra rows actually commit.
        plan = conn.execute("EXPLAIN (ANALYZE, BUFFERS, WAL, FORMAT JSON, TIMING OFF) " + INSERT,
                            (last + 1, last + EXTRA)).fetchone()[0][0]["Plan"]
        wal = {k: plan[k] for k in ("WAL Records", "WAL FPI", "WAL Bytes")}
        assert conn.execute("SELECT count(*), max(id) FROM feed").fetchone() == (last + EXTRA, last + EXTRA)
    return {"plans": before, "index_bytes_at_seed": sizes, "mixed_clients": latencies,
            "extra_insert_wal": wal, "final_count": last + EXTRA}


def main():
    if not __debug__:
        sys.exit("Run without -O: assertions enforce the lab checks.")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rounds", type=int, default=24, choices=range(8, 101), metavar="8..100")
    parser.add_argument("--mutate", choices=["missing-owner-index"])
    args = parser.parse_args()
    dsn = os.environ.get("LAB_DSN")
    if not dsn:
        parser.error("Set LAB_DSN to a dedicated disposable PostgreSQL database.")
    results = {}
    with psycopg.connect(dsn, autocommit=True, connect_timeout=10) as admin:
        print("PostgreSQL:", admin.execute("SHOW server_version").fetchone()[0], flush=True)
        for layout in ("time-only", "both", "owner-only"):
            schema = "bookmark_lab_" + uuid.uuid4().hex
            admin.execute(sql.SQL("CREATE SCHEMA {}").format(sql.Identifier(schema)))
            try:
                results[layout] = variant(dsn, schema, layout, args.rounds, args.mutate)
                print(layout, json.dumps(results[layout], indent=2), flush=True)
            finally:
                admin.execute(sql.SQL("DROP SCHEMA {} CASCADE").format(sql.Identifier(schema)))
    # Structural budgets are deliberately independent of wall-clock speed.
    rare = results["both"]["plans"]["rare"]
    global_plan = results["both"]["plans"]["global"]
    assert rare["indexes"] == ["feed_owner"] and rare["shared_visits"] <= 64, (
        "FAIL: scoped feed needs owner-first access within 64 shared page visits", rare)
    assert global_plan["indexes"] == ["feed_time"] and global_plan["shared_visits"] <= 64, (
        "FAIL: global feed needs time-first access within 64 shared page visits", global_plan)
    assert results["time-only"]["plans"]["rare"]["shared_visits"] > 64
    assert results["owner-only"]["plans"]["global"]["shared_visits"] > 64
    print("PASS: exact pages, committed rows and both access budgets")


if __name__ == "__main__":
    main()
