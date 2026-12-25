"""Run with Python 3.10+ and SQLite. A local fixture, no network or API key."""
import json
import sqlite3


def check(db, request, receipt, *, check_version):
    if receipt.get('op') != request:
        return None
    if type(receipt.get('count')) is not int or receipt['count'] < 0:
        return None
    current = db.execute('select version from state where id = ?', (request,)).fetchone()
    if current is None or (check_version and receipt.get('version') != current[0]):
        return None
    return receipt['count']


def save(db, op):
    with db:
        db.execute('insert into trips values (?)', (op,))
        db.execute('update state set version = version + 1 where id = ?', (op,))


def read(db, op):
    # The revision and row count come from the same statement snapshot.
    row = db.execute('''select version, (select count(*) from trips where op = state.id)
                        from state where id = ?''', (op,)).fetchone()
    return dict(op=op, version=row[0], count=row[1])


def experiment():
    db = sqlite3.connect(':memory:')
    db.executescript('''create table trips(op text not null);
        create table state(id text primary key, version integer not null);
        insert into state values ('cedar', 0), ('elm', 0);''')
    request = 'cedar'
    save(db, request)
    cached = read(db, request)
    assert check(db, request, cached, check_version=True) == 1
    save(db, request)
    live = read(db, request)
    assert live['count'] == 2
    assert check(db, request, cached, check_version=False) == 1
    assert check(db, request, cached, check_version=True) is None
    assert check(db, request, live, check_version=True) == 2
    zero = read(db, 'elm')
    assert check(db, 'elm', zero, check_version=True) == 0
    assert check(db, request, dict(live, op='ash'), check_version=True) is None
    assert check(db, request, dict(live, count=False), check_version=True) is None
    # A query after a stale read can race with another write. The claim is
    # limited to this snapshot, not an atomic guarantee for a subsequent action.
    db.close()
    return {'cached': cached, 'current': live}


if __name__ == '__main__':
    print(json.dumps(experiment(), indent=2))
