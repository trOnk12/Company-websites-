"""Resume export 42 after a client process exits during page 2.

Python 3.10+ standard library. Fixed local pages stand in for HTTP. This tests
process exit with SQLite, without Android, network traffic or a power failure.
"""

import argparse
import multiprocessing as mp
import os
import platform
import sqlite3
from contextlib import closing
from pathlib import Path
from tempfile import TemporaryDirectory

# Each page holds (position, bookmark ID) pairs. None marks the end.
ALL = [(1, 9), (2, 8), (3, 7), (4, 6), (5, 5)]
PAGES = {0: (ALL[:2], 2), 2: (ALL[2:4], 4), 4: (ALL[4:], None)}


def check(label, actual, expected):
    if actual != expected:
        raise SystemExit(f"FAIL {label}\n  expected {expected}\n  got      {actual}")


def state(db):
    after = db.execute("SELECT resume_after FROM progress WHERE export_id = 42").fetchone()[0]
    pairs = db.execute("""SELECT position, bookmark_id FROM downloaded
                          WHERE export_id = 42 ORDER BY position""").fetchall()
    return after, pairs


def save_page(db, split=False, stop=None):
    after, _ = state(db)
    pairs, resume_after = PAGES[after]
    db.execute("BEGIN")
    db.execute("UPDATE progress SET resume_after = ? WHERE export_id = 42", (resume_after,))
    if split:
        db.commit()  # The position can now survive without its rows.
    if stop == "before rows":
        check("child before rows", state(db), (4, ALL[:2]))
        check("open transaction", db.in_transaction, not split)
        print("  Child sees position 4 before inserting 7 and 6. Exiting.", flush=True)
        os._exit(41)
    if split:
        db.execute("BEGIN")
    db.executemany("INSERT INTO downloaded VALUES (42, ?, ?)", pairs)
    db.commit()
    if stop == "after commit":
        print("  Child committed position 4 together with 7 and 6. Exiting.", flush=True)
        os._exit(42)


def interrupt(path, split, stop):
    save_page(sqlite3.connect(path), split, stop)


def run(path, rule, stop, mutate):
    with closing(sqlite3.connect(path)) as db:
        db.executescript("""
            CREATE TABLE progress (export_id INTEGER PRIMARY KEY, resume_after INTEGER);
            CREATE TABLE downloaded (export_id INTEGER, position INTEGER, bookmark_id INTEGER,
                                     PRIMARY KEY (export_id, position));
            INSERT INTO progress VALUES (42, 0);
        """)
        save_page(db)
        check("page 1", state(db), (2, ALL[:2]))

    split = rule == "split" or mutate
    print(f"Expected {rule} save, exit {stop} (early commit = {split})", flush=True)
    child = mp.get_context("spawn").Process(target=interrupt, args=(path, split, stop))
    child.start()
    child.join(10)
    if child.is_alive():
        child.kill()
        child.join()
    check("child exit", child.exitcode, 41 if stop == "before rows" else 42)
    child.close()

    with closing(sqlite3.connect(path)) as db:
        reopened = state(db)
        requests = []
        for _ in range(2):  # At most two pages remain.
            after, _ = state(db)
            if after is None:
                break
            requests.append(after)
            save_page(db, split)
    with closing(sqlite3.connect(path)) as db:
        final = state(db)
    print(f"  Reopened {reopened}, requested after {requests}, final {final}")
    gap = rule == "split"
    expected_after = 4 if gap or stop == "after commit" else 2
    check("final download", final, (None, ALL[:2] + ALL[4:] if gap else ALL))
    check("reopened", reopened, (expected_after, ALL[:4] if stop == "after commit" else ALL[:2]))
    check("requests", requests, [4] if expected_after == 4 else [2, 4])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mutate", choices=["split"], help="break the atomic save")
    args = parser.parse_args()
    print(f"Python {platform.python_version()}, SQLite {sqlite3.sqlite_version}, export 42")
    with TemporaryDirectory() as folder:
        run(Path(folder) / "split.db", "split", "before rows", False)
        run(Path(folder) / "atomic.db", "atomic", "before rows", args.mutate == "split")
        run(Path(folder) / "committed.db", "atomic", "after commit", False)
    print("PASS. The split save lost 7 and 6. Both atomic saves recovered all five pairs.")
