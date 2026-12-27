"""Recover a durable Kafka partition claim and reject a delayed old claim.

One disposable broker, three actual group members in separate processes (C
runs in the controller), one local SQLite file. The coordinator is modeled:
it captures an expected epoch at assignment, not a Kafka-issued credential.
A closes its Kafka consumer but keeps previously fetched application work.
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
from confluent_kafka import KafkaError, Producer, TopicPartition
from confluent_kafka.admin import AdminClient, NewTopic
from durable_restart import check, send
from group_resume import consumer


def connect(path, timeout=10):
    return sqlite3.connect(path, timeout=timeout, isolation_level=None)


def row(db):
    return db.execute('SELECT owner, epoch, next, price FROM checkpoint WHERE part=0').fetchone()


def history(db):
    return (list(db.execute('SELECT epoch, owner, expected, next FROM claims ORDER BY epoch')),
            list(db.execute('SELECT off, owner, epoch, price FROM writes ORDER BY off')))


def claim_in_tx(db, owner, expected, unsafe=False):
    """The caller holds the write lock; the request's expected value is immutable."""
    sql = 'UPDATE checkpoint SET owner=?, epoch=epoch+1 WHERE part=0'
    values = (owner,)
    if not unsafe:
        sql += ' AND epoch=?'
        values += (expected,)
    changed = db.execute(sql, values).rowcount
    if changed == 0:
        return None
    check('one partition claimed', changed, 1)
    actual_owner, epoch, pos, _ = row(db)
    check('claimed owner', actual_owner, owner)
    db.execute('INSERT INTO claims VALUES (?,?,?,?)', (epoch, owner, expected, pos))
    return (owner, epoch)


def apply(db, token, record):
    """The checkpoint, price and evidence are changed only for the current token."""
    offset, price = record
    db.execute('BEGIN IMMEDIATE')
    owner, epoch, pos, _ = row(db)
    if token != (owner, epoch):
        db.execute('ROLLBACK')
        return 'stale owner'
    if offset < pos:
        db.execute('ROLLBACK')
        return 'already saved'
    # The fixture has a dense log, no compaction or control-record gaps.
    check('next dense offset', offset, pos)
    db.execute('UPDATE checkpoint SET next=?, price=? WHERE part=0', (offset+1,price))
    db.execute('INSERT INTO writes VALUES (?,?,?,?)', (offset,owner,epoch,price))
    db.execute('COMMIT')
    return 'saved'


def poll_record(c, deadline):
    while monotonic() < deadline:
        msg = c.poll(0.5)
        if msg is None or (msg.error() and msg.error().code() == KafkaError._PARTITION_EOF):
            continue
        if msg.error():
            raise RuntimeError(msg.error())
        check('record partition', msg.partition(), 0)
        check('price key', msg.key(), b'X')
        return (msg.offset(), int(msg.value()))
    raise RuntimeError('record did not arrive')


def assigned_partition(parts, owner):
    check(f'{owner} broker assignment', [p.partition for p in parts], [0])
    print(f'{owner} assignment callback: partition 0', flush=True)


