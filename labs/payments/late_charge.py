#!/usr/bin/env python3
"""One late-payment trace for system-design lesson 11.

This is deliberately a small model.  SQLite is the reservation service's
durable store.  FakeProvider is a payment-provider contract that accepts one
refund operation per stable refund ID and lets the service query its outcome.
"""

from __future__ import annotations

import argparse
import sqlite3


class FakeProvider:
    def __init__(self) -> None:
        self.refunds: dict[str, str] = {}

    def refund(self, refund_id: str) -> str:
        self.refunds.setdefault(refund_id, "succeeded")
        return self.refunds[refund_id]

    def refund_status(self, refund_id: str) -> str:
        return self.refunds[refund_id]


def open_store() -> sqlite3.Connection:
    db = sqlite3.connect(":memory:")
    db.executescript(
        """
        CREATE TABLE holds (
          id TEXT PRIMARY KEY,
          seat TEXT NOT NULL,
          driver TEXT NOT NULL,
          state TEXT NOT NULL
        );
        CREATE TABLE payment_attempts (
          charge_id TEXT PRIMARY KEY,
          hold_id TEXT NOT NULL,
          state TEXT NOT NULL
        );
        CREATE TABLE refund_work (
          charge_id TEXT PRIMARY KEY,
          refund_id TEXT NOT NULL UNIQUE,
          state TEXT NOT NULL
        );
        INSERT INTO holds VALUES ('hold-ada', 'B12', 'ada', 'pending');
        INSERT INTO payment_attempts VALUES ('charge-91', 'hold-ada', 'unknown');
        """
    )
    return db


def record_charge_success(db: sqlite3.Connection) -> str:
    """Apply one verified success notification as one local transaction."""
    with db:
        db.execute(
            "UPDATE payment_attempts SET state = 'succeeded' WHERE charge_id = 'charge-91'"
        )
        changed = db.execute(
            "UPDATE holds SET state = 'confirmed' "
            "WHERE id = 'hold-ada' AND state = 'pending'"
        ).rowcount
        if changed == 1:
            return "confirmed"

        state = db.execute(
            "SELECT state FROM holds WHERE id = 'hold-ada'"
        ).fetchone()[0]
        if state != "expired":
            raise RuntimeError(f"unexpected hold state: {state}")
        db.execute(
            "INSERT OR IGNORE INTO refund_work VALUES "
            "('charge-91', 'refund:charge-91', 'pending')"
        )
        return "refund_pending"


def run(before_expiry: bool, skip_reconcile: bool) -> list[str]:
    db = open_store()
    provider = FakeProvider()
    lines = ["10:00 seat=B12 owner=ada hold=pending charge=unknown"]

    if before_expiry:
        outcome = record_charge_success(db)
        refunds = db.execute("SELECT COUNT(*) FROM refund_work").fetchone()[0]
        lines.append(
            f"10:04 charge=charge-91 outcome=succeeded hold={outcome} refund_jobs={refunds}"
        )
        return lines

    with db:
        db.execute(
            "UPDATE holds SET state = 'expired' "
            "WHERE id = 'hold-ada' AND state = 'pending'"
        )
    lines.append("10:05 seat=B12 owner=none hold=expired charge=unknown")

    with db:
        db.execute("INSERT INTO holds VALUES ('hold-ben', 'B12', 'ben', 'confirmed')")
    lines.append("10:06 seat=B12 owner=ben hold=confirmed")

    outcome = record_charge_success(db)
    refunds = db.execute("SELECT COUNT(*) FROM refund_work").fetchone()[0]
    owner = db.execute(
        "SELECT driver FROM holds WHERE seat = 'B12' AND state = 'confirmed'"
    ).fetchone()[0]
    lines.append(
        f"10:07 charge=charge-91 outcome=succeeded ada={outcome} "
        f"refund_jobs={refunds} seat_owner={owner}"
    )

    # The same notification is delivered again.  charge_id is the local
    # uniqueness boundary, so it cannot create a second obligation.
    record_charge_success(db)
    refunds = db.execute("SELECT COUNT(*) FROM refund_work").fetchone()[0]
    owner = db.execute(
        "SELECT driver FROM holds WHERE seat = 'B12' AND state = 'confirmed'"
    ).fetchone()[0]
    lines.append(
        f"duplicate charge=charge-91 refund_jobs={refunds} seat_owner={owner}"
    )

    refund_id = "refund:charge-91"
    provider.refund(refund_id)
    lines.append(
        f"refund_send id={refund_id} local=pending provider=succeeded reply=lost"
    )
    if skip_reconcile:
        return lines

    if provider.refund_status(refund_id) == "succeeded":
        with db:
            db.execute(
                "UPDATE refund_work SET state = 'complete' WHERE refund_id = ?",
                (refund_id,),
            )
    local = db.execute(
        "SELECT state FROM refund_work WHERE refund_id = ?", (refund_id,)
    ).fetchone()[0]
    lines.append(
        f"reconcile id={refund_id} local={local} provider_calls={len(provider.refunds)}"
    )
    return lines


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--before-expiry", action="store_true")
    parser.add_argument("--skip-reconcile", action="store_true")
    args = parser.parse_args()
    print("\n".join(run(args.before_expiry, args.skip_reconcile)))


if __name__ == "__main__":
    main()
