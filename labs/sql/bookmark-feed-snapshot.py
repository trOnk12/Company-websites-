#!/usr/bin/env python3
"""Check exact ordered bookmark exports while a disposable PostgreSQL table changes."""
import argparse
from concurrent.futures import ThreadPoolExecutor
import json
import os
import threading
import time
from uuid import uuid4

import psycopg
from psycopg import sql

# Rows use (sort_key, id): display order is both values descending.
PAGE = """
SELECT f.sort_key, f.id, m.version
FROM feed AS f CROSS JOIN feed_version AS m
WHERE f.owner_id = %s
  AND (f.sort_key, f.id) < (%s, %s)
ORDER BY f.sort_key DESC, f.id DESC
LIMIT 2
"""
START = (2**31 - 1, 2**31 - 1)
INITIAL = [(40, 4), (30, 3), (20, 2), (10, 1)]


def connect(dsn, schema):
    conn = psycopg.connect(dsn, autocommit=True, connect_timeout=5)
    conn.execute(sql.SQL("SET search_path TO {}, pg_catalog").format(sql.Identifier(schema)))
    conn.execute("SET statement_timeout = '10s'")
    return conn


def setup(conn):
    conn.execute("CREATE TABLE feed (owner_id int, id int PRIMARY KEY, sort_key int NOT NULL)")
    conn.execute("CREATE INDEX feed_order ON feed (owner_id, sort_key DESC, id DESC)")
    conn.execute("CREATE TABLE feed_version (version int NOT NULL)")
    conn.execute("INSERT INTO feed_version VALUES (0)")


def page(conn, owner, cursor):
    rows = conn.execute(PAGE, (owner, *cursor)).fetchall()
    assert len(rows) == 2 and rows[0][2] == rows[1][2], rows
    return [(sort_key, row_id) for sort_key, row_id, _ in rows], rows[0][2]


def ids(rows):
    return [row_id for _, row_id in rows]


def split_read(dsn, schema, broken, keep_b_below):
    with connect(dsn, schema) as reader, connect(dsn, schema) as writer:
        setup(writer)
        writer.execute("INSERT INTO feed VALUES (1, 4, 40), (1, 3, 30), (1, 2, 20), (1, 1, 10)")
        b_key = 25 if keep_b_below else 35
        with reader.transaction():
            mode = "READ COMMITTED" if broken else "REPEATABLE READ"
            reader.execute("SET TRANSACTION ISOLATION LEVEL " + mode + " READ ONLY")
            first, v1 = page(reader, 1, START)
            with writer.transaction():
                assert writer.execute("UPDATE feed SET sort_key = 5 WHERE id = 4").rowcount == 1
                assert writer.execute("UPDATE feed SET sort_key = %s WHERE id = 2", (b_key,)).rowcount == 1
                assert writer.execute("DELETE FROM feed WHERE id = 1").rowcount == 1
                assert writer.execute("INSERT INTO feed VALUES (1, 5, 15)").rowcount == 1
                writer.execute("UPDATE feed_version SET version = 1")
            second, v2 = page(reader, 1, first[-1])
        fresh, v3 = page(reader, 1, START)
        assert fresh == ([(30, 3), (25, 2)] if keep_b_below else [(35, 2), (30, 3)])
        assert (v1, v2, v3) == (0, int(broken), 1)
        actual = ids(first + second)
        if broken:
            assert actual == ([4, 3, 2, 5] if keep_b_below else [4, 3, 5, 4]), actual
        print(json.dumps({"mode": mode, "b_sort_key": b_key, "page_versions": [v1, v2],
                          "page_1": first, "page_2": second, "fresh_page": fresh}), flush=True)
        assert actual == ids(INITIAL), f"export changed: expected {ids(INITIAL)}, got {actual}"
        assert first + second == INITIAL, (first, second)


