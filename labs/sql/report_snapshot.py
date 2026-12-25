"""Reproduce a report that combines two versions of the same sale.

Use a disposable PostgreSQL 17 database via LAB_DSN. See report-snapshot.md.
Two real connections use a private schema. No sleeps or shared application rows.
"""

import argparse
import os
import secrets

import psycopg
from psycopg import IsolationLevel, sql


BEFORE = (1000, 150)
AFTER = (950, 100)


def check(name, observed, expected):
    if observed != expected:
        raise AssertionError(f"{name} expected {expected}, got {observed}")


def seed(db):
    with db.transaction():
        db.execute("DELETE FROM payments")
        db.execute("DELETE FROM refunds")
        db.execute("INSERT INTO payments VALUES (10, 500), (11, 500)")
        db.execute("INSERT INTO refunds VALUES (20, 100), (21, 50)")


def correct(db):
    # Fold one 50-cent refund into the price. The net amount remains 850.
    with db.transaction():
        check("correct payment", db.execute(
            "UPDATE payments SET cents = 450 WHERE id = 11 AND cents = 500"
        ).rowcount, 1)
        check("remove duplicate representation", db.execute(
            "DELETE FROM refunds WHERE id = 21 AND cents = 50"
        ).rowcount, 1)


def together(db):
    return db.execute("""
        SELECT (SELECT SUM(cents) FROM payments),
               (SELECT SUM(cents) FROM refunds)
    """).fetchone()


def read(db, key):
    statement = sql.SQL("SELECT SUM(cents) FROM {}").format(sql.Identifier(key))
    return db.execute(statement).fetchone()[0]


def run(writer, reader, level, first, early, broken):
    seed(writer)
    check("before", together(writer), BEFORE)
    reader.isolation_level = level
    second = "refunds" if first == "payments" else "payments"
    values = {}
    with reader.transaction():
        # A BEGIN alone does not capture the transaction's first data snapshot.
        if early:
            correct(writer)
        values[first] = read(reader, first)
        if not early:
            correct(writer)
        if not broken:
            values[second] = read(reader, second)
    if broken:
        with reader.transaction():
            values[second] = read(reader, second)

    pair = values["payments"], values["refunds"]
    check("fresh report after commit", together(reader), AFTER)
    if early:
        expected = AFTER
    elif level == IsolationLevel.REPEATABLE_READ:
        expected = BEFORE
    else:
        expected = (1000, 100) if first == "payments" else (950, 150)
    timing = "before first read" if early else "between reads"
    print(f"{level.name:16} {first:8} {timing:17} {pair} net={pair[0] - pair[1]}", flush=True)
    check("two reads", pair, expected)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--split", action="store_true",
                        help="move the second repeatable read into another transaction, expect failure")
    args = parser.parse_args()
    dsn = os.environ.get("LAB_DSN")
    if not dsn:
        parser.error("set LAB_DSN for a disposable PostgreSQL 17 database")
    with (psycopg.connect(dsn, autocommit=True) as writer,
          psycopg.connect(dsn, autocommit=True) as reader):
        check("PostgreSQL major version", writer.info.server_version // 10000, 17)
        print(f"PostgreSQL {writer.info.server_version}, psycopg {psycopg.__version__}")
        schema = sql.Identifier("till_" + secrets.token_hex(10))
        for db in (writer, reader):
            db.execute("SET statement_timeout = '10s'")
            db.execute("SET lock_timeout = '3s'")
            db.execute(sql.SQL("SET search_path = {}").format(schema))
        reader.read_only = True
        with writer.transaction():
            writer.execute(sql.SQL("CREATE SCHEMA {}").format(schema))
            for table in ("payments", "refunds"):
                writer.execute(sql.SQL("CREATE TABLE {} (id int PRIMARY KEY, cents int NOT NULL)")
                               .format(sql.Identifier(table)))
        try:
            print("One statement before and after each correction gives (1000, 150) then (950, 100).")
            for level in (IsolationLevel.READ_COMMITTED, IsolationLevel.REPEATABLE_READ):
                for first in ("payments", "refunds"):
                    for early in (False, True):
                        run(writer, reader, level, first, early,
                            args.split and level == IsolationLevel.REPEATABLE_READ)
        finally:
            with writer.transaction():
                writer.execute("DROP TABLE payments, refunds")
                writer.execute(sql.SQL("DROP SCHEMA {}").format(schema))
        print("PASS 8 schedules, same net in both committed versions")


if __name__ == "__main__":
    main()
