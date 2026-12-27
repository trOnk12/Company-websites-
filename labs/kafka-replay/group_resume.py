"""A real Kafka group inherits two broker checkpoints; SQLite has different ones.

Run only against a disposable loopback Kafka 4.1.1 broker. Topic/group names
are unique. The deliberately premature commit is injected, not recommended.
"""
import argparse
import os
import re
import sqlite3
from contextlib import closing
from multiprocessing import get_context
from pathlib import Path
from tempfile import TemporaryDirectory
from time import monotonic
from uuid import uuid4

import confluent_kafka
from confluent_kafka import Consumer, KafkaError, Producer, TopicPartition
from confluent_kafka.admin import AdminClient, NewTopic
from durable_restart import check, send


def connect(path):
    return sqlite3.connect(path, isolation_level=None)


def state(db):
    return (list(db.execute('SELECT part, next FROM checkpoint ORDER BY part')),
            list(db.execute('SELECT item, price FROM price ORDER BY item')))


def position(db, part):
    return db.execute('SELECT next FROM checkpoint WHERE part=?', (part,)).fetchone()[0]


def apply(db, msg):
    part, offset = msg.partition(), msg.offset()
    db.execute('BEGIN IMMEDIATE')
    next_offset = position(db, part)
    if offset < next_offset:
        db.execute('ROLLBACK')
        return 'already saved'
    # This fixture has a dense log, with no compaction or transactional gaps.
    check('no missing record in this dense log', offset, next_offset)
    db.execute('INSERT INTO price VALUES (?,?) ON CONFLICT(item) DO UPDATE SET price=excluded.price',
               (msg.key().decode(), int(msg.value())))
    db.execute('UPDATE checkpoint SET next=? WHERE part=?', (offset+1, part))
    db.execute('COMMIT')
    return 'saved'


def consumer(broker, group):
    return Consumer({'bootstrap.servers': broker, 'group.id': group,
                     'enable.auto.commit': False, 'enable.auto.offset.store': False,
                     'auto.offset.reset': 'error', 'enable.partition.eof': True,
                     'partition.assignment.strategy': 'range',
                     'session.timeout.ms': 6000})


def broker_positions(c, topic):
    return [(p.partition, p.offset) for p in sorted(c.committed(
        [TopicPartition(topic, p) for p in (0, 1)], timeout=15), key=lambda p:p.partition)]


def old_reader(broker, topic, group, path):
    with closing(connect(path)) as db:
        c = consumer(broker, group)
        assigned = []
        def assignment(client, parts):
            assigned[:] = sorted(p.partition for p in parts)
            check('A group assignment', assigned, [0, 1])
            client.assign([TopicPartition(topic, p, 0) for p in assigned])
        c.subscribe([topic], on_assign=assignment)
        fetched = set()
        until = monotonic() + 40
        while monotonic() < until:
            msg = c.poll(0.5)
            if msg is None or (msg.error() and msg.error().code() == KafkaError._PARTITION_EOF):
                continue
            if msg.error():
                raise RuntimeError(msg.error())
            p, off = msg.partition(), msg.offset()
            fetched.add((p, off))
            if off == 0:
                check('first price saved', apply(db,msg), 'saved')
            if (p, off) == (0, 1) or p == 1:
                c.pause([TopicPartition(topic,p)])
            if {(0,0),(0,1),(1,0)} <= fetched:
                check('old DB positions', state(db)[0], [(0,1),(1,1)])
                # Explicitly inject one commit too early and one left behind.
                c.commit(offsets=[TopicPartition(topic,0,2), TopicPartition(topic,1,0)], asynchronous=False)
                check('broker positions before exit', broker_positions(c,topic), [(0,2),(1,0)])
                print(f'A assigned {assigned}; fetched {sorted(fetched)}; SQLite {state(db)}; Kafka next [2,0]; exit before A=19 save', flush=True)
                os._exit(47)
        raise RuntimeError('A did not fetch the test records')


