import kotlinx.coroutines.*
import java.util.concurrent.Executors

// Each "request" blocks for 50 ms, like a JDBC query or a file read, then returns.
const val BLOCK_MS = 50L
// The heartbeat wants to run every 16 ms, like a UI frame or a health check.
const val FRAME_MS = 16L

data class Result(val name: String, val requests: Int, val totalMs: Long, val worstLateMs: Long, val p99LateMs: Long, val beats: Int)

suspend fun scenario(name: String, requests: Int, dispatcher: CoroutineDispatcher, blocking: Boolean): Result = coroutineScope {
    val lateness = mutableListOf<Long>()
    // The heartbeat always runs on Dispatchers.Default, like ordinary app work does.
    val heartbeat = launch(Dispatchers.Default) {
        while (isActive) {
            val planned = System.nanoTime() + FRAME_MS * 1_000_000
            delay(FRAME_MS)
            lateness += (System.nanoTime() - planned) / 1_000_000
        }
    }
    delay(100) // let the heartbeat settle
    val start = System.nanoTime()
    coroutineScope {
        repeat(requests) {
            launch(dispatcher) {
                if (blocking) Thread.sleep(BLOCK_MS) else delay(BLOCK_MS)
            }
        }
    }
    val totalMs = (System.nanoTime() - start) / 1_000_000
    delay(FRAME_MS * 2) // let a late heartbeat report in
    heartbeat.cancelAndJoin()
    val sorted = lateness.sorted()
    Result(name, requests, totalMs, sorted.lastOrNull() ?: 0, sorted.getOrElse((sorted.size * 0.99).toInt().coerceAtMost(sorted.size - 1)) { 0 }, sorted.size)
}

fun main(args: Array<String>) = runBlocking {
    val runs = args.firstOrNull()?.toInt() ?: 5
    val virtual = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()
    val cases = listOf<Triple<String, CoroutineDispatcher, Boolean>>(
        Triple("Default + Thread.sleep (the bug)", Dispatchers.Default, true),
        Triple("IO + Thread.sleep", Dispatchers.IO, true),
        Triple("IO.limitedParallelism(500) + Thread.sleep", Dispatchers.IO.limitedParallelism(500), true),
        Triple("Virtual threads + Thread.sleep", virtual, true),
        Triple("Default + delay (no blocking)", Dispatchers.Default, false),
    )
    println("cpus=${Runtime.getRuntime().availableProcessors()} java=${System.getProperty("java.version")} runs=$runs")
    // Warm-up so the JIT and thread pools are ready.
    for ((n, d, b) in cases) scenario(n, 200, d, b)
    for (requests in listOf(200, 2000)) for ((n, d, b) in cases) {
        val results = (1..runs).map { scenario(n, requests, d, b) }
        val med = { f: (Result) -> Long -> results.map(f).sorted()[results.size / 2] }
        println("RESULT|$n|$requests|${med { it.totalMs }}|${med { it.p99LateMs }}|${med { it.worstLateMs }}|${results.map { it.totalMs }}")
    }
    virtual.close()
}
