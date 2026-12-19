import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class RetryQueue {
    record Job(String name, int due, int arrival) {}

    static List<String> ready(PriorityQueue<Job> queue, int now) {
        var result = new java.util.ArrayList<String>();
        while (!queue.isEmpty() && queue.peek().due() <= now) {
            result.add(queue.poll().name());
        }
        return result;
    }

    static void expect(Object actual, Object expected) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    public static void main(String[] args) {
        var a = new Job("A", 30, 0);
        var b = new Job("B", 10, 1);
        var c = new Job("C", 10, 2);
        var fifo = new ArrayDeque<>(List.of(a, b, c));
        System.out.println("Arrival-order head at 10: " + fifo.peek().name() + ", due at " + fifo.peek().due());
        expect(fifo.peek(), a);

        var byDue = Comparator.comparingInt(Job::due);
        var order = byDue.thenComparingInt(Job::arrival);
        var heap = new PriorityQueue<>(order);
        heap.addAll(List.of(a, b, c));
        var first = ready(heap, 10);
        expect(first, List.of("B", "C"));
        expect(heap.peek(), a);
        System.out.println("Heap at 10: " + first + "; waiting: " + heap.peek().name());
        expect(ready(heap, 29), List.of());
        expect(ready(heap, 30), List.of("A"));

        // A tie on the first field alone gives the queue no rule to put B before C.
        expect(byDue.compare(b, c), 0);
        expect(Integer.signum(order.compare(b, c)), -1);

        var d = new Job("D", 8, 3);
        heap.addAll(List.of(a, b, c, d));
        var changed = ready(heap, 10);
        expect(changed, List.of("D", "B", "C"));
        System.out.println("With a later arrival due at 8: " + changed);
    }
}
