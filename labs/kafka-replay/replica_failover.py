#!/usr/bin/env python3
"""Exercise Kafka 4.1.1 leader failover and write admission on disposable storage."""
import argparse
from contextlib import ExitStack, contextmanager
import json
import os
from pathlib import Path
import socket
import subprocess
from tempfile import TemporaryDirectory
from time import monotonic, sleep
from uuid import uuid4

import confluent_kafka
from confluent_kafka import Consumer, KafkaError, KafkaException, Producer, TopicPartition
from confluent_kafka.admin import AdminClient, NewTopic


TOPIC = "course-failover"
BROKERS = {1, 2, 3}
ENV = os.environ | {"KAFKA_HEAP_OPTS": "-Xms128m -Xmx384m",
                    "KAFKA_OPTS": "-XX:ActiveProcessorCount=2"}


def ports(count):
    with ExitStack() as stack:
        sockets = [stack.enter_context(socket.socket()) for _ in range(count)]
        for sock in sockets:
            sock.bind(("127.0.0.1", 0))
        return [sock.getsockname()[1] for sock in sockets]


class Cluster:
    def __init__(self, kafka, root):
        self.bin = kafka / "bin"
        self.root = root
        self.port = dict(enumerate(ports(4)))
        self.nodes = {}

    def prepare(self):
        storage = self.bin / "kafka-storage.sh"
        cluster_id = subprocess.check_output([storage, "random-uuid"], text=True, env=ENV).strip()
        for node, port in self.port.items():
            controller = node == 0
            role = "controller" if controller else "broker"
            listener = "CONTROLLER" if controller else "PLAINTEXT"
            config = f"""process.roles={role}
node.id={node}
controller.quorum.bootstrap.servers=127.0.0.1:{self.port[0]}
controller.listener.names=CONTROLLER
listener.security.protocol.map=PLAINTEXT:PLAINTEXT,CONTROLLER:PLAINTEXT
inter.broker.listener.name=PLAINTEXT
listeners={listener}://127.0.0.1:{port}
log.dirs={self.root / str(node)}
auto.create.topics.enable=false
unclean.leader.election.enable=false
replica.lag.time.max.ms=4000
"""
            if not controller:
                config += f"advertised.listeners=PLAINTEXT://127.0.0.1:{port}\n"
                config += "offsets.topic.num.partitions=1\noffsets.topic.replication.factor=1\n"
            self.config(node).write_text(config, encoding="utf-8")
        commands = []
        for node in self.port:
            mode = "--standalone" if node == 0 else "--no-initial-controllers"
            commands.append(subprocess.Popen(
                [storage, "format", mode, "-t", cluster_id, "-c", self.config(node)],
                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, env=ENV))
        for job in commands:
            output, _ = job.communicate(timeout=60)
            assert job.returncode == 0, output

    def config(self, node):
        return self.root / f"{node}.properties"

    def start(self, node):
        assert node not in self.nodes or self.nodes[node].poll() is not None
        logs = self.root / f"logs-{node}"
        logs.mkdir(exist_ok=True)
        with (logs / "process.log").open("ab") as log:
            self.nodes[node] = subprocess.Popen(
                [self.bin / "kafka-server-start.sh", self.config(node)],
                stdout=log, stderr=subprocess.STDOUT, env=ENV | {"LOG_DIR": str(logs)})

    def cut(self, node):
        process = self.nodes[node]
        assert process.poll() is None
        process.kill()
        assert process.wait(timeout=10) == -9

    @property
    def bootstrap(self):
        return ",".join(f"127.0.0.1:{self.port[node]}" for node in sorted(BROKERS)
                        if node in self.nodes and self.nodes[node].poll() is None)

    def close(self):
        live = [proc for proc in self.nodes.values() if proc.poll() is None]
        for proc in live:
            proc.terminate()
        for proc in live:
            try:
                proc.wait(timeout=12)
            except subprocess.TimeoutExpired:
                proc.kill()
                proc.wait(timeout=5)


@contextmanager
def cluster(kafka):
    with TemporaryDirectory(prefix="kafka-course-replicas-") as directory:
        c = Cluster(kafka, Path(directory))
        try:
            c.prepare()
            for node in c.port:
                c.start(node)
            yield c
        except Exception:
            for node in c.nodes:
                path = c.root / f"logs-{node}/process.log"
                print(f"Node {node} tail: {path.read_text(errors='replace')[-1000:]}", flush=True)
            raise
        finally:
            c.close()


def wait_for(c, ready, topic=None):
    admin = AdminClient({"bootstrap.servers": c.bootstrap, "log_level": 0})
    deadline = monotonic() + 55
    while monotonic() < deadline:
        try:
            metadata = admin.list_topics(topic=topic, timeout=1.5)
            if ready(metadata):
                return metadata
        except KafkaException:
            pass
        sleep(0.2)
    raise RuntimeError(f"Metadata did not converge for {topic}")


