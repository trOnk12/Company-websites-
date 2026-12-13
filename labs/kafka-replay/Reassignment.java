import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import static java.nio.file.StandardOpenOption.APPEND;
import static java.nio.file.StandardOpenOption.CREATE;

/** Reproduce a consumer process exit on either side of an offset commit. */
public final class Reassignment {
    private static final int CRASH_STATUS = 23;
    private static final List<String> EVENTS = List.of("E7", "E8");

    private enum Case {
        APPEND_BEFORE_CHECKPOINT,
        RECEIPT_BEFORE_CHECKPOINT,
        RECEIPT_AFTER_CHECKPOINT
    }

    record Fixture(String broker, String topic, String group, Case scenario, Path store) {
        TopicPartition partition() {
            return new TopicPartition(topic, 0);
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 6 && args[0].equals("worker")) {
            failFirstWorker(new Fixture(args[1], args[2], args[3], Case.valueOf(args[4]), Path.of(args[5])));
            throw new IllegalStateException("The first worker should have exited at the crash point.");
        }

        if (args.length > 1 || (args.length == 1 && !args[0].matches("[0-9]{1,5}"))) {
            throw new IllegalArgumentException("Usage: java Reassignment [local broker port]");
        }
        String broker = "127.0.0.1:" + (args.length == 0 ? "9092" : args[0]);
        String topic = "course-handoff-" + UUID.randomUUID();
        List<String> groups = new ArrayList<>();
        try (Admin admin = Admin.create(Map.of("bootstrap.servers", broker))) {
            admin.createTopics(List.of(new NewTopic(topic, 1, (short) 1))).all().get(15, TimeUnit.SECONDS);
            try {
                seed(broker, topic);
                for (Case scenario : Case.values()) {
                    String group = topic + "-" + scenario.ordinal();
                    groups.add(group);
                    Path store = Files.createTempDirectory("kafka-course-receipts-");
                    try {
                        observeHandoff(new Fixture(broker, topic, group, scenario, store));
                    } finally {
                        try (var files = Files.list(store)) {
                            for (Path file : files.toList()) Files.delete(file);
                        }
                        Files.delete(store);
                    }
                }
            } finally {
                admin.deleteTopics(List.of(topic)).all().get(15, TimeUnit.SECONDS);
            }
            admin.deleteConsumerGroups(groups).all().get(15, TimeUnit.SECONDS);
        }
        System.out.println("All three handoffs matched the predicted offsets and effects.");
    }

    private static void seed(String broker, String topic) throws Exception {
        try (var producer = new KafkaProducer<>(
                Map.of("bootstrap.servers", broker), new StringSerializer(), new StringSerializer())) {
            for (int i = 0; i < EVENTS.size(); i++) {
                String event = EVENTS.get(i);
                var saved = producer.send(new ProducerRecord<>(topic, 0, event, event)).get(15, TimeUnit.SECONDS);
                require(saved.partition() == 0 && saved.offset() == i, "Unexpected placement for " + event);
                System.out.printf("Published %s to %s[0] offset %d%n", event, topic, saved.offset());
            }
        }
    }

    private static KafkaConsumer<String, String> consumer(Fixture fixture, String role, String reset) {
        Properties props = new Properties();
        props.setProperty("bootstrap.servers", fixture.broker());
        props.setProperty("group.id", fixture.group());
        props.setProperty("client.id", role);
        props.setProperty("group.protocol", "classic");
        props.setProperty("enable.auto.commit", "false");
        props.setProperty("session.timeout.ms", "6000");
        props.setProperty("heartbeat.interval.ms", "1000");
        props.setProperty("auto.offset.reset", reset);
        props.setProperty("max.poll.records", "1");
        var client = new KafkaConsumer<>(props, new StringDeserializer(), new StringDeserializer());
        client.subscribe(List.of(fixture.topic()));
        return client;
    }

    private static void failFirstWorker(Fixture fixture) throws Exception {
        var first = consumer(fixture, "worker-A", "earliest");
        var record = poll(first);
        require(first.assignment().equals(Set.of(fixture.partition())), "A never owned partition 0");
        require(record.offset() == 0 && record.value().equals("E7"), "A must start with E7 at offset 0");
        commit(first, fixture.partition(), 0);
        System.out.printf("A owns partition 0 in group %s and reads E7@0%n", fixture.group());
        apply(fixture, "E7");
        long checkpoint = 0;
        if (fixture.scenario() == Case.RECEIPT_AFTER_CHECKPOINT) {
            commit(first, fixture.partition(), 1);
            checkpoint = 1;
        }
        System.out.printf("A saved the E7 effect and exits abruptly with checkpoint %d%n", checkpoint);
        System.out.flush();
        Runtime.getRuntime().halt(CRASH_STATUS);
    }

