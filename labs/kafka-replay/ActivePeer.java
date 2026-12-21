import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.consumer.RangeAssignor;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

/**
 * Two live Kafka group members share one SQLite bill. The first stops after
 * saving E7 in SQLite. The surviving member gets the abandoned partition.
 * Run on a disposable Kafka 4.1.1 broker, with shared_bill.py beside this file.
 */
public final class ActivePeer {
    private static final Duration LIMIT = Duration.ofSeconds(45);

    record Demo(String broker, String topic, String group, String rule, boolean checkpoint, Path dir) {
        TopicPartition part(int n) { return new TopicPartition(topic, n); }
        Path marker(String name) { return dir.resolve(name); }
        Path database() { return dir.resolve("bill.db"); }
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new IllegalStateException(message);
    }

    private static KafkaConsumer<String, String> consumer(Demo d, String role) {
        Properties p = new Properties();
        p.setProperty("bootstrap.servers", d.broker);
        p.setProperty("group.id", d.group);
        p.setProperty("client.id", role);
        p.setProperty("group.protocol", "classic");
        p.setProperty("partition.assignment.strategy", RangeAssignor.class.getName());
        p.setProperty("session.timeout.ms", "6000");
        p.setProperty("heartbeat.interval.ms", "1000");
        p.setProperty("enable.auto.commit", "false");
        p.setProperty("auto.offset.reset", "earliest");
        p.setProperty("max.poll.records", "1");
        var c = new KafkaConsumer<>(p, new StringDeserializer(), new StringDeserializer());
        c.subscribe(List.of(d.topic));
        return c;
    }

    private static void save(KafkaConsumer<String, String> c, TopicPartition p, long next) {
        c.commitSync(Map.of(p, new OffsetAndMetadata(next)), Duration.ofSeconds(10));
    }

    private static long saved(KafkaConsumer<String, String> c, TopicPartition p) {
        var offset = c.committed(Set.of(p), Duration.ofSeconds(10)).get(p);
        require(offset != null, "Missing offset for " + p.partition());
        return offset.offset();
    }

    private static String sql(Demo d, String... args) throws Exception {
        var command = new ArrayList<>(List.of("python3", "shared_bill.py", d.database().toString()));
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try {
            require(process.waitFor(15, TimeUnit.SECONDS), "SQLite operation timed out");
            String output = new String(process.getInputStream().readAllBytes()).strip();
            require(process.exitValue() == 0, "SQLite operation failed");
            return output;
        } finally {
            if (process.isAlive()) process.destroyForcibly().waitFor();
        }
    }

    private static String apply(Demo d, ConsumerRecord<String, String> record, String role) throws Exception {
        String result = sql(d, "apply", d.rule, record.key(), record.value());
        System.out.printf("%s partition=%d offset=%d id=%s receipt/new-addition=%s%n",
                role, record.partition(), record.offset(), record.key(), result);
        return result;
    }

    private static void first(Demo d) throws Exception {
        var c = consumer(d, "A");
        TopicPartition owned = null;
        long deadline = System.nanoTime() + LIMIT.toNanos();
        while (System.nanoTime() < deadline) {
            var records = c.poll(Duration.ofMillis(200));
            if (c.assignment().size() == 2 && !Files.exists(d.marker("a-alone"))) {
                Files.createFile(d.marker("a-alone"));
                System.out.println("A initially owns both partitions");
            }
            if (c.assignment().size() == 1 && owned == null) {
                owned = c.assignment().iterator().next();
                save(c, owned, 0);
                Files.writeString(d.marker("a-partition"), Integer.toString(owned.partition()));
                System.out.println("A now owns partition " + owned.partition());
            }
            if (!records.isEmpty()) {
                var r = records.iterator().next();
                require(owned != null && r.partition() == owned.partition()
                        && r.offset() == 0 && r.key().equals("E7"), "unexpected A record");
                waitFor(d.marker("b-saved"), LIMIT);
                require(apply(d, r, "A").equals("1 1"), "A must save E7 once");
                if (d.checkpoint) save(c, owned, 1);
                System.out.printf("A exits after SQL commit, offset checkpoint %d%n", d.checkpoint ? 1 : 0);
                System.out.flush();
                Runtime.getRuntime().halt(23);
            }
        }
        throw new IllegalStateException("A did not receive E7");
    }

    private static void waitFor(Path path, Duration limit) throws Exception {
        long deadline = System.nanoTime() + limit.toNanos();
        while (!Files.exists(path) && System.nanoTime() < deadline) Thread.sleep(20);
        require(Files.exists(path), "Waiting for " + path.getFileName() + " timed out");
    }

    private static void seed(Demo d, int a, int b) throws Exception {
        try (var producer = new KafkaProducer<>(Map.of("bootstrap.servers", d.broker),
                new StringSerializer(), new StringSerializer())) {
            for (var event : List.of(new ProducerRecord<>(d.topic, b, "E8", "5"),
                    new ProducerRecord<>(d.topic, a, "E7", "3"),
                    new ProducerRecord<>(d.topic, a, "E9", "2"))) {
                var location = producer.send(event).get(15, TimeUnit.SECONDS);
                long expected = event.key().equals("E9") ? 1 : 0;
                require(location.partition() == event.partition() && location.offset() == expected, "seed placement");
                System.out.printf("Produced %s partition=%d offset=%d amount=%s%n",
                        event.key(), location.partition(), location.offset(), event.value());
            }
        }
    }

