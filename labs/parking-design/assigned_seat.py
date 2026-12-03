#!/usr/bin/env python3
"""Compare two concurrent claims on one named seat in a disposable SQLite database."""

import sqlite3
from concurrent.futures import ThreadPoolExecutor
from contextlib import closing
from pathlib import Path
from tempfile import TemporaryDirectory
from threading import Barrier


def claim(connection, ticket_id, event):
    with connection:
        rows = connection.execute(
            """
            INSERT INTO ticket VALUES (?, ?, 'B12', 1)
            ON CONFLICT DO NOTHING
            RETURNING id
            """,
            (ticket_id, event),
        ).fetchall()
    return bool(rows)


def check(path, protect_seat):
    with closing(sqlite3.connect(path)) as setup:
        setup.execute(
            """
            CREATE TABLE ticket (
                id INTEGER PRIMARY KEY,
                event TEXT NOT NULL,
                seat TEXT NOT NULL,
                active INTEGER NOT NULL CHECK (active IN (0, 1))
            )
            """
        )
        if protect_seat:
            setup.execute(
                """
                CREATE UNIQUE INDEX one_active_seat
                ON ticket(event, seat) WHERE active = 1
                """
            )

    ready = Barrier(2)

    def buy_friday(ticket_id):
        with closing(sqlite3.connect(path, timeout=5)) as connection:
            ready.wait(timeout=5)
            return ticket_id, claim(connection, ticket_id, "Friday")

    with ThreadPoolExecutor(max_workers=2) as pool:
        outcomes = dict(pool.map(buy_friday, (1, 2)))

    confirmed = [ticket_id for ticket_id, succeeded in outcomes.items() if succeeded]
    with closing(sqlite3.connect(path)) as verification:
        friday = verification.execute(
            "SELECT id, seat FROM ticket WHERE event = 'Friday' AND active = 1 ORDER BY id"
        ).fetchall()
        assert friday == [(ticket_id, "B12") for ticket_id in confirmed], (outcomes, friday)
        if not protect_seat:
            assert confirmed == [1, 2], outcomes
            print("Count-only model: two confirmations and two active Friday B12 tickets.")
            return

        assert len(confirmed) == 1, outcomes
        winner = confirmed[0]
        saturday_confirmed = claim(verification, 3, "Saturday")
        assert saturday_confirmed
        with verification:
            verification.execute("UPDATE ticket SET active = 0 WHERE id = ?", (winner,))
        resale_confirmed = claim(verification, 4, "Friday")
        assert resale_confirmed
        all_tickets = verification.execute(
            "SELECT id, event, seat, active FROM ticket ORDER BY id"
        ).fetchall()
        assert all_tickets == [
            (winner, "Friday", "B12", 0),
            (3, "Saturday", "B12", 1),
            (4, "Friday", "B12", 1),
        ], all_tickets
        names = {1: "Ada", 2: "Ben"}
        loser = next(ticket_id for ticket_id, succeeded in outcomes.items() if not succeeded)
        print(f"Seat rule: {names[winner]} confirmed, {names[loser]} refused. Saturday succeeds.")
        print("After cancellation: the new Friday claim succeeds and the cancelled row remains.")


if __name__ == "__main__":
    with TemporaryDirectory(prefix="course-assigned-seat-") as directory:
        root = Path(directory)
        check(root / "count-only.sqlite", protect_seat=False)
        check(root / "unique-seat.sqlite", protect_seat=True)
