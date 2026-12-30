#!/usr/bin/env python3
"""Run the outbox decision across a disposable Kafka 4.1.1 process restart."""
import argparse
from contextlib import closing, contextmanager
import json
import os
from pathlib import Path
import socket
import sqlite3
import subprocess
import sys
import tempfile
from time import monotonic, sleep
from uuid import uuid4

import confluent_kafka
from confluent_kafka import Consumer, KafkaError, KafkaException, Producer, TopicPartition
from confluent_kafka.admin import AdminClient, NewTopic


PAYMENTS = [("E7", 700), ("E8", 700)]
CRASH_AFTER_ACK = 87


def free_port():
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        return sock.getsockname()[1]


def initialise(kafka, root):
    broker_port = free_port()
    controller_port = free_port()
    while broker_port == controller_port:
        controller_port = free_port()
    config = root / "broker.properties"
    config.write_text(f"""process.roles=broker,controller
node.id=1
controller.quorum.bootstrap.servers=127.0.0.1:{controller_port}
listeners=PLAINTEXT://127.0.0.1:{broker_port},CONTROLLER://127.0.0.1:{controller_port}
advertised.listeners=PLAINTEXT://127.0.0.1:{broker_port}
inter.broker.listener.name=PLAINTEXT
controller.listener.names=CONTROLLER
listener.security.protocol.map=CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT
log.dirs={root / 'broker-data'}
num.partitions=1
auto.create.topics.enable=false
offsets.topic.replication.factor=1
""", encoding="utf-8")
    bin_dir = kafka / "bin"
    cluster = subprocess.check_output([bin_dir / "kafka-storage.sh", "random-uuid"], text=True).strip()
    subprocess.run([bin_dir / "kafka-storage.sh", "format", "--standalone",
                    "-t", cluster, "-c", config], check=True, stdout=subprocess.DEVNULL)
    return config, f"127.0.0.1:{broker_port}"


def admin(address):
    return AdminClient({"bootstrap.servers": address, "log_level": 0})


@contextmanager
def broker(kafka, config, address, logfile):
    env = os.environ | {"KAFKA_HEAP_OPTS": "-Xms256m -Xmx512m"}
    with logfile.open("wb") as log:
        proc = subprocess.Popen([kafka / "bin/kafka-server-start.sh", config],
                                stdout=log, stderr=subprocess.STDOUT, env=env)
        try:
            client = admin(address)
            deadline = monotonic() + 40
            while monotonic() < deadline and proc.poll() is None:
                try:
                    metadata = client.list_topics(timeout=0.6)
                except KafkaException:
                    sleep(0.1)
                    continue
                if metadata.brokers:
                    break
            else:
                raise RuntimeError(logfile.read_text(errors="replace")[-5000:])
            yield proc
        finally:
            if proc.poll() is None:
                proc.terminate()
                try:
                    proc.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    proc.kill()
                    proc.wait(timeout=5)


def db_open(path):
    return sqlite3.connect(path)


def pending(path):
    with closing(db_open(path)) as db:
        return list(db.execute("SELECT id, cents FROM outbox WHERE sent=0 ORDER BY id"))


def send(producer, topic, event):
    received = []
    event_id, cents = event
    producer.produce(topic, key=event_id, value=str(cents), partition=0,
                     on_delivery=lambda error, message: received.append((error, message)))
    assert producer.flush(12) == 0 and len(received) == 1
    return received[0]


def producer_at(address, timeout_ms=10000):
    return Producer({"bootstrap.servers": address, "enable.idempotence": True,
                     "acks": "all", "message.timeout.ms": timeout_ms, "log_level": 0})


def publish_child(address, topic, box, crash):
    p = producer_at(address)
    offsets = []
    for event in pending(box):
        error, message = send(p, topic, event)
        assert error is None, error
        offsets.append([message.offset(), *event])
        if crash:
            print(json.dumps({"ack_before_exit": offsets}), flush=True)
            os._exit(CRASH_AFTER_ACK)
        with closing(db_open(box)) as db, db:
            assert db.execute("UPDATE outbox SET sent=1 WHERE id=? AND sent=0",
                              (event[0],)).rowcount == 1
    print(json.dumps({"retry_acks": offsets}), flush=True)


def publish(address, topic, box, crash=False):
    mode = "--child-crash" if crash else "--child-send"
    result = subprocess.run([sys.executable, __file__, mode, address, topic, str(box)],
                            capture_output=True, text=True, timeout=30)
    assert result.returncode == (CRASH_AFTER_ACK if crash else 0), result.stderr
    return json.loads(result.stdout)