def partition(c, isr, *, old_leader=None):
    def ready(m):
        topic = m.topics.get(TOPIC)
        p = topic.partitions.get(0) if topic and topic.error is None else None
        return p and p.error is None and set(p.isrs) == isr and p.leader in isr and p.leader != old_leader

    p = wait_for(c, ready, TOPIC).topics[TOPIC].partitions[0]
    assert set(p.replicas) == BROKERS
    return {"leader": p.leader, "isr": sorted(p.isrs)}


def send(c, name, acks, expected_offset=None, expected_error=None):
    # Disable producer retries to expose the first broker response verbatim.
    producer = Producer({"bootstrap.servers": c.bootstrap, "log_level": 0,
                         "enable.idempotence": False, "retries": 0,
                         "acks": str(acks), "message.timeout.ms": 20000})
    metadata = producer.list_topics(topic=TOPIC, timeout=12)
    assert metadata.topics[TOPIC].partitions[0].leader in c.nodes
    receipt = []
    producer.produce(TOPIC, key=name, value=name, partition=0,
                     on_delivery=lambda err, msg: receipt.append((err, msg.offset())))
    assert producer.flush(23) == 0 and len(receipt) == 1
    error, offset = receipt[0]
    if expected_error is not None:
        assert error is not None and error.code() == expected_error, error
        return {"send": name, "acks": acks, "error": error.name()}
    assert error is None and offset == expected_offset, (error, offset)
    return {"send": name, "acks": acks, "offset": offset}


def inspect(c, expected):
    consumer = Consumer({"bootstrap.servers": c.bootstrap, "group.id": str(uuid4()),
                         "enable.auto.commit": False, "log_level": 0})
    try:
        consumer.assign([TopicPartition(TOPIC, 0, 0)])
        observed = []
        deadline = monotonic() + 12
        while len(observed) < len(expected) and monotonic() < deadline:
            msg = consumer.poll(0.5)
            if msg is not None:
                assert not msg.error(), msg.error()
                observed.append((msg.offset(), msg.value().decode()))
        assert observed == list(enumerate(expected)), observed
        assert consumer.get_watermark_offsets(TopicPartition(TOPIC, 0), timeout=6) == (0, len(expected))
        return observed
    finally:
        consumer.close()


def record(stage, state, **facts):
    print(json.dumps({"stage": stage, **state, **facts}), flush=True)


def run(kafka, allow_leader_only):
    with cluster(kafka) as c:
        wait_for(c, lambda m: set(m.brokers) == BROKERS)
        admin = AdminClient({"bootstrap.servers": c.bootstrap, "log_level": 0})
        topic = NewTopic(TOPIC, 1, 3, config={"min.insync.replicas": "2"})
        admin.create_topics([topic], operation_timeout=15)[TOPIC].result(20)
        initial = partition(c, BROKERS)
        record("healthy", initial, delivery=send(c, "A", "all", 0))
        old_leader = initial["leader"]
        c.cut(old_leader)
        two = BROKERS - {old_leader}
        failed_over = partition(c, two, old_leader=old_leader)
        record("after-leader-exit", failed_over, stopped=old_leader, recovered_log=inspect(c, ["A"]),
               delivery=send(c, "B", "all", 1))
        leader = failed_over["leader"]
        follower, = two - {leader}
        c.cut(follower)
        one = partition(c, {leader})
        error = send(c, "C", "all", expected_error=KafkaError.NOT_ENOUGH_REPLICAS)
        record("below-minimum", one, stopped=follower, delivery=error,
               readable_log=inspect(c, ["A", "B"]))
        if allow_leader_only:
            record("weakened-policy", one, delivery=send(c, "D", "1", 2))

        c.start(follower)
        restored = partition(c, two)
        if allow_leader_only:
            record("caught-up", restored, final_log=inspect(c, ["A", "B", "D"]))
            raise SystemExit("FAIL: leader-only acknowledgement violated the two-replica rule")
        record("caught-up", restored, delivery=send(c, "C", "all", 2), final_log=inspect(c, ["A", "B", "C"]))
        print("PASS: failover preserved A, and C was admitted only after the ISR recovered")


if __name__ == "__main__":
    if not __debug__:
        raise SystemExit("Run with Python assertions enabled")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--kafka-dir", type=Path, required=True)
    parser.add_argument("--allow-leader-only", action="store_true")
    args = parser.parse_args()
    print(f"confluent-kafka {confluent_kafka.__version__}", flush=True)
    run(args.kafka_dir.resolve(), args.allow_leader_only)
