#!/usr/bin/env python3
"""Observe an old bookmark snapshot holding obsolete PostgreSQL row versions."""
import argparse
import json
import os
import re
from uuid import uuid4

import psycopg
from psycopg import sql

TUPLES = re.compile(r"tuples: (\d+) removed, (\d+) remain, (\d+) are dead but not yet removable")


def connect(dsn, schema):
    conn = psycopg.connect(dsn, autocommit=True, connect_timeout=5)
    conn.execute(sql.SQL("SET search_path TO {}, pg_catalog").format(sql.Identifier(schema)))
    conn.execute("SET statement_timeout = '15s'")
    return conn


def assert_rows(conn, rows, revision):
    actual = conn.execute("SELECT id, revision FROM feed ORDER BY id").fetchall()
    expected = [(i, revision) for i in range(1, rows + 1)]
    assert actual == expected, (actual[:5], actual[-5:], expected[:5], expected[-5:])
    return {"count": len(actual), "revision": revision, "first": actual[0], "last": actual[-1]}


def activity(observer, reader):
    row = observer.execute("SELECT state, backend_xmin::text FROM pg_stat_activity WHERE pid = %s",
                           (reader.info.backend_pid,)).fetchone()
    assert row is not None and row[0] == "idle in transaction", row
    return {"state": row[0], "backend_xmin": row[1]}


def vacuum(conn):
    messages = []

    def collect(notice):
        messages.append(notice.message_primary)

    conn.add_notice_handler(collect)
    try:
        conn.execute("VACUUM (VERBOSE, TRUNCATE FALSE, INDEX_CLEANUP ON, PROCESS_TOAST FALSE) feed")
    finally:
        conn.remove_notice_handler(collect)
    matches = [(m, TUPLES.search(m)) for m in messages if TUPLES.search(m)]
    assert len(matches) == 1, messages
    line = matches[0][1].group(0)
    removed, remain, retained = map(int, matches[0][1].groups())
    size = conn.execute("SELECT pg_relation_size('feed')").fetchone()[0]
    return {"tuple_report": line, "removed": removed, "remain": remain,
            "dead_not_removable": retained, "heap_bytes": size}


def record(stage, **facts):
    print(json.dumps({"stage": stage, **facts}), flush=True)


def run(dsn, schema, rows, batches, read_committed):
    with connect(dsn, schema) as writer, connect(dsn, schema) as reader:
        # Disable automatic table maintenance in this disposable table only.
        writer.execute("CREATE TABLE feed (id int PRIMARY KEY, revision int NOT NULL) "
                       "WITH (autovacuum_enabled = false)")
        writer.execute("CREATE INDEX feed_revision_idx ON feed (revision)")
        writer.execute("INSERT INTO feed SELECT i, 0 FROM generate_series(1, %s) AS i", (rows,))
        writer.execute("VACUUM (TRUNCATE FALSE) feed")
        settings = writer.execute("SELECT current_setting('server_version'), "
                                  "current_setting('shared_buffers'), current_setting('fsync')").fetchone()
        mode = "READ COMMITTED" if read_committed else "REPEATABLE READ"
        reader.execute("BEGIN ISOLATION LEVEL " + mode + " READ ONLY")
        first = assert_rows(reader, rows, 0)
        before = activity(writer, reader)
        assert (before["backend_xmin"] is None) == read_committed, before
        record("reader-start", mode=mode, server=settings, rows=first, activity=before)
        # Each committed batch touches a disjoint range, so every ID changes exactly once.
        for batch in range(batches):
            with writer.transaction():
                low = batch * rows // batches + 1
                high = (batch + 1) * rows // batches
                result = writer.execute("UPDATE feed SET revision = 1 WHERE id BETWEEN %s AND %s", (low, high))
                assert result.rowcount == high - low + 1
        current = assert_rows(writer, rows, 1)
        held = activity(writer, reader)
        assert held == before, (before, held)
        report = vacuum(writer)
        second = assert_rows(reader, rows, int(read_committed))
        record("vacuum-while-reader-open", batches=batches, live_rows=current,
               reader_rows=second, activity=held, vacuum=report)
        expected_retained = 0 if read_committed else rows
        assert report["dead_not_removable"] == expected_retained, report
        assert report["remain"] == rows + expected_retained, report
        if not read_committed:
            assert report["removed"] == 0, report
        # Ending the repeatable-read transaction releases its visibility horizon.
        reader.execute("COMMIT")
        ended = writer.execute("SELECT backend_xmin::text FROM pg_stat_activity WHERE pid = %s",
                               (reader.info.backend_pid,)).fetchone()[0]
        assert ended is None, ended
        repaired = vacuum(writer)
        final = assert_rows(reader, rows, 1)
        assert repaired["dead_not_removable"] == 0 and repaired["remain"] == rows, repaired
        record("vacuum-after-reader-commit", backend_xmin=ended, vacuum=repaired, final_rows=final)
        print("PASS: exact revisions and observed vacuum retention", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rows", type=int, default=200)
    parser.add_argument("--batches", type=int, default=4)
    parser.add_argument("--read-committed", action="store_true", help="compare a new snapshot at each statement")
    args = parser.parse_args()
    dsn = os.environ.get("LAB_DSN")
    if not __debug__ or not dsn:
        parser.error("Set LAB_DSN to a disposable database and leave Python assertions enabled.")
    if not 1 <= args.batches <= args.rows <= 10000:
        parser.error("Require 1 <= batches <= rows <= 10000.")
    schema = "bookmark_vacuum_" + uuid4().hex
    with psycopg.connect(dsn, autocommit=True, connect_timeout=5) as admin:
        admin.execute(sql.SQL("CREATE SCHEMA {}").format(sql.Identifier(schema)))
        try:
            run(dsn, schema, args.rows, args.batches, args.read_committed)
        finally:
            admin.execute(sql.SQL("DROP SCHEMA {} CASCADE").format(sql.Identifier(schema)))


if __name__ == "__main__":
    main()
