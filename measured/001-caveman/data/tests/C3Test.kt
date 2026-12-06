import kotlin.test.*
import kotlinx.coroutines.runBlocking
class C3Test {
    @Test fun exact() = runBlocking {
        repeat(20) { assertEquals(100_000, countTo(100_000)) }
    }
}
