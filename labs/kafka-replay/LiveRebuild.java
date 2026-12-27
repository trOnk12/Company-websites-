import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.*;

/** Local Kafka only. The serving state is one immutable map and its next offset. */
public final class LiveRebuild {
    record View(long next, Map<String,String> prices) {
        View { prices = Map.copyOf(prices); }
        public String toString() { return next + " " + new TreeMap<>(prices); }
    }

    static final Map<String,Object> CONFIG = new HashMap<>(Map.of(
        "bootstrap.servers", "127.0.0.1:9092", "default.api.timeout.ms", 30000));

    static void require(boolean ok, String evidence) {
        if (!ok) throw new AssertionError(evidence);
    }

    static KafkaConsumer<String,String> consumer(TopicPartition p) {
        var config = new HashMap<>(CONFIG);
        config.put("enable.auto.commit", false);
        config.put("auto.offset.reset", "none");
        // Force one record at a time, even when later records are already available.
        config.put("max.poll.records", 1);
        var in = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer());
        in.assign(List.of(p));
        return in;
    }

    static View read(KafkaConsumer<String,String> in, TopicPartition p, View before, long end) {
        require(end >= before.next(), "Cannot rewind an existing view");
        var prices = new TreeMap<>(before.prices());
        in.seek(p,before.next());
        long next = before.next();
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (next < end) {
            require(System.nanoTime() < deadline, "Incomplete scan at " + next);
            for (var r : in.poll(Duration.ofMillis(200)).records(p)) {
                if (r.offset() >= end) continue;
                // This fixture keeps every record. A missing offset must fail the test.
                require(r.offset() == next, "Missing offset " + next);
                if (r.value() == null) prices.remove(r.key());
                else prices.put(r.key(),r.value());
                next++;
            }
        }
        return new View(next,prices);
    }

    static void put(KafkaProducer<String,String> out, TopicPartition p,
                    long offset, String key, String value) throws Exception {
        var ack = out.send(new ProducerRecord<>(p.topic(),p.partition(),key,value))
            .get(15,TimeUnit.SECONDS);
        require(ack.offset() == offset, "Unexpected write offset " + ack.offset());
    }

    static void expect(View v, long next, Map<String,String> prices) {
        require(v.equals(new View(next,prices)), "Unexpected view " + v);
    }

    // Only the active reader uses this consumer. A lost comparison causes a reread
    // from the newly installed view instead of publishing work based on the old one.
    static void advance(KafkaConsumer<String,String> in, TopicPartition p,
                        AtomicReference<View> serving, long end) {
        while (true) {
            View old = serving.get();
            if (old.next() >= end) return;
            View updated = read(in,p,old,end);
            if (serving.compareAndSet(old,updated)) return;
        }
    }

    static void run(TopicPartition p, String latePrice, boolean unsafeSwitch, boolean unsafeWriter) throws Exception {
        var worker = Executors.newSingleThreadExecutor();
        try (var out = new KafkaProducer<>(CONFIG,new StringSerializer(),new StringSerializer());
             var rebuild = consumer(p)) {
            put(out,p,0,"A","15");
            put(out,p,1,"B","4");
            put(out,p,2,"B",null);
            put(out,p,3,"C","6");
            var empty = new View(0,Map.of());
            long cut = rebuild.endOffsets(List.of(p)).get(p);
            require(cut == 4,"Wrong initial end");
            var serving = new AtomicReference<>(read(rebuild,p,empty,cut));
            expect(serving.get(),4,Map.of("A","15","C","6"));
            View original = serving.get();

            // Pause the private rebuild after only the first record.
            View first = read(rebuild,p,empty,1);
            worker.submit(() -> {
                put(out,p,4,"A","17");
                put(out,p,5,"C",null);
                put(out,p,6,"D","8");
                try (var active = consumer(p)) { advance(active,p,serving,7); }
                return null;
            }).get(30,TimeUnit.SECONDS);
            expect(serving.get(),7,Map.of("A","17","D","8"));
            // An earlier request keeps its own coherent, immutable reply.
            expect(original,4,Map.of("A","15","C","6"));

            View candidate = read(rebuild,p,first,cut);
            expect(candidate,4,Map.of("A","15","C","6"));
            System.out.println("Active " + serving.get() + "; premature swap would install " + candidate);
            // Do not actually regress the working reference. Test the bad policy on a copy.
            var broken = new AtomicReference<>(serving.get());
            broken.set(candidate);
            expect(broken.get(),4,Map.of("A","15","C","6"));

            View expected = serving.get();
            candidate = read(rebuild,p,candidate,expected.next());
            expect(candidate,7,Map.of("A","17","D","8"));

            // A new write reaches the active view AFTER the candidate caught up.
            worker.submit(() -> {
                put(out,p,7,"A",latePrice);
                try (var active = consumer(p)) { advance(active,p,serving,8); }
                return null;
            }).get(30,TimeUnit.SECONDS);
            expect(serving.get(),8,Map.of("A",latePrice,"D","8"));
            System.out.println("Race: candidate " + candidate + "; active " + serving.get());

            // Mutation option deliberately replaces the guard. The assertion must fail.
            boolean switched;
            if (unsafeSwitch) { serving.set(candidate); switched = true; }
            else switched = serving.compareAndSet(expected,candidate);
            require(!switched, "Stale cutover accepted: " + serving.get());
            System.out.println("Stale comparison rejected; serving " + serving.get());

            // Read only the interval not yet applied, then try against a fresh reference.
            expected = serving.get();
            candidate = read(rebuild,p,candidate,expected.next());
            expect(candidate,8,Map.of("A",latePrice,"D","8"));
            require(serving.compareAndSet(expected,candidate),"Unexpected concurrent change");
            require(serving.get() == candidate,"Candidate not installed");
            System.out.println("Safe cutover " + serving.get());

            // Continue serving later updates using the installed map and its next offset.
            worker.submit(() -> {
                put(out,p,8,"D",null);
                try (var active = consumer(p)) { advance(active,p,serving,9); }
                return null;
            }).get(30,TimeUnit.SECONDS);
            expect(serving.get(),9,Map.of("A",latePrice));
            expect(candidate,8,Map.of("A",latePrice,"D","8"));
            System.out.println("After cutover " + serving.get());

            // Reverse the race: an active writer prepares offset 9 against the
            // old reference, then waits while a replacement reaches offset 11.
            put(out,p,9,"B","4");
            View prior = serving.get();
            var prepared = new CountDownLatch(1);
            var publish = new CountDownLatch(1);
            var lateWriter = worker.submit(() -> {
                try (var active = consumer(p)) {
                    View update = read(active,p,prior,10);
                    expect(update,10,Map.of("A",latePrice,"B","4"));
                    prepared.countDown();
                    require(publish.await(20,TimeUnit.SECONDS),"Writer did not get release");
                    boolean accepted;
                    if (unsafeWriter) { serving.set(update); accepted = true; }
                    else accepted = serving.compareAndSet(prior,update);
                    require(!accepted,"Stale active writer accepted: " + serving.get());
                    // The new view already includes offset 9. Do not rewind it.
                    advance(active,p,serving,10);
                    return null;
                }
            });
            try {
                require(prepared.await(20,TimeUnit.SECONDS),"Writer did not prepare offset 9");
                put(out,p,10,"A","23");
                View newer = read(rebuild,p,prior,11);
                expect(newer,11,Map.of("A","23","B","4"));
                require(serving.compareAndSet(prior,newer),"Newer replacement not installed");
                System.out.println("Reverse race: active writer prepared next 10; replacement installed " + serving.get());
            } finally { publish.countDown(); }
            lateWriter.get(30,TimeUnit.SECONDS);
            expect(serving.get(),11,Map.of("A","23","B","4"));
            System.out.println("Stale active publication rejected; current view " + serving.get());
            System.out.println("PASS: snapshot and next offset moved together");
        } finally {
            worker.shutdownNow();
            require(worker.awaitTermination(15,TimeUnit.SECONDS),"Worker did not stop");
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 3 || (args.length >= 1 && !args[0].matches("[0-9]+"))
            || (args.length == 3 && !Set.of("--unsafe-switch","--unsafe-writer").contains(args[2])))
            throw new IllegalArgumentException("Usage: LiveRebuild [late-price] [local-port] [--unsafe-switch|--unsafe-writer]");
        String price = args.length == 0 ? "19" : args[0];
        if (args.length >= 2) CONFIG.put("bootstrap.servers","127.0.0.1:"+Integer.parseInt(args[1]));
        String topic = "course-live-rebuild-" + UUID.randomUUID();
        try (var admin = Admin.create(CONFIG)) {
            // Retain every record for the duration of this experiment.
            var spec = new NewTopic(topic,1,(short)1).configs(Map.of(
                "cleanup.policy","compact","min.compaction.lag.ms","600000","delete.retention.ms","600000"));
            admin.createTopics(List.of(spec)).all().get(30,TimeUnit.SECONDS);
            try { run(new TopicPartition(topic,0),price,args.length == 3 && args[2].equals("--unsafe-switch"),args.length == 3 && args[2].equals("--unsafe-writer")); }
            finally { admin.deleteTopics(List.of(topic)).all().get(30,TimeUnit.SECONDS); }
        }
    }
}