    private static void test(Demo d, Admin admin) throws Exception {
        System.out.println("\nRule: " + d.rule + ", A commits offset: " + d.checkpoint);
        sql(d, "init");
        Process a = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), "ActivePeer", "worker",
                d.broker, d.topic, d.group, d.rule, Boolean.toString(d.checkpoint), d.dir.toString())
                .inheritIO().start();
        try {
            waitFor(d.marker("a-alone"), LIMIT);
            // B joins while A is alive, then stays in the same group throughout.
            try (var b = consumer(d, "B")) {
                int aPart = -1, bPart = -1;
                long deadline = System.nanoTime() + LIMIT.plusSeconds(35).toNanos();
                var received = new ArrayList<String>();
                boolean tookOver = false;
                while (System.nanoTime() < deadline) {
                    var records = b.poll(Duration.ofMillis(200));
                    if (bPart < 0 && b.assignment().size() == 1 && Files.exists(d.marker("a-partition"))) {
                        // Read the marker only after A's offset was committed.
                        String marker = Files.readString(d.marker("a-partition")).trim();
                        if (marker.isEmpty()) continue;
                        aPart = Integer.parseInt(marker);
                        bPart = b.assignment().iterator().next().partition();
                        require(aPart != bPart && a.isAlive(), "B must be active alongside A");
                        save(b, d.part(bPart), 0);
                        System.out.printf("Both active: A=%d B=%d, checkpoints 0/0%n", aPart, bPart);
                        seed(d, aPart, bPart);
                    }
                    if (bPart >= 0 && !tookOver && b.assignment().size() == 2) {
                        require(a.waitFor(5, TimeUnit.SECONDS) && a.exitValue() == 23, "A didn't crash as intended");
                        require(received.equals(List.of("E8")), "B didn't finish E8 before A exited");
                        long aNext = saved(b, d.part(aPart));
                        require(aNext == (d.checkpoint ? 1 : 0) && saved(b, d.part(bPart)) == 1, "wrong handoff offsets");
                        require(sql(d, "inspect").equals("E7=3 E8=5; total=18"), "wrong bill before replay");
                        System.out.printf("Same B now owns both partitions; A checkpoint=%d B checkpoint=1; total=18%n", aNext);
                        tookOver = true;
                    }
                    for (var r : records) {
                        require(bPart >= 0, "unexpected unseeded record");
                        if (r.key().equals("E8")) {
                            require(received.isEmpty() && r.partition() == bPart && r.offset() == 0 && a.isAlive(), "E8 timing");
                            require(apply(d, r, "B").equals("1 1"), "B must add E8");
                        } else {
                            require(tookOver && r.partition() == aPart, "record before handoff");
                            String want = r.key().equals("E7")
                                    ? (d.rule.equals("guard") ? "0 0" : "0 1") : "1 1";
                            require(apply(d, r, "B").equals(want), "incorrect receipt/addition for " + r.key());
                        }
                        save(b, d.part(r.partition()), r.offset() + 1);
                        received.add(r.key());
                        if (r.key().equals("E8")) Files.createFile(d.marker("b-saved"));
                    }
                    if (received.contains("E9")) {
                        var expected = d.checkpoint ? List.of("E8", "E9") : List.of("E8", "E7", "E9");
                        require(received.equals(expected), "wrong record sequence " + received);
                        int total = d.rule.equals("ignore-receipt") && !d.checkpoint ? 23 : 20;
                        String bill = sql(d, "inspect");
                        require(bill.equals("E7=3 E8=5 E9=2; total=" + total), bill);
                        require(saved(b, d.part(aPart)) == 2 && saved(b, d.part(bPart)) == 1, "wrong final offsets");
                        System.out.printf("B received %s, final checkpoints A=2 B=1; %s%n", received, bill);
                        return;
                    }
                }
                throw new IllegalStateException("B did not finish the handoff");
            }
        } finally {
            if (a.isAlive()) a.destroyForcibly().waitFor();
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 7 && args[0].equals("worker")) {
            first(new Demo(args[1], args[2], args[3], args[4], Boolean.parseBoolean(args[5]), Path.of(args[6])));
            return;
        }
        require(args.length <= 1 && (args.length == 0 || args[0].matches("[0-9]{1,5}")), "Usage: java ActivePeer [local broker port]");
        String broker = "127.0.0.1:" + (args.length == 0 ? 9092 : args[0]);
        try (Admin admin = Admin.create(Map.of("bootstrap.servers", broker))) {
            for (int i = 0; i < 3; i++) {
                String topic = "course-active-peer-" + UUID.randomUUID();
                var d = new Demo(broker, topic, topic + "-group", i == 0 ? "ignore-receipt" : "guard",
                        i == 2, Files.createTempDirectory("course-peer-"));
                try {
                    admin.createTopics(List.of(new NewTopic(topic, 2, (short) 1))).all().get(15, TimeUnit.SECONDS);
                    test(d, admin);
                    admin.deleteConsumerGroups(List.of(d.group)).all().get(15, TimeUnit.SECONDS);
                } finally {
                    admin.deleteTopics(List.of(topic)).all().get(15, TimeUnit.SECONDS);
                    try (var files = Files.walk(d.dir)) {
                        for (var file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
                    }
                }
            }
        }
        System.out.println("All three active-peer handoffs passed.");
    }
}