def old_worker(broker, topic, path, ready, competing, busy, release, result, unsafe):
    with closing(connect(path)) as db:
        c = consumer(broker,topic)
        token = None
        original_expected = None
        def assignment(client, parts):
            nonlocal token, original_expected
            assigned_partition(parts,'A')
            db.execute('BEGIN IMMEDIATE')
            # Trusted fixture issued this claim when A was assigned, epoch was 0.
            observed = row(db)
            check('initial unowned row',observed,('none',0,0,None))
            original_expected = observed[1]
            token = claim_in_tx(db,'A',original_expected)
            check('initial token',token,('A',1))
            db.execute('COMMIT')
            client.assign([TopicPartition(topic,0,row(db)[2])])
        try:
            c.subscribe([topic],on_assign=assignment)
            deadline = monotonic()+40
            first = poll_record(c,deadline)
            check('baseline record',first,(0,17))
            check('baseline write',apply(db,token,first),'saved')
            queued = poll_record(c,deadline)
            check('held record',queued,(1,19))
        finally:
            c.close()  # A has left the group; its application worker remains alive.
        print(f'A leaves Kafka group, retains fetched {queued} and token {token}; DB {row(db)}',flush=True)
        ready.set()
        check('C starts claim transaction',competing.wait(65),True)
        # A's delayed duplicate of the original request is fixed at expected=0.
        # The zero-timeout connection proves an actual writer conflict.
        with closing(connect(path,timeout=0)) as contender:
            try:
                contender.execute('BEGIN IMMEDIATE')
            except sqlite3.OperationalError as e:
                check('actual SQLite writer conflict',e.sqlite_errorcode,sqlite3.SQLITE_BUSY)
                print('A delayed claim: SQLITE_BUSY while C holds the write lock',flush=True)
            else:
                contender.execute('ROLLBACK')
                raise AssertionError('C did not hold the write lock')
        busy.set()
        check('C finishes claim',release.wait(20),True)
        before = row(db)
        old_outcome = apply(db,token,queued)
        check('old token never becomes valid again',old_outcome,'stale owner')
        check('old token cannot change row',row(db),before)
        db.execute('BEGIN IMMEDIATE')
        # Retry the original request, not a refreshed expected value.
        new_token = claim_in_tx(db,'A',original_expected,unsafe)
        db.execute('COMMIT')
        late_outcome = apply(db,new_token,queued) if new_token else 'no token'
        print(f'A original token: {old_outcome}; delayed claim expected={original_expected}, changed={int(new_token is not None)}, result={new_token}; held offset 1: {late_outcome}; DB {row(db)}',flush=True)
        result.put((new_token,late_outcome))


def crashing_replacement(broker,topic,path,stage):
    with closing(connect(path)) as db:
        c = consumer(broker,topic)
        def assignment(client,parts):
            assigned_partition(parts,'B')
            db.execute('BEGIN IMMEDIATE')
            observed = row(db)
            check('B sees current state',observed,('A',1,1,17))
            token = claim_in_tx(db,'B',observed[1])
            check('B prepares claim',token,('B',2))
            print(f'B prepared claim {token}; price/next unchanged; exit {stage} COMMIT',flush=True)
            if stage=='before':
                os._exit(51)
            db.execute('COMMIT')
            os._exit(52)
        try:
            c.subscribe([topic],on_assign=assignment)
            deadline=monotonic()+40
            while monotonic()<deadline:
                c.poll(0.5)
            raise RuntimeError('B did not receive an assignment')
        finally:
            c.close()


def final_reader(broker,topic,path,stage,unsafe,competing,busy,release,result):
    old_epoch = 1 if stage=='before' else 2
    c_epoch = old_epoch+1
    with closing(connect(path)) as db:
        expected = ('A' if stage=='before' else 'B',old_epoch,1,17)
        check('reopened after B exit',row(db),expected)
        print(f'Reopened after B exit: {row(db)}; claims {history(db)[0]}',flush=True)
        c = consumer(broker,topic)
        token = None
        def assignment(client,parts):
            nonlocal token
            assigned_partition(parts,'C')
            db.execute('BEGIN IMMEDIATE')
            observed = row(db)
            check('checkpoint at C claim',observed,expected)
            token = claim_in_tx(db,'C',observed[1])
            check('C claim',token,('C',c_epoch))
            next_offset = row(db)[2]
            competing.set()
            check('writer conflict observed',busy.wait(20),True)
            db.execute('COMMIT')
            print(f'C commits token {token}; resumes at offset {next_offset}',flush=True)
            release.set()
            late_token, late_write = result.get(timeout=20)
            check('delayed claim result',late_token,('A',c_epoch+1) if unsafe else None)
            check('delayed write result',late_write,'saved' if unsafe else 'no token')
            client.assign([TopicPartition(topic,0,next_offset)])
        try:
            c.subscribe([topic],on_assign=assignment)
            received=[]
            deadline=monotonic()+65
            for exp in ((1,19),(2,21)):
                record=poll_record(c,deadline)
                check('C received offset/price',record,exp)
                received.append((record[0],apply(db,token,record)))
            check('C decisions',received,[(1,'stale owner'),(2,'stale owner')] if unsafe else [(1,'saved'),(2,'saved')])
        finally:
            c.close()
        claims=[(1,'A',0,0)]
        if stage=='after':
            claims.append((2,'B',1,1))
        claims.append((c_epoch,'C',old_epoch,1))
        if unsafe:
            claims.append((c_epoch+1,'A',0,1))
        writes=[(0,'A',1,17)]
        if unsafe:
            writes.append((1,'A',c_epoch+1,19))
        else:
            writes.extend([(1,'C',c_epoch,19),(2,'C',c_epoch,21)])
        final=('A',c_epoch+1,2,19) if unsafe else ('C',c_epoch,3,21)
        with closing(connect(path)) as reopened:
            check('exact reopened row',row(reopened),final)
            check('exact claim and write history',history(reopened),(claims,writes))
            print(f'C received {received}; reopened DB {row(reopened)}; claims {history(reopened)[0]}; writes {history(reopened)[1]}',flush=True)
            check('checkout must have final price',row(reopened)[3],21)


