"""Run python3 checkpoint.py, then try 21 as the new price of A.

The two records from LiveRebuild.java are simulated. No Kafka broker runs.
The child process really exits without cleanup. A fresh connection reads
its temporary SQLite database. We do not interrupt COMMIT or cut power.
"""

import argparse
import os
import sqlite3
from contextlib import closing
from multiprocessing import get_context
from pathlib import Path
from tempfile import TemporaryDirectory


START = (7, {"A": 17, "D": 8})
EXIT_CODES = {"offset first": 41, "before commit": 42, "after commit": 43}


def expect(label, actual, expected):
    if actual != expected:
        raise AssertionError(f"{label} expected {expected}, got {actual}")


def read_view(db):
    # Each reader has sole access here. Check every row, including unexpected keys.
    rows = db.execute("SELECT next_offset FROM checkpoint").fetchall()
    expect("Checkpoint rows", len(rows), 1)
    next_offset = rows[0][0]
    prices = dict(db.execute("SELECT item, price FROM prices ORDER BY item"))
    return next_offset, prices


def save(db, offset, record, crash=None, split=False):
    item, price = record
    db.execute("BEGIN")
    moved = db.execute(
        "UPDATE checkpoint SET next_offset = ? WHERE next_offset = ?", (offset + 1, offset)
    )
    expect("Matching checkpoint rows", moved.rowcount, 1)

    if crash == "offset first" or split:
        db.execute("COMMIT")
        if crash == "offset first":
            os._exit(41)  # The price statement never runs.
        db.execute("BEGIN")  # --split-commit leaves only the price change pending.

    if price is None:
        changed = db.execute("DELETE FROM prices WHERE item = ?", (item,))
    else:
        changed = db.execute("UPDATE prices SET price = ? WHERE item = ?", (price, item))
    expect("Matching price rows", changed.rowcount, 1)

    if crash == "before commit":
        os._exit(42)
    db.execute("COMMIT")
    if crash == "after commit":
        os._exit(43)


def writer(path, records, target, crash, split):
    with closing(sqlite3.connect(path, isolation_level=None)) as db:
        expect("Starting view", read_view(db), START)
        # A crash while deleting D must follow a real, committed change to A.
        for offset in range(7, target):
            save(db, offset, records[offset])
        save(db, target, records[target], crash, split)


def show(view):
    position, prices = view
    return " ".join([str(position)] + [f"{k}={v}" for k, v in prices.items()])


def run(path, records, target, crash, split):
    with closing(sqlite3.connect(path, isolation_level=None)) as db:
        db.executescript("""
            BEGIN;
            CREATE TABLE prices (item TEXT PRIMARY KEY, price INTEGER NOT NULL);
            INSERT INTO prices VALUES ('A', 17), ('D', 8);
            CREATE TABLE checkpoint (next_offset INTEGER NOT NULL);
            INSERT INTO checkpoint VALUES (7);
            COMMIT;
        """)

    child = get_context("spawn").Process(
        target=writer, args=(path, records, target, crash, split)
    )
    child.start()
    child.join(timeout=10)
    if child.is_alive():
        child.kill()
        child.join()
        raise TimeoutError("The writer did not reach the crash point")
    expect("Writer exit code", child.exitcode, EXIT_CODES[crash])

    # Restart from disk. The only source of the replay position is the database.
    replayed = []
    with closing(sqlite3.connect(path, isolation_level=None)) as db:
        recovered = read_view(db)
        for offset in range(recovered[0], 9):
            save(db, offset, records[offset])
            replayed.append(offset)
    with closing(sqlite3.connect(path, isolation_level=None)) as db:
        final = read_view(db)

    replay = ",".join(map(str, replayed)) or "none"
    print(f"{target:<5} {crash:15} {show(recovered):15} {replay:8} {show(final)}", flush=True)
    return recovered, replayed, final


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("price", type=int, nargs="?", choices=(19, 21), default=19)
    parser.add_argument("--split-commit", action="store_true",
                        help="commit the offset separately in the repair (expected failure)")
    args = parser.parse_args()
    records = {7: ("A", args.price), 8: ("D", None)}
    updated = (8, {"A": args.price, "D": 8})
    correct = (9, {"A": args.price})
    missed_update = (8, {"A": 17, "D": 8})
    missed_delete = (9, {"A": args.price, "D": 8})
    # Check the two broken results just as strictly as the four repaired ones.
    cases = [
        (7, "offset first",  missed_update, [8],    (9, {"A": 17})),
        (7, "before commit", START,         [7, 8], correct),
        (7, "after commit",  updated,       [8],    correct),
        (8, "offset first",  missed_delete, [],     missed_delete),
        (8, "before commit", updated,       [8],    correct),
        (8, "after commit",  correct,       [],     correct),
    ]

    print(f"Simulated input at 7 A={args.price}, at 8 D=null. No Kafka broker.")
    print(f"Real writer process crashes. SQLite starts at next {show(START)}.")
    print("At    Exit point      Reopened        Replayed Final")
    with TemporaryDirectory() as folder:
        for target, crash, on_disk, offsets, end in cases:
            path = Path(folder) / f"{target}-{crash}.db"
            recovered, replayed, final = run(path, records, target, crash, args.split_commit)
            label = f"{crash} at {target}"
            expect(f"{label}, final view", final, end)
            expect(f"{label}, reopened view", recovered, on_disk)
            expect(f"{label}, replayed offsets", replayed, offsets)
    print("All six cases matched. Two reached next 9 with the wrong prices.")


if __name__ == "__main__":
    main()