def read_log(address, topic):
    consumer = Consumer({"bootstrap.servers": address, "group.id": str(uuid4()),
                         "enable.auto.commit": False, "log_level": 0})
    try:
        start, end = consumer.get_watermark_offsets(TopicPartition(topic, 0), timeout=12)
        assert start == 0, (start, end)
        rows = []
        if end:
            consumer.assign([TopicPartition(topic, 0, start)])
        deadline = monotonic() + 10
        while len(rows) < end and monotonic() < deadline:
            message = consumer.poll(0.5)
            if message is None:
                continue
            assert not message.error(), message.error()
            rows.append([message.offset(), message.key().decode(), int(message.value())])
        assert [row[0] for row in rows] == list(range(end)), rows
        return rows
    finally:
        consumer.close()


def apply(address, topic, path, guarded):
    rows = read_log(address, topic)
    applied = []
    with closing(db_open(path)) as db:
        db.executescript("""CREATE TABLE receipts (id TEXT PRIMARY KEY, cents INT);
                           CREATE TABLE bill (cents INT);
                           INSERT INTO bill VALUES (0);""")
        for _, event, cents in rows:
            with db:
                inserted = db.execute(
                    "INSERT INTO receipts VALUES (?, ?) ON CONFLICT(id) DO NOTHING",
                    (event, cents),
                ).rowcount
                if inserted or not guarded:
                    db.execute("UPDATE bill SET cents=cents+?", (cents,))
                    applied.append(event)
    with closing(db_open(path)) as db:
        receipts = list(db.execute("SELECT id, cents FROM receipts ORDER BY id"))
        assert receipts == PAYMENTS, receipts
        total = db.execute("SELECT cents FROM bill").fetchone()[0]
    return {"applied": applied, "total_cents": total}


def run(kafka, case):
    after = case != "before-append"
    guarded = case != "after-append-broken"
    with tempfile.TemporaryDirectory(prefix="kafka-course-outbox-") as directory:
        root = Path(directory)
        config, address = initialise(kafka, root)
        box = root / "outbox.sqlite"
        with closing(db_open(box)) as db, db:
            db.execute("CREATE TABLE outbox (id TEXT PRIMARY KEY, cents INT, sent INT)")
            db.executemany("INSERT INTO outbox VALUES (?, ?, 0)", PAYMENTS)
        topic = "course-outbox"
        old_ack = None
        with broker(kafka, config, address, root / "first.log") as proc:
            cf = admin(address)
            cf.create_topics([NewTopic(topic, 1, 1)])[topic].result(12)
            if after:
                old_ack = publish(address, topic, box, crash=True)["ack_before_exit"]
                assert old_ack == [[0, "E7", 700]], old_ack
            assert pending(box) == PAYMENTS
            proc.kill()
            assert proc.wait(timeout=10) == -9

        # A fresh producer attempts delivery while the only broker is down.
        offline = producer_at(address, timeout_ms=1200)
        error, _ = send(offline, topic, PAYMENTS[0])
        assert error is not None and error.code() == KafkaError._MSG_TIMED_OUT, error
        assert pending(box) == PAYMENTS

        with broker(kafka, config, address, root / "restart.log"):
            preserved = read_log(address, topic)
            assert preserved == ([[0, "E7", 700]] if after else []), preserved
            retry = publish(address, topic, box)["retry_acks"]
            assert retry == [[int(after), "E7", 700], [int(after) + 1, "E8", 700]], retry
            assert not pending(box)
            history = read_log(address, topic)
            assert history == preserved + retry, history
            bill = apply(address, topic, root / "ledger.sqlite", guarded)
            expected_applied = ["E7", "E8"] if guarded else ["E7", "E7", "E8"]
            assert bill["applied"] == expected_applied
            assert bill["total_cents"] == (1400 if guarded else 2100)
            print(json.dumps({"case": case, "broker_exit": -9, "first_ack": old_ack,
                              "attempt_while_down": error.name(),
                              "pending_after_outage": ["E7", "E8"], "reopened_log": preserved,
                              "new_session_acks": retry, "final_log": history, **bill}), flush=True)
            if bill["total_cents"] != 1400:
                raise SystemExit("FAIL: one business charge was applied twice")
            print("PASS: E7 and E8 each charged once")


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Run with Python assertions enabled")
    if len(sys.argv) > 1 and sys.argv[1] in ("--child-crash", "--child-send"):
        mode, child_address, child_topic, child_box = sys.argv[1:]
        publish_child(child_address, child_topic, Path(child_box), mode == "--child-crash")
    else:
        parser = argparse.ArgumentParser(description=__doc__)
        parser.add_argument("--kafka-dir", type=Path, required=True)
        parser.add_argument("case", choices=["before-append", "after-append", "after-append-broken"])
        args = parser.parse_args()
        print(f"confluent-kafka {confluent_kafka.__version__}, SQLite {sqlite3.sqlite_version}", flush=True)
        run(args.kafka_dir.resolve(), args.case)
