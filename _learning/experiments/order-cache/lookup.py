"""Two lookups from one customer. Run with Python 3.10+ and no dependencies."""
import json
import sqlite3

# All data is fictional. Each run starts with an empty, short-lived cache.
CASES = {"orders": ("41", "42"), "trips": ("ash", "cedar")}


def database():
    db = sqlite3.connect(":memory:")
    db.executescript("""
        CREATE TABLE orders(customer INTEGER, id TEXT, status TEXT,
                            PRIMARY KEY (customer, id));
        INSERT INTO orders VALUES (7, '41', 'Shipped'), (7, '42', 'Packing');
        CREATE TABLE trips(customer INTEGER, id TEXT, km INTEGER);
        INSERT INTO trips VALUES (7, 'ash', 7), (7, 'cedar', 7), (7, 'cedar', 7);
        PRAGMA query_only = ON;
    """)
    return db


def lookup(db, case, customer, requested):
    if case == "orders":
        sql = "SELECT id, status FROM orders WHERE customer = ? AND id = ?"
    else:
        sql = "SELECT id, count(*) FROM trips WHERE customer = ? AND id = ? GROUP BY id"
    row = db.execute(sql, (customer, requested)).fetchone()
    if row is None:
        raise LookupError("No matching record in this example")
    return {"id": row[0], "value": row[1]}


def handoff(requested, result, *, check_id):
    # The unchecked version is the second bug. It erases the returned ID.
    if check_id:
        if result["id"] != requested:
            return None
        return dict(result)
    return {"id": requested, "value": result["value"]}


def run(case, requests, *, fixed):
    db = database()
    cache = {}
    events = []
    queries = []
    db.set_trace_callback(queries.append)
    customer = 7
    try:
        for requested in requests:
            key = (customer, requested) if fixed else customer
            reads = len(queries)
            before = list(cache)
            if key not in cache:
                cache[key] = lookup(db, case, customer, requested)
            result = cache[key]
            events.append({
                "asked": requested,
                "key": key,
                "keys_before": before,
                "reads": len(queries) - reads,
                "sql": queries[reads:],
                "result": result,
                "sent": handoff(requested, result, check_id=False),
                "checked": handoff(requested, result, check_id=True),
            })
        return events
    finally:
        db.close()


def experiment():
    report = {}
    for case, (first, second) in CASES.items():
        report[case] = {}
        for order, pair in [("forward", [first, second]), ("reverse", [second, first])]:
            for mode, fixed in [("shared", False), ("separate", True)]:
                label = order + "_" + mode
                report[case][label] = run(case, pair, fixed=fixed)
                # Change only request one. The second request stays identical.
                report[case]["repeat_" + label] = run(case, [pair[1], pair[1]], fixed=fixed)
    return report


if __name__ == "__main__":
    print(json.dumps(experiment(), indent=2))
