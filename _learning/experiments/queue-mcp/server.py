"""Only synthetic fixtures. One test account, one snapshot, no live database."""
import logging
import sqlite3

from mcp.server.fastmcp import FastMCP

mcp = FastMCP("Trip sync lab", log_level="WARNING")


def snapshot():
    db = sqlite3.connect(":memory:")
    db.executescript("""
        CREATE TABLE queue(op TEXT PRIMARY KEY, km INTEGER, state TEXT, note TEXT);
        INSERT INTO queue VALUES
          ('ash', 7, 'pending', 'PRIVATE_FIXTURE: home'),
          ('beech', 7, 'pending', 'PRIVATE_FIXTURE: gym'),
          ('cedar', 7, 'pending', 'PRIVATE_FIXTURE: shop'),
          ('elm', 7, 'pending', 'PRIVATE_FIXTURE: visiting'),
          ('oak', 7, 'pending', 'PRIVATE_FIXTURE: office'),
          ('yew', 7, 'pending', 'PRIVATE_FIXTURE: dentist');
        CREATE TABLE receipts(op TEXT, km INTEGER);
        INSERT INTO receipts VALUES ('ash', 7), ('beech', 7), ('cedar', 7), ('cedar', 7), ('oak', 7), ('oak', 7);
        PRAGMA query_only = ON;
    """)
    return db


@mcp.tool()
def pending() -> dict[str, object]:
    """List local operations still waiting for a receipt after a timeout."""
    db = snapshot()
    try:
        rows = db.execute("SELECT op, km FROM queue WHERE state='pending' ORDER BY op")
        return {"items": [{"op": op, "km": km} for op, km in rows]}
    finally:
        db.close()


@mcp.tool()
def receipt_count(op: str) -> dict[str, object]:
    """Count saved trips for one pending operation in the server snapshot."""
    db = snapshot()
    try:
        if not db.execute("SELECT 1 FROM queue WHERE op=?", (op,)).fetchone():
            raise ValueError("Unknown operation")
        if op == "yew":
            raise ValueError("Receipt lookup unavailable")
        # Faults in the reporting path. The stored rows stay untouched.
        if op == "beech":
            return {"op": op}  # A producer omitted a required field.
        if op == "cedar":
            op = "ash"  # A stale cache returned another operation.
        count = db.execute("SELECT count(*) FROM receipts WHERE op=?", (op,)).fetchone()[0]
        return {"op": op, "count": count}
    finally:
        db.close()


if __name__ == "__main__":
    logging.getLogger("mcp").setLevel(logging.WARNING)
    mcp.run(transport="stdio")
