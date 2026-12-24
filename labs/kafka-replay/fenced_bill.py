#!/usr/bin/env python3
"""Real Kafka reassignment and two PostgreSQL lock conflicts (disposable lab)."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from contextlib import ExitStack
import json
import os
import sys
import time
import uuid

import confluent_kafka as ck
from confluent_kafka.admin import AdminClient, NewTopic
import psycopg
from psycopg import sql

POLL_LIMIT = 40
A_POLL_MS = 15_000


def until(predicate, description, seconds=POLL_LIMIT):
    deadline = time.monotonic() + seconds
    while time.monotonic() < deadline:
        result = predicate()
        if result:
            return result
        time.sleep(0.02)
    raise RuntimeError(f"Timed out: {description}")


def connection(dsn, schema):
    c = psycopg.connect(dsn, autocommit=True, connect_timeout=10)
    c.execute(sql.SQL("SET search_path TO {}, pg_catalog").format(sql.Identifier(schema)))
    c.execute("SET default_transaction_isolation = 'read committed'")
    c.execute("SET statement_timeout = '20s'")
    c.execute("SET lock_timeout = '12s'")
    return c


def consumer(broker, group, topic, role):
    c = ck.Consumer({
        "bootstrap.servers": broker,
        "group.id": group,
        "client.id": role,
        "group.protocol": "classic",
        "partition.assignment.strategy": "range",
        "enable.auto.commit": False,
        "enable.auto.offset.store": False,
        "auto.offset.reset": "earliest",
        "session.timeout.ms": 6000,
        "heartbeat.interval.ms": 1000,
        "max.poll.interval.ms": A_POLL_MS if role == "A" else 60000,
    })
    c.subscribe([topic])
    return c


def poll(c):
    record = c.poll(0.15)
    if record is not None and record.error():
        raise ck.KafkaException(record.error())
    return record


def assigned(c):
    return {p.partition for p in c.assignment()}


def commit(c, topic, partition, next_offset):
    result = c.commit(offsets=[ck.TopicPartition(topic, partition, next_offset)], asynchronous=False)
    assert len(result) == 1 and result[0].error is None, result


def offsets(c, topic):
    positions = c.committed([ck.TopicPartition(topic, p) for p in (0, 1)], timeout=10)
    assert all(p.error is None for p in positions), positions
    return {p.partition: p.offset for p in positions}


def publish(producer, topic, partition, event, amount, expected_offset):
    seen = []

    def delivered(err, message):
        if err is not None:
            seen.append(str(err))
        else:
            seen.append((message.partition(), message.offset()))

    producer.produce(topic, partition=partition, key=event, value=str(amount), on_delivery=delivered)
    assert producer.flush(10) == 0
    assert seen == [(partition, expected_offset)], seen


def event(record):
    return (record.partition(), record.offset(),
            record.key().decode(), int(record.value().decode()))


def expect_record(c, partition, offset, event_id, amount):
    r = until(lambda: poll(c), f"record {event_id}")
    assert event(r) == (partition, offset, event_id, amount), event(r)
    return r


def apply_inside_transaction(c, record, owner, epoch, ignore_epoch=False):
    """The owner row stays locked until this entire transaction ends."""
    p, _, event_id, amount = event(record)
    current = c.execute(
        "SELECT owner, epoch FROM ownership WHERE partition = %s FOR UPDATE", (p,)
    ).fetchone()
    assert current is not None
    if current != (owner, epoch) and not ignore_epoch:
        return "stale"
    inserted = c.execute(
        """INSERT INTO receipt(id, partition, amount, writer, writer_epoch)
           VALUES (%s, %s, %s, %s, %s)
           ON CONFLICT (id) DO NOTHING RETURNING id""",
        (event_id, p, amount, owner, epoch),
    ).fetchone()
    if inserted is None:
        stored = c.execute("SELECT partition, amount FROM receipt WHERE id = %s", (event_id,)).fetchone()
        assert stored == (p, amount), (event_id, stored)
        return "duplicate"
    c.execute("UPDATE bill SET total = total + %s WHERE id = 1", (amount,))
    return "applied"


def apply(c, record, owner, epoch, ignore_epoch=False):
    with c.transaction():
        return apply_inside_transaction(c, record, owner, epoch, ignore_epoch)


def claim_inside_transaction(c, partition):
    changed = c.execute(
        "UPDATE ownership SET owner='B', epoch=epoch+1 "
        "WHERE partition=%s AND owner='A' AND epoch=1 RETURNING epoch", (partition,)
    ).fetchone()
    assert changed == (2,)


def claim(c, partition):
    with c.transaction():
        claim_inside_transaction(c, partition)


def bill(c):
    total = c.execute("SELECT total FROM bill WHERE id = 1").fetchone()[0]
    receipts = c.execute("SELECT id, partition, amount, writer, writer_epoch FROM receipt ORDER BY id").fetchall()
    return total, receipts


def wait_blocked(observer, waiter, blocker):
    blocker_pid, waiter_pid = blocker.info.backend_pid, waiter.info.backend_pid

    def blocking():
        pids = observer.execute("SELECT pg_blocking_pids(%s)", (waiter_pid,)).fetchone()[0]
        return pids if blocker_pid in pids else None

    actual = until(blocking, f"server {waiter_pid} blocked by {blocker_pid}", seconds=8)
    return {"waiter_pid": waiter_pid, "blocker_pid": blocker_pid, "blocking_pids": actual}


def run(dsn, broker, ignore_epoch, old_first):
    suffix = uuid.uuid4().hex
    schema = "fence_lab_" + suffix
    topic, group = "course-fence-" + suffix, "course-fence-group-" + suffix
    admin = AdminClient({"bootstrap.servers": broker})
    topic_created = False
    schema_created = False
    with psycopg.connect(dsn, autocommit=True, connect_timeout=10) as control:
        assert control.execute("SELECT inet_client_addr() IS NOT NULL").fetchone()[0], "Use networked PostgreSQL via TCP"
        try:
            control.execute(sql.SQL("CREATE SCHEMA {}").format(sql.Identifier(schema)))
            schema_created = True
            admin.create_topics([NewTopic(topic, num_partitions=2, replication_factor=1)])[topic].result(20)
            topic_created = True
            with ExitStack() as stack:
                a_db, b_db, observer = [stack.enter_context(connection(dsn, schema)) for _ in range(3)]
                pool = stack.enter_context(ThreadPoolExecutor(max_workers=1))
                producer = ck.Producer({"bootstrap.servers": broker, "acks": "all"})
                a = consumer(broker, group, topic, "A")
                stack.callback(a.close)
                until(lambda: poll(a) is None and assigned(a) == {0, 1}, "A initially owns both")
                b = consumer(broker, group, topic, "B")
                stack.callback(b.close)

                def two_members():
                    assert poll(a) is None and poll(b) is None
                    aa, bb = assigned(a), assigned(b)
                    return len(aa) == len(bb) == 1 and aa.isdisjoint(bb) and aa | bb == {0, 1}

                until(two_members, "both assigned one partition")
                pa, pb = next(iter(assigned(a))), next(iter(assigned(b)))
                print(f"Assigned A={pa}, B={pb}", flush=True)
                observer.execute("CREATE TABLE ownership(partition int PRIMARY KEY, owner text NOT NULL, epoch int NOT NULL)")
                observer.execute("INSERT INTO ownership VALUES (%s, 'A', 1), (%s, 'B', 1)", (pa, pb))
                observer.execute("CREATE TABLE bill(id int PRIMARY KEY, total int NOT NULL)")
                observer.execute("INSERT INTO bill VALUES (1, 10)")
                observer.execute("""CREATE TABLE receipt(
                    id text PRIMARY KEY, partition int NOT NULL, amount int NOT NULL,
                    writer text NOT NULL, writer_epoch int NOT NULL)""")
                commit(a, topic, pa, 0)
                commit(b, topic, pb, 0)

                # Both live owners write distinct receipts, then contend on one bill row.
                publish(producer, topic, pa, "E6", 4, 0)
                publish(producer, topic, pb, "E8", 5, 0)
                e6 = expect_record(a, pa, 0, "E6", 4)
                e8 = expect_record(b, pb, 0, "E8", 5)
                with a_db.transaction():
                    assert apply_inside_transaction(a_db, e6, "A", 1) == "applied"
                    peer_write = pool.submit(apply, b_db, e8, "B", 1)
                    bill_wait = wait_blocked(observer, b_db, a_db)
                    assert bill(observer) == (10, []), "Neither write has committed"
                assert peer_write.result(timeout=15) == "applied"
                assert bill(observer) == (19, [("E6", pa, 4, "A", 1), ("E8", pb, 5, "B", 1)])
                commit(a, topic, pa, 1)
                commit(b, topic, pb, 1)
                assert offsets(b, topic) == {pa: 1, pb: 1}
                print("Concurrent event writes committed: E6, E8, total=19", flush=True)

                # A holds E7 without acknowledging it, then stops calling poll.
                publish(producer, topic, pa, "E7", 3, 1)
                held = expect_record(a, pa, 1, "E7", 3)
                start = time.monotonic()
                replayed = expect_record(b, pa, 1, "E7", 3)
                elapsed_ms = round((time.monotonic() - start) * 1000)
                assert assigned(b) == {0, 1}
                assert offsets(b, topic) == {pa: 1, pb: 1}
                print(f"B took both partitions and read E7 again after {elapsed_ms} ms", flush=True)

                if old_first:
                    # Transfer: A locks the still-current database token first.
                    # Kafka has already reassigned the partition, but the DB claim must wait.
                    with a_db.transaction():
                        stale_outcome = apply_inside_transaction(a_db, held, "A", 1)
                        assert stale_outcome == "applied"
                        pending_claim = pool.submit(claim, b_db, pa)
                        ownership_wait = wait_blocked(observer, b_db, a_db)
                        assert bill(observer) == (19, [("E6", pa, 4, "A", 1), ("E8", pb, 5, "B", 1)])
                        assert observer.execute("SELECT owner, epoch FROM ownership WHERE partition=%s", (pa,)).fetchone() == ("A", 1)
                    pending_claim.result(timeout=15)
                else:
                    # B holds the new epoch update open while A attempts E7.
                    with b_db.transaction():
                        claim_inside_transaction(b_db, pa)
                        late_write = pool.submit(apply, a_db, held, "A", 1, ignore_epoch)
                        ownership_wait = wait_blocked(observer, a_db, b_db)
                        assert bill(observer)[0] == 19
                    stale_outcome = late_write.result(timeout=15)
                after_stale = bill(observer)
                assert observer.execute("SELECT owner, epoch FROM ownership WHERE partition=%s", (pa,)).fetchone() == ("B", 2)
                b_outcome = apply(b_db, replayed, "B", 2)
                commit(b, topic, pa, 2)
                publish(producer, topic, pa, "E9", 2, 2)
                e9 = expect_record(b, pa, 2, "E9", 2)
                assert apply(b_db, e9, "B", 2) == "applied"
                commit(b, topic, pa, 3)

                # Independent new SQL connection and broker checkpoint query.
                with connection(dsn, schema) as fresh:
                    total, receipts = bill(fresh)
                    owners = fresh.execute("SELECT partition, owner, epoch FROM ownership ORDER BY partition").fetchall()
                checkpoints = offsets(b, topic)
                assert total == 24 and checkpoints == {pa: 3, pb: 1}
                assert owners == sorted([(pa, "B", 2), (pb, "B", 1)])
                assert [(r[0], r[1], r[2]) for r in receipts] == [
                    ("E6", pa, 4), ("E7", pa, 3), ("E8", pb, 5), ("E9", pa, 2)]
                result = {
                    "versions": {"postgresql": control.execute("SHOW server_version").fetchone()[0],
                                 "confluent_kafka": ck.__version__, "librdkafka": ck.libversion()[0]},
                    "partitions": {"A": pa, "B": pb}, "broker_takeover_ms": elapsed_ms,
                    "schedule": "old-first" if old_first else "claim-first",
                    "bill_wait": bill_wait, "ownership_wait": ownership_wait,
                    "stale_outcome": stale_outcome, "bill_after_old_attempt": after_stale,
                    "replacement_E7_outcome": b_outcome, "final_bill": total,
                    "receipts": receipts, "owners": owners, "next_offsets": checkpoints,
                }
                print(json.dumps(result, indent=2), flush=True)
                if old_first:
                    assert (stale_outcome == "applied" and b_outcome == "duplicate"
                            and after_stale == (22, [("E6", pa, 4, "A", 1),
                                                     ("E7", pa, 3, "A", 1), ("E8", pb, 5, "B", 1)])
                            and receipts == [("E6", pa, 4, "A", 1), ("E7", pa, 3, "A", 1),
                                             ("E8", pb, 5, "B", 1), ("E9", pa, 2, "B", 2)]), (
                        "FAIL: old owner did not serialize before claim", stale_outcome, b_outcome, receipts)
                    print("PASS: old write serialized before database claim; replay deduplicated")
                else:
                    assert (stale_outcome == "stale"
                            and after_stale == (19, [("E6", pa, 4, "A", 1), ("E8", pb, 5, "B", 1)])
                            and b_outcome == "applied" and receipts == [
                                ("E6", pa, 4, "A", 1), ("E7", pa, 3, "B", 2),
                                ("E8", pb, 5, "B", 1), ("E9", pa, 2, "B", 2)]), (
                        "FAIL: stale owner wrote E7 despite epoch change", stale_outcome, b_outcome, receipts[1])
                    print("PASS: stale write rejected; replacement owns E7; bill and offsets agree")
        finally:
            # Never remove pre-existing objects: both names are generated for this run.
            if schema_created:
                control.execute(sql.SQL("DROP SCHEMA {} CASCADE").format(sql.Identifier(schema)))
            if topic_created:
                try:
                    admin.delete_consumer_groups([group])[group].result(15)
                except ck.KafkaException as error:
                    print(f"Group cleanup warning: {error}", file=sys.stderr)
                admin.delete_topics([topic])[topic].result(15)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--mutate", choices=["ignore-epoch"], help="deliberately ignore the ownership token")
    mode.add_argument("--old-first", action="store_true", help="old token lock precedes the database ownership change")
    args = parser.parse_args()
    if not __debug__:
        parser.error("Run without -O: assertions enforce the checks.")
    dsn, broker = os.getenv("LAB_DSN"), os.getenv("LAB_KAFKA")
    if not dsn or not broker:
        parser.error("Set LAB_DSN and LAB_KAFKA to disposable local services, never production.")
    run(dsn, broker, bool(args.mutate), args.old_first)


if __name__ == "__main__":
    main()
