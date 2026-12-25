"""Check the queries shipped with the SQL chapter. Optionally add a private test server."""

import argparse
from contextlib import ExitStack, closing
import json
from pathlib import Path
import re
import sqlite3

SOURCE = Path(__file__).resolve().parents[1] / '_course/backend-ops/topics.json'


def examples():
    chapters = json.loads(SOURCE.read_text())
    chapter = next(c for c in chapters if c['title'] == 'Build a SQL report that survives awkward data')
    orders, tags, ledger = chapter['lessons'][:3]
    query = orders['sql']

    def before_sort(condition):
        return query.replace('ORDER BY', condition + '\nORDER BY')

    yield 'unfiltered', query, [(1, 10), (1, 11), (2, 12), (3, None)]
    yield 'late filter', before_sort("WHERE o.state = 'paid'"), [(1, 10)]
    yield 'missing-only patch', before_sort("WHERE o.state = 'paid' OR o.id IS NULL"), [(1, 10), (3, None)]
    fixed = before_sort("AND o.state = 'paid'")
    yield 'payment in match', fixed, [(1, 10), (2, None), (3, None)]
    paid = fixed.replace("11, 1, 'open'", "11, 1, 'paid'")
    yield 'new payment', paid, [(1, 10), (1, 11), (2, None), (3, None)]

    yield 'duplicate', tags['sql'], [(3, 1500, 500)]
    data = tags['sql'].split('SELECT')[0]
    detail = data + """SELECT o.id, t.tag, o.cents
        FROM orders AS o JOIN tags AS t ON t.order_id = o.id ORDER BY o.id, t.tag;"""
    yield 'per order detail', detail, [(10, 'blue', 500), (10, 'red', 500), (11, 'red', 500)]
    repair = re.search(r'`(SELECT SUM\(o.cents\) FROM [^`]+)`', tags['exercise'])
    if repair is None:
        raise ValueError('Missing runnable EXISTS repair in the tag lesson')
    fixed = data + repair.group(1)
    yield 'exists', fixed, [(1000,)]
    for order, expected in [(11, 1000), (12, 1700)]:
        more = fixed.replace("(11, 'red')", f"(11, 'red'), ({order}, 'blue')")
        yield f'add a tag to {order}', more, [(expected,)]
    empty = fixed.replace('WHERE EXISTS', 'WHERE 1=0 AND EXISTS')
    yield 'no matching orders', empty, [(None,)]
    yield 'fallback', empty.replace('SUM(o.cents)', 'COALESCE(SUM(o.cents),0)'), [(0,)]

    first, last = ('a', 10, 500, 500), ('b', 30, 50, 50)
    yield 'tied', ledger['sql'], [first, ('a', 20, -700, 100), ('a', 21, 300, 100), last]
    fixed = ledger['sql'].replace('ORDER BY day', 'ORDER BY day, id')
    expected = [first, ('a', 20, -700, -200), ('a', 21, 300, 100), last]
    yield 'ordered', fixed, expected
    frame = 'ORDER BY day, id ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW'
    yield 'explicit frame', fixed.replace('ORDER BY day, id', frame), expected
    earlier = fixed.replace('21, 300', '19, 300')
    yield 'deposit first', earlier, [first, ('a', 19, 300, 800), ('a', 20, -700, 100), last]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--postgres', help='disposable local PostgreSQL connection string')
    args = parser.parse_args()
    with ExitStack() as stack:
        engines = {'SQLite ' + sqlite3.sqlite_version: stack.enter_context(closing(sqlite3.connect(':memory:')))}
        if args.postgres:
            import psycopg
            db = stack.enter_context(psycopg.connect(args.postgres))
            db.read_only = True
            engines['PostgreSQL ' + str(db.info.server_version)] = db
        print(' and '.join(engines))
        for name, query, expected in examples():
            for engine, connection in engines.items():
                rows = connection.execute(query).fetchall()
                if rows != expected:
                    raise AssertionError(f'{engine} / {name}: expected {expected}, got {rows}')
            print(name, expected)


if __name__ == '__main__':
    main()