    private static void observeHandoff(Fixture fixture) throws Exception {
        System.out.println("\n" + fixture.scenario());
        Process first = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), Reassignment.class.getName(),
                "worker", fixture.broker(), fixture.topic(), fixture.group(),
                fixture.scenario().name(), fixture.store().toString()).inheritIO().start();
        try {
            require(first.waitFor(45, TimeUnit.SECONDS) && first.exitValue() == CRASH_STATUS,
                    "A failed to reach the intended crash point.");
        } finally {
            if (first.isAlive()) first.destroyForcibly().waitFor();
        }

        long start = fixture.scenario() == Case.RECEIPT_AFTER_CHECKPOINT ? 1 : 0;
        List<String> received = new ArrayList<>();
        boolean replayAddedEffect = false;
        try (var second = consumer(fixture, "worker-B", "none")) {
            long next = start;
            while (next < EVENTS.size()) {
                var record = poll(second);
                if (received.isEmpty()) {
                    require(second.assignment().equals(Set.of(fixture.partition())), "B never took partition 0");
                    long saved = checkpoint(second, fixture.partition());
                    require(saved == start, "B saw unexpected committed offset " + saved);
                    System.out.printf("B owns partition 0 in the same group, checkpoint %d%n", saved);
                }
                require(record.offset() == next && record.value().equals(EVENTS.get((int) next)),
                        "Unexpected record: " + record);
                boolean applied = apply(fixture, record.value());
                if (record.value().equals("E7")) replayAddedEffect = applied;
                received.add(record.value() + "@" + record.offset());
                next++;
            }
            commit(second, fixture.partition(), next);
            require(checkpoint(second, fixture.partition()) == 2, "B did not advance the checkpoint to 2");
        }

        List<String> effects = effects(fixture);
        boolean unsafe = fixture.scenario() == Case.APPEND_BEFORE_CHECKPOINT;
        require(replayAddedEffect == unsafe, "Unexpected effect from replaying E7.");
        require(effects.equals(unsafe ? List.of("E7", "E7", "E8") : EVENTS), "Unexpected effects: " + effects);
        System.out.printf("B received %s, stored effects %s, final checkpoint 2%n", received, effects);
    }

    private static ConsumerRecord<String, String> poll(KafkaConsumer<String, String> consumer) {
        long until = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (System.nanoTime() < until) {
            var records = consumer.poll(Duration.ofMillis(500));
            if (!records.isEmpty()) return records.iterator().next();
        }
        throw new IllegalStateException("No record arrived within 30 seconds; check the local broker and group.");
    }

    private static void commit(KafkaConsumer<String, String> consumer, TopicPartition partition, long offset) {
        consumer.commitSync(Map.of(partition, new OffsetAndMetadata(offset)), Duration.ofSeconds(10));
    }

    private static long checkpoint(KafkaConsumer<String, String> consumer, TopicPartition partition) {
        var saved = consumer.committed(Set.of(partition), Duration.ofSeconds(10)).get(partition);
        require(saved != null, "Missing committed offset");
        return saved.offset();
    }

    private static boolean apply(Fixture fixture, String event) throws Exception {
        if (fixture.scenario() == Case.APPEND_BEFORE_CHECKPOINT) {
            Files.writeString(fixture.store().resolve("effects"), event + "\n", CREATE, APPEND);
            return true;
        }
        // The existence of the receipt file is the entire effect.
        try {
            Files.createFile(fixture.store().resolve(event));
            return true;
        } catch (FileAlreadyExistsException alreadyApplied) {
            return false;
        }
    }

    private static List<String> effects(Fixture fixture) throws Exception {
        if (fixture.scenario() == Case.APPEND_BEFORE_CHECKPOINT) {
            return Files.readAllLines(fixture.store().resolve("effects"));
        }
        try (var files = Files.list(fixture.store())) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new IllegalStateException(reason);
    }
}
