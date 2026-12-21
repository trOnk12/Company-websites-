"""Small SQLite sink for ActivePeer.java. Python 3.9+, no packages."""
import sqlite3
import sys
from contextlib import closing


def main():
    db_file, action, *args = sys.argv[1:]
    with closing(sqlite3.connect(db_file, timeout=10)) as db:
        with db:
            if action == "init":
                db.executescript("""
                    CREATE TABLE receipt (id TEXT PRIMARY KEY, amount INTEGER NOT NULL);
                    CREATE TABLE bill (id INTEGER PRIMARY KEY, total INTEGER NOT NULL);
                    INSERT INTO bill VALUES (1, 10);
                """)
            elif action == "apply":
                rule, event, amount = args
                if rule not in ("ignore-receipt", "guard"):
                    raise ValueError(rule)
                amount = int(amount)
                # The receipt and the addition share one transaction.
                db.execute("BEGIN IMMEDIATE")
                inserted = db.execute(
                    "INSERT INTO receipt VALUES (?, ?) ON CONFLICT(id) DO NOTHING",
                    (event, amount),
                ).rowcount
                if inserted == 0:
                    previous = db.execute("SELECT amount FROM receipt WHERE id = ?", (event,)).fetchone()
                    if previous != (amount,):
                        raise ValueError("The same event ID has a different amount")
                # The unsafe rule also increments the bill when inserted == 0.
                added = int(rule == "ignore-receipt" or inserted == 1)
                if added:
                    db.execute("UPDATE bill SET total = total + ? WHERE id = 1", (amount,))
            elif action == "inspect":
                rows = db.execute("SELECT id, amount FROM receipt ORDER BY id").fetchall()
                total = db.execute("SELECT total FROM bill WHERE id = 1").fetchone()[0]
            else:
                raise ValueError(action)
        # Nothing reports a saved effect before the transaction commits.
        if action == "apply":
            print(f"{inserted} {added}")
        elif action == "inspect":
            print(" ".join(f"{key}={value}" for key, value in rows) + f"; total={total}")


if __name__ == "__main__":
    main()
