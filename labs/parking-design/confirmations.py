"""Who gets a confirmation when two people try to book one slot?

Run with python3 confirmations.py. Only the standard library is needed.

Each person's first turn reads availability. On their second turn they
try to book if they saw a free slot. ABAB means A reads, B reads, A tries,
then B tries. One in-memory SQLite connection executes each step in order.
The six orders cover this model. Their counts say nothing about how often
requests overlap in a live service.
"""

import sqlite3
from contextlib import closing
from itertools import permutations


ORDERS = sorted({"".join(p) for p in permutations("AABB")})
SERIAL = {"AABB", "BBAA"}
OVERLAPPING = {"ABAB", "ABBA", "BAAB", "BABA"}


def replay(order, initial_owner, guard_write, check_count):
    """Return the final owner, everyone told they won, and the write trace."""
    with closing(sqlite3.connect(":memory:", isolation_level=None)) as db:
        db.execute("CREATE TABLE slots (id INTEGER PRIMARY KEY, owner TEXT)")
        db.execute("INSERT INTO slots VALUES (1, ?)", (initial_owner,))
        saw_free, confirmed, writes = {}, [], []

        for person in order:
            if person not in saw_free:
                saw_free[person] = db.execute(
                    "SELECT owner IS NULL FROM slots WHERE id = 1"
                ).fetchone()[0]
                continue
            if not saw_free[person]:
                continue

            sql = "UPDATE slots SET owner = ? WHERE id = 1"
            if guard_write:
                sql += " AND owner IS NULL"
            changed = db.execute(sql, (person,)).rowcount
            writes.append(f"{person}({changed})")

            # A successful SQL statement can still change zero rows.
            if not check_count or changed == 1:
                confirmed.append(person)

        owner = db.execute("SELECT owner FROM slots WHERE id = 1").fetchone()[0]
        return owner, confirmed, writes


def main():
    if set(ORDERS) != SERIAL | OVERLAPPING:
        raise AssertionError(f"Unexpected set of orders: {ORDERS}")

    print("A(1) means A's update changed one row. A(0) means it changed none.")
    taken_checks = 0
    for label, guard, count, expected_failures in [
        ("Unconditional update", False, True, OVERLAPPING),
        ("Conditional update, ignore the row count", True, False, OVERLAPPING),
        ("Conditional update, confirm only if one row changed", True, True, set()),
    ]:
        print(f"\n{label}")
        print("Order   Updates      Owner   Confirmed   Do the replies match?")
        failures = set()
        for order in ORDERS:
            owner, confirmed, writes = replay(order, None, guard, count)
            # A database-only test asks whether the free slot now has an owner.
            if owner not in ("A", "B"):
                raise AssertionError((label, order, "Missing owner", owner))
            # Verify which update won, even in the two deliberately faulty cases.
            if order in SERIAL:
                expected_owner = order[0]
            else:
                expected_owner = order[2] if guard else order[3]
            if owner != expected_owner:
                raise AssertionError((label, order, "Unexpected owner", owner))

            # The customer also needs exactly one confirmation for that owner.
            matches = confirmed == [owner]
            if not matches:
                failures.add(order)
            print(f"{order}    {' '.join(writes):13}{owner:8}"
                  f"{', '.join(confirmed):12}{'yes' if matches else 'NO'}")

            # Control case. Neither person should displace an existing booking.
            taken = replay(order, "C", guard, count)
            if taken != ("C", [], []):
                raise AssertionError((label, order, "Already booked", taken))
            taken_checks += 1

        if failures != expected_failures:
            raise AssertionError((label, "Unexpected failures", sorted(failures)))
        print(f"Slot has one owner in {len(ORDERS)}/{len(ORDERS)} orders. "
              f"Wrong confirmations in {len(failures)}/{len(ORDERS)}.")

    print(f"\nAlready booked by C. All {taken_checks} checks kept C as owner "
          "with no new confirmations.")


if __name__ == "__main__":
    main()