def run(broker,stage,unsafe):
    topic='course-claim-'+uuid4().hex
    admin=AdminClient({'bootstrap.servers':broker})
    admin.create_topics([NewTopic(topic,1,1)],operation_timeout=15)[topic].result(20)
    ctx=get_context('spawn')
    a=b=None
    ready,competing,busy,release=(ctx.Event() for _ in range(4))
    result=ctx.Queue()
    try:
        with TemporaryDirectory() as tmp:
            try:
                path=str(Path(tmp)/'prices.db')
                with closing(connect(path)) as db:
                    db.executescript('''CREATE TABLE checkpoint(part INTEGER PRIMARY KEY, owner TEXT, epoch INTEGER, next INTEGER, price INTEGER);
    INSERT INTO checkpoint VALUES(0,'none',0,0,NULL);
    CREATE TABLE claims(epoch INTEGER PRIMARY KEY,owner TEXT,expected INTEGER,next INTEGER);
    CREATE TABLE writes(off INTEGER PRIMARY KEY,owner TEXT,epoch INTEGER,price INTEGER);''')
                producer=Producer({'bootstrap.servers':broker})
                for i,price in enumerate((17,19,21)):
                    send(producer,topic,0,i,'X',price)
                a=ctx.Process(target=old_worker,args=(broker,topic,path,ready,competing,busy,release,result,unsafe))
                a.start()
                check('A ready',ready.wait(50),True)
                b=ctx.Process(target=crashing_replacement,args=(broker,topic,path,stage))
                b.start(); b.join(55)
                check('B abrupt exit',b.exitcode,51 if stage=='before' else 52)
                try:
                    final_reader(broker,topic,path,stage,unsafe,competing,busy,release,result)
                finally:
                    a.join(20)
                    check('A application worker exit',a.exitcode,0)
            finally:
                for process in (a,b):
                    if process is not None and process.is_alive():
                        process.kill(); process.join()
    finally:
        result.close()
        admin.delete_topics([topic],operation_timeout=15)[topic].result(20)


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--broker',default='127.0.0.1:9092')
    parser.add_argument('--crash',choices=('before','after'),default='before')
    parser.add_argument('--allow-stale-claim',action='store_true',help='inject an unsafe unconditional claim; expected exit 1')
    args=parser.parse_args()
    address=re.fullmatch(r'(?:127\.0\.0\.1|localhost):([0-9]{1,5})',args.broker)
    if not address or not 1<=int(address.group(1))<=65535:
        parser.error('use a disposable loopback broker')
    print(f'Python client {confluent_kafka.__version__}; SQLite {sqlite3.sqlite_version}; B crash={args.crash}; conditional claim={not args.allow_stale_claim}',flush=True)
    run(args.broker,args.crash,args.allow_stale_claim)
    print('PASS: legitimate replacement owns the checkpoint and price 21',flush=True)
