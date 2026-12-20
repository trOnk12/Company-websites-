import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.*;

/** Run only on a disposable Kafka 4.1.1 broker. No consumer group or external store. */
public final class Rebuild {
    static final Map<String,Object> CONFIG = Map.of(
        "bootstrap.servers", "127.0.0.1:9092", "default.api.timeout.ms", 30000);
    static final Map<String,String> EXPECTED = Map.of("A","15", "C","9");

    static void check(boolean ok, String evidence) {
        if (!ok) throw new AssertionError(evidence);
    }

    static void put(KafkaProducer<String,String> writer, TopicPartition p,
                    long offset, String key, String price) throws Exception {
        var record = new ProducerRecord<>(p.topic(), p.partition(), key, price);
        var ack = writer.send(record).get(15, TimeUnit.SECONDS);
        check(ack.partition() == p.partition() && ack.offset() == offset, ack.toString());
        System.out.printf("P%d@%d %s=%s%n", ack.partition(), ack.offset(), key, price);
    }

    static List<Long> vector(List<TopicPartition> parts, Map<TopicPartition,Long> offsets) {
        return parts.stream().map(offsets::get).toList();
    }

    static KafkaConsumer<String,String> reader() {
        var props = new HashMap<>(CONFIG);
        props.put("enable.auto.commit", false);
        props.put("auto.offset.reset", "none");
        // Even a single record per poll must work.
        props.put("max.poll.records", 1);
        return new KafkaConsumer<>(props, new StringDeserializer(), new StringDeserializer());
    }

    static void scan(List<TopicPartition> parts, Map<TopicPartition,Long> start,
                     Map<TopicPartition,Long> stop, Map<String,String> prices) {
        try (var in = reader()) {
            in.assign(parts);
            for (var p : parts) in.seek(p, start.get(p));
            var next = new HashMap<>(start);
            long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (!next.equals(stop)) {
                check(System.nanoTime() < deadline, "Incomplete replay " + next + " target " + stop);
                var batch = in.poll(Duration.ofMillis(300));
                for (var p : parts) {
                    for (var row : batch.records(p)) {
                        if (row.offset() >= stop.get(p)) continue;
                        if (row.value() == null) prices.remove(row.key());
                        else prices.put(row.key(), row.value());
                    }
                    // poll can advance beyond the cut. Only claim the prefix applied here.
                    next.put(p, Math.min(in.position(p), stop.get(p)));
                    if (next.get(p).equals(stop.get(p))) in.pause(List.of(p));
                }
            }
            System.out.println("Applied through " + vector(parts, next) + " (exclusive) " + prices);
        }
    }

    static void experiment(String topic, boolean sameCount) throws Exception {
        var p0 = new TopicPartition(topic,0);
        var p1 = new TopicPartition(topic,1);
        var p2 = new TopicPartition(topic,2);
        var parts = List.of(p0,p1,p2);
        try (var out = new KafkaProducer<>(CONFIG, new StringSerializer(), new StringSerializer());
             var probe = reader()) {
            put(out,p0,0,"A","12");
            put(out,p0,1,"A","15");
            put(out,p0,2,"C","9");
            put(out,p1,0,"B","4");
            put(out,p1,1,"B",null);
            // The only writer is idle during this capture. No cleaner or concurrent writes.
            var start = probe.beginningOffsets(parts);
            var cut = probe.endOffsets(parts);
            check(vector(parts,start).equals(List.of(0L,0L,0L)), start.toString());
            check(vector(parts,cut).equals(List.of(3L,2L,0L)), cut.toString());
            System.out.println("Saved ends " + vector(parts,cut));
            put(out,p0,3,"C","11");
            if (!sameCount) {
                put(out,p1,2,"B","5");
                put(out,p2,0,"D","6");
            }
            var live = probe.endOffsets(parts);
            var expectedEnds = sameCount ? List.of(4L,2L,0L) : List.of(4L,3L,1L);
            check(vector(parts,live).equals(expectedEnds), live.toString());
            var latest = sameCount ? Map.of("A","15","C","11") :
                Map.of("A","15","B","5","C","11","D","6");

            System.out.println("Broken: use the new ends for the old report");
            var wrong = new TreeMap<String,String>();
            scan(parts,start,live,wrong);
            check(wrong.equals(latest) && !wrong.equals(EXPECTED), wrong.toString());
            System.out.println("Same count as report? " + (wrong.size() == EXPECTED.size()));

            System.out.println("Repair: use the saved ends and a fresh store");
            var prices = new TreeMap<String,String>();
            scan(parts,start,cut,prices);
            check(prices.equals(EXPECTED), "Wrong report " + prices);

            System.out.println("Resume: start at the saved ends with the repaired store");
            scan(parts,cut,live,prices);
            check(prices.equals(latest), "Missed a change " + prices);
            System.out.println("PASS: original report and subsequent changes verified");
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("--same-count")))
            throw new IllegalArgumentException("Usage: Rebuild [--same-count]");
        String topic = "course-prices-" + UUID.randomUUID();
        try (var admin = Admin.create(CONFIG)) {
            var spec = new NewTopic(topic,3,(short)1).configs(Map.of("cleanup.policy","delete"));
            admin.createTopics(List.of(spec)).all().get(30,TimeUnit.SECONDS);
            try {
                System.out.println(topic);
                experiment(topic,args.length == 1);
            } finally {
                admin.deleteTopics(List.of(topic)).all().get(30,TimeUnit.SECONDS);
            }
        }
    }
}
