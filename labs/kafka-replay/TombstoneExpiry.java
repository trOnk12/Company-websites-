import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.*;

/** Disposable Kafka 4.1.1 only. A null value means delete the key. */
public final class TombstoneExpiry {
    record Entry(String key, String value) {}
    static final Map<String,Object> CONFIG = new HashMap<>(Map.of(
        "bootstrap.servers", "127.0.0.1:9092", "default.api.timeout.ms", 30000));

    static void require(boolean ok, String evidence) {
        if (!ok) throw new AssertionError(evidence);
    }

    static Map<Long,Entry> read(KafkaConsumer<String,String> in, TopicPartition p,
                                long from, long end) {
        in.seek(p, from);
        var rows = new TreeMap<Long,Entry>();
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (in.position(p) < end) {
            require(System.nanoTime() < deadline, "Incomplete scan " + rows);
            for (var r : in.poll(Duration.ofMillis(200)).records(p)) {
                if (r.offset() < end) rows.put(r.offset(), new Entry(r.key(), r.value()));
            }
        }
        return rows;
    }

    static void apply(Map<String,String> state, Map<Long,Entry> rows) {
        rows.values().forEach(r -> {
            if (r.value() == null) state.remove(r.key());
            else state.put(r.key(), r.value());
        });
    }

    static long put(KafkaProducer<String,String> out, TopicPartition p,
                    String key, String value) throws Exception {
        return out.send(new ProducerRecord<>(p.topic(), p.partition(), key, value))
            .get(15, TimeUnit.SECONDS).offset();
    }

    static void run(TopicPartition p, String price) throws Exception {
        var props = new HashMap<>(CONFIG);
        props.put("enable.auto.commit", false);
        props.put("auto.offset.reset", "none");
        try (var out = new KafkaProducer<>(CONFIG, new StringSerializer(), new StringSerializer());
             var in = new KafkaConsumer<>(props, new StringDeserializer(), new StringDeserializer())) {
            in.assign(List.of(p));
            require(put(out,p,"A","15") == 0, "A offset");
            require(put(out,p,"B",price) == 1, "B offset");
            long checkpoint = in.endOffsets(List.of(p)).get(p);
            var saved = new TreeMap<String,String>();
            apply(saved, read(in,p,0,checkpoint));
            require(saved.equals(Map.of("A","15","B",price)), saved.toString());
            System.out.println("Saved at next offset " + checkpoint + ": " + saved);

            require(put(out,p,"B",null) == 2, "Delete offset");
            var before = read(in,p,checkpoint,3);
            require(before.equals(Map.of(2L,new Entry("B",null))), before.toString());
            var caughtUp = new TreeMap<>(saved);
            apply(caughtUp,before);
            require(caughtUp.equals(Map.of("A","15")), caughtUp.toString());
            System.out.println("Retained delete at offset 2: " + before + "; resume " + caughtUp);

            // C is a real price update. Rewriting it also rolls segments and supplies
            // dirty data so the cleaner can revisit the earlier deletion.
            long deadline = System.nanoTime() + Duration.ofSeconds(80).toNanos();
            long end;
            Map<Long,Entry> retained;
            boolean observedCleanedValue = false;
            do {
                Thread.sleep(1100);
                end = put(out,p,"C","6") + 1;
                retained = read(in,p,0,end);
                boolean oldValueGone = !retained.containsKey(1L);
                boolean tombstonePresent = retained.containsKey(2L);
                // The initial read already proved the deletion reached the broker.
                if (oldValueGone && tombstonePresent && !observedCleanedValue) {
                    observedCleanedValue = true;
                    System.out.println("Cleaner removed old B value; deletion still readable");
                }
                require(System.nanoTime() < deadline, "Expiry not observed: " + retained);
            } while (retained.values().stream().anyMatch(r -> r.key().equals("B")));

            var missed = new TreeMap<>(saved);
            apply(missed, read(in,p,checkpoint,end));
            var rebuilt = new TreeMap<String,String>();
            apply(rebuilt, read(in,p,0,end));
            require(rebuilt.equals(Map.of("A","15","C","6")), rebuilt.toString());
            var skipped = new TreeMap<String,String>();
            apply(skipped, read(in,p,checkpoint,end));
            require(skipped.equals(Map.of("C","6")), skipped.toString());
            var wrong = new TreeMap<>(rebuilt);
            wrong.put("B",price);
            require(missed.equals(wrong), missed.toString());
            // Same exclusive end, two different materialized states.
            System.out.println("No B record remains in scan [0," + end + ")");
            System.out.println("Resume saved cache: " + missed);
            System.out.println("Rebuild empty cache: " + rebuilt);
            System.out.println("Start empty at checkpoint: " + skipped);
            System.out.println("PASS: resuming stale state silently resurrects B");
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 2 || (args.length >= 1 && !args[0].matches("[0-9]+")))
            throw new IllegalArgumentException("Usage: TombstoneExpiry [B-price] [local-port]");
        if (args.length == 2) CONFIG.put("bootstrap.servers", "127.0.0.1:" + Integer.parseInt(args[1]));
        String topic = "course-expiry-" + UUID.randomUUID();
        try (var admin = Admin.create(CONFIG)) {
            var spec = new NewTopic(topic,1,(short)1).configs(Map.of(
                "cleanup.policy","compact", "segment.ms","1000",
                "delete.retention.ms","3000", "min.cleanable.dirty.ratio","0.01"));
            admin.createTopics(List.of(spec)).all().get(30,TimeUnit.SECONDS);
            try {
                run(new TopicPartition(topic,0), args.length == 0 ? "4" : args[0]);
            } finally {
                admin.deleteTopics(List.of(topic)).all().get(30,TimeUnit.SECONDS);
            }
        }
    }
}
