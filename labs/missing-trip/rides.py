"""One account, one day. Run with Python 3.10+ and SQLite 3.24+."""
import json
import platform
import sqlite3
from contextlib import closing

MORNING = ("08:00", 7)
EVENING = ("18:00", 7)
EXPECTED = (MORNING, EVENING)
# The first write commits. Its reply is lost. We model only the resulting writes.
ATTEMPTS = (MORNING, MORNING, EVENING)


def save(db, op, ride, guard):
    with db:
        inserted = db.execute(
            "INSERT INTO rides VALUES (?, ?, ?) ON CONFLICT(op) DO NOTHING",
            (op, *ride),
        ).rowcount
        if inserted:
            return "inserted"
        if guard:
            stored = db.execute("SELECT time, km FROM rides WHERE op = ?", (op,)).fetchone()
            if stored != ride:
                return "conflict"
        return "replay"


def run(keys, guard=False):
    with closing(sqlite3.connect(":memory:")) as db:
        db.execute("CREATE TABLE rides (op TEXT UNIQUE, time TEXT, km INTEGER)")
        status = [save(db, key, ride, guard)
                  for key, ride in zip(keys, ATTEMPTS, strict=True)]
        rows = db.execute("SELECT op, time, km FROM rides ORDER BY rowid").fetchall()
        return status, rows


def compare(keys):
    status, rows = run(keys)
    guarded, checked_rows = run(keys, guard=True)
    # Reporting the collision cannot undo an earlier duplicate under a new key.
    assert checked_rows == rows
    total = sum(km for _, _, km in rows)
    return {
        "keys": keys,
        "accepted": [s == "inserted" for s in status],
        "rows": [dict(op=op, time=t, km=km) for op, t, km in rows],
        "km": total,
        "aggregate": len(rows) == len(EXPECTED) and total == sum(km for _, km in EXPECTED),
        "exact": sorted((t, km) for _, t, km in rows) == sorted(EXPECTED),
        "guarded": guarded,
    }


if __name__ == "__main__":
    cases = [compare(keys) for keys in ("ABB", "AAB", "AAA", "ABC")]
    assert [c["km"] for c in cases] == [14, 14, 7, 21]
    assert [c["keys"] for c in cases if c["aggregate"]] == ["ABB", "AAB"]
    assert [c["keys"] for c in cases if c["exact"]] == ["AAB"]
    assert [c["guarded"] for c in cases] == [
        ["inserted", "inserted", "conflict"],
        ["inserted", "replay", "inserted"],
        ["inserted", "replay", "conflict"],
        ["inserted", "inserted", "inserted"],
    ]
    print(json.dumps({
        "python": platform.python_version(),
        "sqlite": sqlite3.sqlite_version,
        "expected": [dict(time=t, km=km) for t, km in EXPECTED],
        "cases": cases,
    }, indent=2))
