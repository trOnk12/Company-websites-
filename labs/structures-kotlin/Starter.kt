import java.util.PriorityQueue

// 1. Two passes may land in one bucket. Keep the full ID beside its zone.
class PassIndex(size: Int = 4) {
    private val buckets = Array(size) { mutableListOf<Pair<Int, String>>() }
    private fun bucket(id: Int) = buckets[Math.floorMod(id, buckets.size)]
    fun put(id: Int, zone: String) {
        TODO("Replace a matching entry in place or append a new pair.")
    }

    operator fun get(id: Int): String? {
        TODO("Look in one bucket and return null on a miss.")
    }
}

// 2. A pass can change its deadline while its old alarm is still waiting.
class Expiry {
    private data class Alarm(val pass: Int, val at: Int, val version: Long)
    private val pending = PriorityQueue(compareBy<Alarm> { it.at }.thenBy { it.pass })
    private val latest = mutableMapOf<Int, Long>()
    private var version = 0L

    fun renew(pass: Int, at: Int) {
        TODO("Assign a fresh version, save it and enqueue a versioned alarm.")
    }

    fun due(now: Int): List<Int> {
        TODO("Drain all deadlines through now. Emit each current pass once.")
    }
}

// 3. Each directed edge has a nonnegative walking time.
data class Edge(val to: String, val minutes: Int) {
    init { require(minutes >= 0) }
}
typealias Garage = Map<String, List<Edge>>

fun Garage.fewestHops(start: String, goal: String): Int? {
    TODO("Use a queue. Mark a location seen when you enqueue it.")
}

fun Garage.fastest(start: String, goal: String): Long? {
    TODO("Order by total minutes. Only finish when the cheapest current goal comes out.")
}

// 4. A tiny B+ tree. Leaves hold sorted unique receipt IDs.
// Each separator is the first key in the leaf to its right.
class Leaf(val keys: List<Int>, val next: Leaf? = null)
class ReceiptIndex(val separators: List<Int>, val children: List<Leaf>) {
    fun range(lo: Int, hi: Int): List<Int> {
        TODO("Route lo once, follow sibling pointers and stop at the first key >= hi.")
    }
}

// 5. Each run has one row per ID in ascending order. Null records a deletion.
data class Row(val id: Int, val zone: String?)
fun compact(newer: List<Row>, older: List<Row>): List<Row> {
    TODO("Merge in one forward pass. Keep the newer row on a tie, including deletions.")
}

// 6. Four row bits and four column bits. IDs 0..15 occupy a 4 by 4 grid.
class PassFilter {
    private val bits = BooleanArray(8)
    private fun positions(id: Int): Pair<Int, Int> {
        require(id in 0..15)
        return (id / 4) to (4 + id % 4)
    }

    fun add(id: Int) {
        TODO("Set both flags without disturbing other passes.")
    }

    fun mightContain(id: Int): Boolean {
        TODO("A missing flag rules the ID out. A positive still needs an exact lookup.")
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
        TODO("Remember exactly which saves of this garage you have observed.")
    }

    fun merge(other: Favourites): Favourites {
        TODO("Combine evidence from both devices, including removals.")
    }

    fun contains(garage: String): Boolean {
        TODO("A single surviving tag keeps this garage visible.")
    }
}
