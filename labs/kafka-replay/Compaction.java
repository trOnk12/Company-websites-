import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringSerializer;

/** Companion to Rebuild.java. Observe the cleaner instead of guessing when it ran. */
public final class Compaction {
    static Map<Long,String> read(KafkaConsumer<String,String> in, TopicPartition p, long end) {
        in.seek(p,0);
        var rows = new TreeMap<Long,String>();
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (in.position(p) < end) {
            Rebuild.check(System.nanoTime() < deadline, "Incomplete read " + rows);
            for (var row : in.poll(Duration.ofMillis(250)).records(p)) {
                if (row.offset() < end) rows.put(row.offset(), row.key() + "=" + row.value());
            }
        }
        return rows;
    }

    static void experiment(TopicPartition p, String original) throws Exception {
        var parts = List.of(p);
        try (var writer = new KafkaProducer<>(Rebuild.CONFIG, new StringSerializer(), new StringSerializer());
             var in = Rebuild.reader()) {
            in.assign(parts);
            Rebuild.put(writer,p,0,"A","15");
            Rebuild.put(writer,p,1,"C",original);
            var cut = in.endOffsets(parts);
            Rebuild.check(cut.get(p) == 2, "Unexpected end " + cut);
            var saved = read(in,p,cut.get(p));
            Rebuild.check(saved.equals(Map.of(0L,"A=15",1L,"C=" + original)), saved.toString());
            System.out.println("Saved before cleaning, end 2: " + saved);
            Rebuild.put(writer,p,2,"C","11");
            // Give the current segment time to age, then trigger a roll by writing D.
            Thread.sleep(1500);
            Rebuild.put(writer,p,3,"D","6");
            long end = in.endOffsets(parts).get(p);
            Rebuild.check(end == 4, "Unexpected end " + end);
            long deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos();
            var retained = read(in,p,end);
            while (retained.containsKey(1L)) {
                Rebuild.check(System.nanoTime() < deadline, "Cleaning not observed. Last read " + retained);
                Thread.sleep(500);
                retained = read(in,p,end);
            }
            Rebuild.check(retained.equals(Map.of(0L,"A=15",2L,"C=11",3L,"D=6")), retained.toString());
            System.out.println("After cleaning, end 4: " + retained);
            var historical = read(in,p,cut.get(p));
            Rebuild.check(historical.equals(Map.of(0L,"A=15")), historical.toString());
            System.out.println("Same end 2 after cleaning: " + historical);
            Rebuild.check(saved.get(1L).equals("C=" + original), "Lost the saved copy");
            System.out.println("PASS: saved copy still has " + saved.get(1L));
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("7")))
            throw new IllegalArgumentException("Usage: Compaction [7]");
        String topic = "course-cleaner-" + UUID.randomUUID();
        try (var admin = Admin.create(Rebuild.CONFIG)) {
            var spec = new NewTopic(topic,1,(short)1).configs(Map.of(
                "cleanup.policy","compact", "segment.ms","1000", "min.cleanable.dirty.ratio","0.01"));
            admin.createTopics(List.of(spec)).all().get(30,TimeUnit.SECONDS);
            try {
                System.out.println(topic);
                experiment(new TopicPartition(topic,0), args.length == 0 ? "9" : args[0]);
            } finally {
                admin.deleteTopics(List.of(topic)).all().get(30,TimeUnit.SECONDS);
            }
        }
    }
}
