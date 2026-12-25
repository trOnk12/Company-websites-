"""Run python3 paid_orders.py to check the report before and after a payment."""

import sqlite3
from contextlib import closing

# WITH names the two tables for this query. VALUES supplies their rows.
REPORT = """
WITH customers(id) AS (VALUES (1), (2), (3)),
     orders(id, owner, state) AS (VALUES
         (10, 1, 'paid'),
         (11, 1, 'open'),
         (12, 2, 'open')
     )
SELECT c.id AS customer,
       o.id AS order_number
FROM customers AS c
LEFT JOIN orders AS o
  ON o.owner = c.id
 AND o.state = 'paid'
ORDER BY c.id, o.id;
"""


def display(rows):
    return " ".join(f"({c}, {'NULL' if o is None else o})" for c, o in rows)


def check(db, label, query, expected):
    rows = db.execute(query).fetchall()
    print(label, display(rows))
    if rows != expected:
        raise AssertionError(f"Expected {display(expected)}. Check which orders can match.")


with closing(sqlite3.connect(":memory:")) as db:
    check(db, "Paid orders", REPORT, [(1, 10), (2, None), (3, None)])
    changed = REPORT.replace("(11, 1, 'open')", "(11, 1, 'paid')")
    check(db, "After order 11 is paid", changed, [(1, 10), (1, 11), (2, None), (3, None)])
