"""Stop a Kafka reader around a SQLite commit and check its replacement.

Use confluent-kafka 2.12.2 and a disposable Kafka 4.1.1 broker on loopback.
Every run creates and deletes a unique two-partition topic. Manual assignment
keeps group rebalances out of this experiment. SQLite owns the checkpoints.
"""
import argparse
import os
import sqlite3
from contextlib import closing
from multiprocessing import get_context
from pathlib import Path
from tempfile import TemporaryDirectory
from time import monotonic
from uuid import uuid4

import confluent_kafka
from confluent_kafka import Consumer, Producer, TopicPartition
from confluent_kafka.admin import AdminClient, NewTopic


def check(label, actual, expected):
    if actual != expected:
        raise AssertionError(f"{label}: expected {expected}, got {actual}")


def send(producer, topic, partition, offset, item, price):
    result = []
    producer.produce(topic, key=item, value=None if price is None else str(price),
                     partition=partition,
                     on_delivery=lambda error, msg: result.append((error, msg)))
    check("records still queued", producer.flush(10), 0)
    error, msg = result[0]
    check("produce error", error, None)
    check("record location", (msg.partition(), msg.offset()), (partition, offset))


def open_database(path):
    return sqlite3.connect(path, isolation_level=None)


def setup(path):
    with closing(open_database(path)) as db:
        db.executescript("""
            CREATE TABLE prices (item TEXT PRIMARY KEY, price INTEGER NOT NULL);
            CREATE TABLE next_offsets (part INTEGER PRIMARY KEY, pos INTEGER NOT NULL);
            INSERT INTO next_offsets VALUES (0,0),(1,0);
        """)


def view(db):
    positions = dict(db.execute("SELECT part,pos FROM next_offsets ORDER BY part"))
    prices = dict(db.execute("SELECT item,price FROM prices ORDER BY item"))
    return positions, prices


def show(db):
    positions, prices = view(db)
    return f"next {list(positions.values())}, prices {prices}"


def save(db, partition, offset, item, price, crash=None):
    db.execute("BEGIN")
    changed = db.execute("UPDATE next_offsets SET pos=? WHERE part=? AND pos=?",
                         (offset + 1, partition, offset)).rowcount
    check("checkpoint matches the consumed record", changed, 1)
    if crash == "split":
        db.execute("COMMIT")
        os._exit(41)
    if price is None:
        db.execute("DELETE FROM prices WHERE item=?", (item,))
    else:
        db.execute("INSERT INTO prices VALUES (?,?) ON CONFLICT(item) DO UPDATE SET price=excluded.price",
                   (item, int(price)))
    if crash == "before":
        os._exit(42)
    db.execute("COMMIT")
    if crash == "after":
        os._exit(43)


def read_partition(consumer, db, topic, part, stop, crash=None):
    start = view(db)[0][part]
    low, high = consumer.get_watermark_offsets(TopicPartition(topic, part), timeout=10)
    if not low <= start <= stop <= high:
        raise RuntimeError(f"p{part}: requested [{start},{stop}) outside broker [{low},{high})")
    if start == stop:
        print(f"p{part}: saved position {start} equals replay end {stop}. No fetch.", flush=True)
        return []
    consumer.assign([TopicPartition(topic, part, start)])
    seen = []
    for expected in range(start, stop):
        expires = monotonic() + 10
        msg = None
        while msg is None and monotonic() < expires:
            msg = consumer.poll(0.25)
        if msg is None or msg.error():
            raise RuntimeError(f"unable to read {part}:{expected}: {msg and msg.error()}")
        check("record location", (msg.partition(), msg.offset()), (part, expected))
        item = msg.key().decode()
        price = msg.value()
        save(db, part, expected, item, price, crash)
        seen.append((part, expected))
    return seen


def make_consumer(bootstrap, group):
    return Consumer({"bootstrap.servers": bootstrap, "group.id": group,
                     "enable.auto.commit": False, "enable.auto.offset.store": False,
                     "auto.offset.reset": "error"})


def child_process(path, bootstrap, topic, crash):
    consumer = make_consumer(bootstrap, topic)
    with closing(open_database(path)) as db:
        read_partition(consumer, db, topic, 0, 1)
        read_partition(consumer, db, topic, 1, 1)
        print("Before A changes:", show(db), flush=True)
        read_partition(consumer, db, topic, 0, 2, crash)
    raise RuntimeError("The chosen crash did not occur")


def run_case(bootstrap, path, producer, admin, crash, append_c7):
    topic = "course-durable-" + uuid4().hex
    admin.create_topics([NewTopic(topic, 2, 1)], operation_timeout=10)[topic].result(15)
    try:
        setup(path)
        # Each key stays in the same partition. The two partitions have separate positions.
        send(producer, topic, 0, 0, "A", 17)
        send(producer, topic, 1, 0, "D", 8)
        send(producer, topic, 0, 1, "A", 19)
        send(producer, topic, 1, 1, "D", None)
        print(f"Case {crash}: p0 has A=17, A=19. p1 has D=8, remove D.", flush=True)
        child = get_context("spawn").Process(target=child_process, args=(path, bootstrap, topic, crash))
        child.start()
        child.join(timeout=40)
        if child.is_alive():
            child.kill()
            child.join()
            raise TimeoutError("consumer did not reach the crash point")
        check("old process exit", child.exitcode, {"split": 41, "before": 42, "after": 43}[crash])
        send(producer, topic, 1, 2, "C", 6)
        print("Produced p1:2 C=6 while the consumer was down.")
        final_position = 3
        final_c = 6
        if append_c7:
            send(producer, topic, 1, 3, "C", 7)
            print("Produced p1:3 C=7 while the consumer was down.")
            final_position = 4
            final_c = 7
        consumer = make_consumer(bootstrap, topic)
        try:
            with closing(open_database(path)) as db:
                reopened = ({0: 1 if crash == "before" else 2, 1: 1},
                            {"A": 19 if crash == "after" else 17, "D": 8})
                check("exact state after closing the old process", view(db), reopened)
                print("Reopened:", show(db))
                replay = read_partition(consumer, db, topic, 0, 2)
                replay.extend(read_partition(consumer, db, topic, 1, final_position))
                expected = [(0, 1)] if crash == "before" else []
                expected.extend((1, offset) for offset in range(1, final_position))
                check("exact records applied on restart", replay, expected)
                print("Applied on restart:", " ".join(f"p{p}:{o}" for p, o in replay))
                print("Final:", show(db))
                check("final checkpoints", view(db)[0], {0: 2, 1: final_position})
                check("final prices", view(db)[1], {"A": 19, "C": final_c})
        finally:
            consumer.close()
        print("PASS")
    finally:
        admin.delete_topics([topic], operation_timeout=10)[topic].result(15)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, default=9092)
    parser.add_argument("--split-commit", action="store_true")
    parser.add_argument("--append-c7", action="store_true")
    args = parser.parse_args()
    bootstrap = f"127.0.0.1:{args.port}"
    print(f"confluent-kafka {confluent_kafka.__version__}, SQLite {sqlite3.sqlite_version}", flush=True)
    producer = Producer({"bootstrap.servers": bootstrap, "message.timeout.ms": 9000})
    admin = AdminClient({"bootstrap.servers": bootstrap})
    with TemporaryDirectory() as work:
        for crash in (["split"] if args.split_commit else ["before", "after"]):
            run_case(bootstrap, Path(work) / f"{crash}.db", producer, admin, crash, args.append_c7)


if __name__ == "__main__":
    try:
        main()
    except AssertionError as error:
        raise SystemExit(f"FAIL {error}") from None
