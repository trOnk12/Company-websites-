import kotlin.test.*
class C1Test {
    @Test fun valid() {
        assertEquals(5400L, parseDuration("1h30m"))
        assertEquals(90L, parseDuration("90s"))
        assertEquals(7205L, parseDuration("2h5s"))
        assertEquals(5415L, parseDuration("1h30m15s"))
        assertEquals(0L, parseDuration("0s"))
        assertEquals(180000L, parseDuration("50h"))
        assertEquals(60L, parseDuration("1m"))
    }
    @Test fun invalid() {
        for (s in listOf("", " ", "1h 30m", "30m1h", "1h1h", "10", "h", "1x", "-1h", "1.5h", "1H"))
            assertFailsWith<IllegalArgumentException>("input '$s'") { parseDuration(s) }
    }
}