def replacement(broker, topic, group, path, fixed, extra):
    with closing(connect(path)) as db:
        check('reopened DB', state(db), ([(0,1),(1,1)],[('A',17),('D',8)]))
        c = consumer(broker,group)
        seen, eof, assignments = [], set(), []
        def assignment(client, parts):
            owned = sorted(p.partition for p in parts)
            check('B group assignment', owned, [0,1])
            assignments.append(owned)
            saved = broker_positions(client,topic)
            check('inherited commits',saved,[(0,2),(1,0)])
            print(f'B assigned {owned}; Kafka next {saved}; SQLite next {state(db)[0]}', flush=True)
            if fixed:
                for p in parts:
                    p.offset = position(db,p.partition)
                print('B supplies SQLite next offsets [1,1]', flush=True)
                client.assign(parts)
            # Otherwise let the consumer perform its normal assignment from group commits.
        try:
            c.subscribe([topic], on_assign=assignment)
            until = monotonic() + 60
            while eof != {0,1} and monotonic() < until:
                msg = c.poll(0.5)
                if msg is None:
                    continue
                if msg.error():
                    if msg.error().code() != KafkaError._PARTITION_EOF:
                        raise RuntimeError(msg.error())
                    check('at broker end', msg.offset(), 2 + int(extra and msg.partition()==1))
                    eof.add(msg.partition())
                    continue
                seen.append((msg.partition(),msg.offset(),apply(db,msg)))
            check('both broker ends observed', eof, {0,1})
            check('one B assignment',assignments,[[0,1]])
            check('B leaves broker checkpoints unchanged', broker_positions(c,topic), [(0,2),(1,0)])
            print('B leaves Kafka next [2,0]', flush=True)
        finally:
            c.close()
        expected = [(0,1,'saved'),(1,1,'saved')] if fixed else [(1,0,'already saved'),(1,1,'saved')]
        if extra:
            expected.append((1,2,'saved'))
        check('exact records and decisions', sorted(seen), expected)
        check('durable next offsets and prices', state(db), ([(0,2 if fixed else 1),(1,3 if extra else 2)],[('A',19 if fixed else 17),('D',10 if extra else 9)]))
        with closing(connect(path)) as reopened:
            check('durable state from a fresh SQLite connection',state(reopened),state(db))
        print(f'B received {sorted(seen)}; both broker ends; reopened SQLite {state(db)}', flush=True)
        # The business assertion fails independently of reaching both Kafka ends.
        check('checkout A price', dict(state(db)[1])['A'], 19)


def run(broker,fixed,extra):
    name = 'course-group-' + uuid4().hex
    admin = AdminClient({'bootstrap.servers':broker})
    admin.create_topics([NewTopic(name,2,1)], operation_timeout=15)[name].result(20)
    try:
        with TemporaryDirectory() as tmp:
            path = str(Path(tmp)/'prices.db')
            with closing(connect(path)) as db:
                db.executescript('CREATE TABLE checkpoint(part INTEGER PRIMARY KEY, next INTEGER); INSERT INTO checkpoint VALUES(0,0),(1,0); CREATE TABLE price(item TEXT PRIMARY KEY, price INTEGER);')
            p = Producer({'bootstrap.servers':broker})
            for row in [(0,0,'A',17),(0,1,'A',19),(1,0,'D',8),(1,1,'D',9)]:
                send(p,name,*row)
            child = get_context('spawn').Process(target=old_reader,args=(broker,name,name,path))
            child.start()
            try:
                child.join(55)
                check('A abrupt exit', child.exitcode,47)
            finally:
                if child.is_alive():
                    child.kill(); child.join()
            if extra:
                send(p,name,1,2,'D',10)
                print('Producer adds p1:2 D=10 while A is gone', flush=True)
            replacement(broker,name,name,path,fixed,extra)
    finally:
        admin.delete_topics([name], operation_timeout=15)[name].result(20)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--broker',default='127.0.0.1:9092')
    parser.add_argument('--trust-broker',action='store_true',help='inject wrong starting offsets; expected exit 1')
    parser.add_argument('--append-d10',action='store_true')
    args = parser.parse_args()
    address = re.fullmatch(r'(?:127\.0\.0\.1|localhost):([0-9]{1,5})', args.broker)
    if not address or not 1 <= int(address.group(1)) <= 65535:
        parser.error('use a disposable loopback broker')
    print(f'Python client {confluent_kafka.__version__}; SQLite {sqlite3.sqlite_version}; prefer SQLite={not args.trust_broker}', flush=True)
    run(args.broker,not args.trust_broker,args.append_d10)
    print('PASS: prices and positions agree', flush=True)
