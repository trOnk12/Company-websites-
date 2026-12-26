import java.util.PriorityQueue

// 1. Two passes may land in one bucket. Keep the full ID beside its zone.
class PassIndex(size: Int = 4) {
    private val buckets = Array(size) { mutableListOf<Pair<Int, String>>() }
    private fun bucket(id: Int) = buckets[Math.floorMod(id, buckets.size)]
    fun put(id: Int, zone: String) {
        val entries = bucket(id)
        val i = entries.indexOfFirst { it.first == id }
        if (i < 0) entries.add(id to zone) else entries[i] = id to zone
    }

    operator fun get(id: Int): String? {
        return bucket(id).firstOrNull { it.first == id }?.second
    }
}

// 2. A pass can change its deadline while its old alarm is still waiting.
class Expiry {
    private data class Alarm(val pass: Int, val at: Int, val version: Long)
    private val pending = PriorityQueue(compareBy<Alarm> { it.at }.thenBy { it.pass })
    private val latest = mutableMapOf<Int, Long>()
    private var version = 0L

    fun renew(pass: Int, at: Int) {
        latest[pass] = ++version
        pending.add(Alarm(pass, at, version))
    }

    fun due(now: Int): List<Int> {
        val expired = mutableListOf<Int>()
        while (pending.isNotEmpty() && pending.peek().at <= now) {
            val alarm = pending.remove()
            val pass = alarm.pass
            if (latest[pass] == alarm.version) {
                latest.remove(pass)
                expired.add(pass)
            }
        }
        return expired
    }
}

// 3. Each directed edge has a nonnegative walking time.
data class Edge(val to: String, val minutes: Int) {
    init { require(minutes >= 0) }
}
typealias Garage = Map<String, List<Edge>>

fun Garage.fewestHops(start: String, goal: String): Int? {
    val queue = ArrayDeque<Pair<String, Int>>()
    val seen = mutableSetOf(start)
    queue.addLast(start to 0)
    while (queue.isNotEmpty()) {
        val (here, hops) = queue.removeFirst()
        if (here == goal) return hops
        for (edge in this[here].orEmpty()) {
            if (seen.add(edge.to)) queue.addLast(edge.to to hops + 1)
        }
    }
    return null
}

fun Garage.fastest(start: String, goal: String): Long? {
    val queue = PriorityQueue(compareBy<Pair<String, Long>> { it.second })
    val best = mutableMapOf(start to 0L)
    queue.add(start to 0L)
    while (queue.isNotEmpty()) {
        val (here, minutes) = queue.remove()
        if (best[here] != minutes) continue
        if (here == goal) return minutes
        for (edge in this[here].orEmpty()) {
            val cost = minutes + edge.minutes
            if (cost < (best[edge.to] ?: Long.MAX_VALUE)) {
                best[edge.to] = cost
                queue.add(edge.to to cost)
            }
        }
    }
    return null
}

// 4. A tiny B+ tree. Leaves hold sorted unique receipt IDs.
// Each separator is the first key in the leaf to its right.
class Leaf(val keys: List<Int>, val next: Leaf? = null)
class ReceiptIndex(val separators: List<Int>, val children: List<Leaf>) {
    fun range(lo: Int, hi: Int): List<Int> {
        if (lo >= hi) return emptyList()
        val i = separators.binarySearch(lo)
        var page: Leaf? = children[if (i >= 0) i + 1 else -i - 1]
        val result = mutableListOf<Int>()
        while (page != null) {
            for (key in page.keys) {
                if (key >= hi) return result
                if (key >= lo) result.add(key)
            }
            page = page.next
        }
        return result
    }
}

// 5. Each run has one row per ID in ascending order. Null records a deletion.
data class Row(val id: Int, val zone: String?)
fun compact(newer: List<Row>, older: List<Row>): List<Row> {
    val out = mutableListOf<Row>()
    var a = 0
    var b = 0
    while (a < newer.size && b < older.size) {
        if (newer[a].id <= older[b].id) {
            if (newer[a].id == older[b].id) b++
            out.add(newer[a++])
        } else {
            out.add(older[b++])
        }
    }
    while (a < newer.size) out.add(newer[a++])
    while (b < older.size) out.add(older[b++])
    return out
}

// 6. Four row bits and four column bits. IDs 0..15 occupy a 4 by 4 grid.
class PassFilter {
    private val bits = BooleanArray(8)
    private fun positions(id: Int): Pair<Int, Int> {
        require(id in 0..15)
        return (id / 4) to (4 + id % 4)
    }

    fun add(id: Int) {
        val (row, column) = positions(id)
        bits[row] = true
        bits[column] = true
    }

    fun mightContain(id: Int): Boolean {
        val (row, column) = positions(id)
        return bits[row] && bits[column]
    }
}

// 7. A phone assigns a globally fresh tag to each new act of saving a garage.
// Replaying the same act uses its original tag.
data class Save(val garage: String, val device: String, val counter: Long)
data class Favourites(
    val adds: Set<Save> = emptySet(),
    val removed: Set<Save> = emptySet()
) {
    fun save(event: Save) = copy(adds = adds + event)

    fun forget(garage: String): Favourites {
        return copy(removed = removed + adds.filter { it.garage == garage })
    }

    fun merge(other: Favourites): Favourites {
        return Favourites(adds + other.adds, removed + other.removed)
    }

    fun contains(garage: String): Boolean {
        return adds.any { it.garage == garage && it !in removed }
    }
}
