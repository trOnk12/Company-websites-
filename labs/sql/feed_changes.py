"""Page through a changing bookmark feed in a disposable SQLite database.

Run with Python 3.10+ and SQLite 3.25+. All times are HH:MM on the same day.
Try --mutate ids-only to rebuild the export from today's rows.
"""

import argparse
import platform
import sqlite3
from contextlib import closing
from pathlib import Path
from tempfile import TemporaryDirectory


ORIGINAL = [
    (9, "10:00", "Oak"),
    (8, "10:00", "Pine"),
    (7, "10:00", "Elm"),
    (6, "09:00", "Ash"),
    (5, "08:00", "Fir"),
]


def check(label, actual, expected):
    if actual != expected:
        raise SystemExit(f"FAIL {label}\n  expected {expected}\n  got      {actual}")


def seed(db):
    check("journal mode", db.execute("PRAGMA journal_mode = WAL").fetchone(), ("wal",))
    db.execute("BEGIN")
    db.execute("""CREATE TABLE feed (
        id INTEGER PRIMARY KEY, owner_id INTEGER NOT NULL,
        created_at TEXT NOT NULL, title TEXT NOT NULL
    )""")
    db.executemany("INSERT INTO feed VALUES (?, 99, ?, ?)", ORIGINAL)
    db.execute("INSERT INTO feed VALUES (4, 1, '09:30', 'Other owner')")
    # Save both alternatives before any edits. Give even the ID list the original order.
    db.execute("""CREATE TABLE saved_rows AS
        SELECT ROW_NUMBER() OVER (ORDER BY created_at DESC, id DESC) AS position,
               id, owner_id, created_at, title
        FROM feed WHERE owner_id = 99
    """)
    db.execute("CREATE TABLE saved_ids AS SELECT position, id FROM saved_rows")
    db.commit()


def first_page(db):
    return db.execute("""
        SELECT id, created_at, title FROM feed WHERE owner_id = 99
        ORDER BY created_at DESC, id DESC LIMIT 2
    """).fetchall()


def next_page(db, last_row):
    bookmark_id, created_at, _ = last_row
    return db.execute("""
        SELECT id, created_at, title FROM feed
        WHERE owner_id = 99 AND (created_at, id) < (?, ?)
        ORDER BY created_at DESC, id DESC LIMIT 2
    """, (created_at, bookmark_id)).fetchall()


def run(path, new_time, ids_only):
    print(f"\nSet 7 to {new_time} and 'New Elm', delete 6")
    with (closing(sqlite3.connect(path)) as writer,
          closing(sqlite3.connect(path)) as reader):
        seed(writer)
        reader.execute("BEGIN")
        first = first_page(reader)
        print("  Page 1           ", first)
        check("page 1", first, ORIGINAL[:2])

        writer.execute("BEGIN")
        updated = writer.execute(
            "UPDATE feed SET created_at = ?, title = 'New Elm' WHERE id = 7", (new_time,))
        deleted = writer.execute("DELETE FROM feed WHERE id = 6")
        check("rows updated and deleted", (updated.rowcount, deleted.rowcount), (1, 1))
        writer.commit()

        # Both queries start from the very same last row of page 1.
        live = next_page(writer, first[-1])
        second = next_page(reader, first[-1])
        print("  Live page 2      ", live)
        print("  Snapshot page 2  ", second)
        edited = (7, new_time, "New Elm")
        moves_ahead = new_time > "10:00"
        expected_live = [ORIGINAL[-1]] if moves_ahead else [edited, ORIGINAL[-1]]
        check("live page 2", live, expected_live)
        check("snapshot page 2", second, ORIGINAL[2:4])
        third = next_page(reader, second[-1])
        print("  Snapshot page 3  ", third)
        check("all snapshot pages", first + second + third, ORIGINAL)
        reader.commit()
        fresh = first_page(reader)
        print("  Fresh page 1     ", fresh)
        check("fresh page 1", fresh, [edited, ORIGINAL[0]] if moves_ahead else first)
        check("old cursor after commit", next_page(reader, first[-1]), live)

    # Neither of the original connections is still open.
    with closing(sqlite3.connect(path)) as reopened:
        copied = reopened.execute("""
            SELECT id, created_at, title FROM saved_rows ORDER BY position
        """).fetchall()
        joined = reopened.execute("""
            SELECT f.id, f.created_at, f.title
            FROM saved_ids AS s JOIN feed AS f ON f.id = s.id
            ORDER BY s.position
        """).fetchall()
        print("  Reopened rows    ", copied)
        print("  IDs + live rows  ", joined)
        check("IDs joined to live rows", joined, ORIGINAL[:2] + [edited, ORIGINAL[-1]])
        export = joined if ids_only else copied
        check("exact export after reconnect", export, ORIGINAL)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mutate", choices=["ids-only"], help="use the ID join for the export")
    args = parser.parse_args()
    print(f"Python {platform.python_version()}, SQLite {sqlite3.sqlite_version}, WAL")
    with TemporaryDirectory() as folder:
        ids_only = args.mutate == "ids-only"
        run(Path(folder) / "move.db", "11:00", ids_only)
        # Control: keep 7 tied with 8. Its title still changes and 6 still disappears.
        run(Path(folder) / "tie.db", "10:00", ids_only)
    print("\nPASS both cases and exact exports")


if __name__ == "__main__":
    main()