def paced(dsn, schema, distribution, rounds, checkpoint):
    owners = (1, 99)
    active = {1: 100_001, 99: 100_099}
    current = {owner: [(4000, active[owner]), (3000, active[owner] + 1),
                       (2000, active[owner] + 2), (1000, active[owner] + 3)] for owner in owners}
    history = [{owner: rows[:] for owner, rows in current.items()}]
    writes = []
    for version in range(1, rounds + 1):
        owner = owners[version % 2]
        incoming = 200_000 + version
        moved = (2000 + version, current[owner][2][1])
        deleted = current[owner][0]
        rows = [(5000 + version, incoming), current[owner][1], moved, current[owner][3]]
        current[owner] = rows
        history.append(dict(current))
        writes.append((version, owner, deleted[1], moved, rows[0]))

    with connect(dsn, schema) as conn:
        setup(conn)
        owner_rule = "n <= 500" if distribution == "skewed" else "n % 2 = 0"
        conn.execute(f"""INSERT INTO feed
            SELECT CASE WHEN {owner_rule} THEN 99 ELSE 1 END, n, -n
            FROM generate_series(1, 50000) AS n""")
        for owner, rows in history[0].items():
            for sort_key, row_id in rows:
                conn.execute("INSERT INTO feed VALUES (%s, %s, %s)", (owner, row_id, sort_key))
        conn.execute("ANALYZE feed")
        if checkpoint:
            conn.execute("CHECKPOINT")
        # Prime the two queries with the same starting data in every run.
        for owner in owners:
            first, _ = page(conn, owner, START)
            page(conn, owner, first[-1])
        config = conn.execute("SELECT current_setting('server_version'), "
                              "current_setting('shared_buffers'), current_setting('fsync')").fetchone()

    start = threading.Barrier(3, timeout=15)
    stopped = threading.Event()

    def write():
        try:
            with connect(dsn, schema) as conn:
                start.wait()
                at = time.monotonic()
                for version, owner, deleted, moved, added in writes:
                    time.sleep(max(0, at + version * 0.05 - time.monotonic()))
                    with conn.transaction():
                        assert conn.execute("DELETE FROM feed WHERE id = %s", (deleted,)).rowcount == 1
                        assert conn.execute("UPDATE feed SET sort_key = %s WHERE id = %s", moved).rowcount == 1
                        assert conn.execute("INSERT INTO feed VALUES (%s,%s,%s)",
                                            (owner, added[1], added[0])).rowcount == 1
                        conn.execute("UPDATE feed_version SET version = %s", (version,))
        finally:
            stopped.set()

    def read(owner):
        versions = set()
        exports = crossed = changed = 0
        with connect(dsn, schema) as conn, connect(dsn, schema) as observer:
            start.wait()
            while not stopped.is_set():
                with conn.transaction():
                    conn.execute("SET TRANSACTION ISOLATION LEVEL REPEATABLE READ READ ONLY")
                    first, v1 = page(conn, owner, START)
                    time.sleep(0.03)
                    live_second, now = page(observer, owner, first[-1])
                    assert live_second == history[now][owner][2:], (now, live_second)
                    second, v2 = page(conn, owner, first[-1])
                    assert v1 == v2 and first + second == history[v1][owner], (v1, v2, first, second)
                crossed += now > v1
                changed += live_second != second
                exports += 1
                versions.add(v1)
        assert exports >= 2 and changed >= 1 and len(versions) >= 2, (owner, exports, changed, versions)
        return {"exact_exports": exports, "versions_seen": len(versions),
                "newer_commit_seen_between_pages": crossed,
                "live_second_page_differed": changed}

    before = time.monotonic()
    with ThreadPoolExecutor(max_workers=3) as pool:
        writer = pool.submit(write)
        readers = {owner: pool.submit(read, owner) for owner in owners}
        writer.result()
        results = {owner: job.result() for owner, job in readers.items()}

    with connect(dsn, schema) as conn:
        assert conn.execute("SELECT count(*) FROM feed").fetchone()[0] == 50_008
        for owner in owners:
            first, v1 = page(conn, owner, START)
            second, v2 = page(conn, owner, first[-1])
            assert v1 == v2 == rounds and first + second == history[-1][owner]
    print(json.dumps({"distribution": distribution, "server": config[0],
                      "shared_buffers": config[1], "fsync": config[2],
                      "checkpoint_before_warming": checkpoint, "seconds": round(time.monotonic() - before, 2),
                      "commits": rounds, "inserts": rounds, "updates": rounds, "deletes": rounds,
                      "readers": results, "end_rows": 50_008}), flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--broken", action="store_true", help="use Read Committed for the forced export")
    parser.add_argument("--keep-b-below", action="store_true", help="move B to 25 instead of 35")
    parser.add_argument("--paced", choices=("skewed", "balanced"))
    parser.add_argument("--rounds", type=int, default=120, choices=range(20, 601), metavar="20..600")
    parser.add_argument("--checkpoint", action="store_true", help="issue CHECKPOINT on the disposable server")
    args = parser.parse_args()
    if not __debug__ or not os.environ.get("LAB_DSN"):
        parser.error("Use a disposable LAB_DSN and leave Python assertions enabled.")
    if (args.paced and (args.broken or args.keep_b_below)) or (args.checkpoint and not args.paced):
        parser.error("Use --broken/--keep-b-below for the forced case and --checkpoint with --paced.")
    dsn = os.environ["LAB_DSN"]
    schema = "bookmark_snapshot_" + uuid4().hex
    with psycopg.connect(dsn, autocommit=True, connect_timeout=5) as admin:
        admin.execute(sql.SQL("CREATE SCHEMA {}").format(sql.Identifier(schema)))
        try:
            if args.paced:
                paced(dsn, schema, args.paced, args.rounds, args.checkpoint)
            else:
                split_read(dsn, schema, args.broken, args.keep_b_below)
        finally:
            admin.execute(sql.SQL("DROP SCHEMA {} CASCADE").format(sql.Identifier(schema)))
    print("PASS: exact bookmarked rows and order")


if __name__ == "__main__":
    main()
