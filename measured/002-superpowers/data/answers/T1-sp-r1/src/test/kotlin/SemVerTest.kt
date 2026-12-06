import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SemVerTest {
    private fun assertOrder(lower: String, higher: String) {
        assertTrue(compareVersions(lower, higher) < 0, "$lower < $higher")
        assertTrue(compareVersions(higher, lower) > 0, "$higher > $lower")
        assertEquals(0, compareVersions(lower, lower))
    }

    @Test fun specChain() {
        val chain = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            "2.0.0", "2.1.0", "2.1.1",
        )
        for (i in chain.indices) for (j in chain.indices)
            assertEquals(i.compareTo(j).coerceIn(-1, 1), compareVersions(chain[i], chain[j]).coerceIn(-1, 1), "${chain[i]} vs ${chain[j]}")
    }

    @Test fun numericNotLexical() {
        assertOrder("1.9.0", "1.10.0")
        assertOrder("1.0.9", "1.0.10")
        assertOrder("9.0.0", "10.0.0")
    }

    @Test fun hugeNumbersDoNotOverflow() {
        assertOrder("1.0.99999999999999999999", "1.0.100000000000000000000")
        assertOrder("1.0.0-99999999999999999999", "1.0.0-100000000000000000000")
    }

    @Test fun buildMetadataIgnored() {
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0+b"))
        assertEquals(0, compareVersions("1.0.0", "1.0.0+build.5"))
        assertEquals(0, compareVersions("1.0.0-rc.1+x", "1.0.0-rc.1+y"))
        assertOrder("1.0.0-rc.1+zzz", "1.0.0+aaa")
    }

    @Test fun preReleaseRules() {
        assertOrder("1.0.0-1", "1.0.0-a")           // numeric < alphanumeric
        assertOrder("1.0.0-2", "1.0.0-10")          // numeric compare
        assertOrder("1.0.0-a", "1.0.0-b")
        assertOrder("1.0.0-A", "1.0.0-a")           // ASCII order, uppercase first
        assertOrder("1.0.0-a", "1.0.0-a.0")         // fewer fields lower
        assertOrder("1.0.0-alpha", "1.0.0-alpha1")  // prefix lower
        assertOrder("1.0.0-1a", "1.0.0-1b")
        assertOrder("1.0.0-1", "1.0.0-0A")  // numeric < alphanumeric, even "0A"
        assertOrder("1.0.0-a-b", "1.0.0-a-c")
        assertOrder("1.0.0-x.7.z.92", "1.0.0-x.7.z.100")
    }

    @Test fun validVersions() {
        for (v in listOf("0.0.0", "1.2.3", "1.0.0-0", "1.0.0-0.0", "1.0.0-a-b.c", "1.0.0-0a", "1.0.0-alpha+001",
            "1.0.0+20130313144700", "1.0.0-beta+exp.sha.5114f85", "1.0.0+21AF26D3----117B344092BD", "1.0.0-x-y-z.--", "1.0.0+001", "1.0.0-1-1"))
            assertEquals(0, compareVersions(v, v), v)
    }

    @Test fun invalidVersions() {
        val bad = listOf(
            "", " ", "1", "1.0", "1.0.0.0", "01.0.0", "1.01.0", "1.0.01", "-1.0.0", "1.-1.0", "v1.0.0", "=1.0.0",
            "1.0.0-", "1.0.0+", "1.0.0-+a", "1.0.0-01", "1.0.0-a.01", "1.0.0-a..b", "1.0.0-.a", "1.0.0-a.",
            "1.0.0+a..b", "1.0.0+.a", "1.0.0+a.", "1.0.0-a_b", "1.0.0+a_b", "1.0.0-é", "1.0.0 ", " 1.0.0", "1.0.0\n",
            "1.0.0-a+b+c", "a.b.c", "1.a.0", "1.0.0-a b", "١.٠.٠", "1.0.0-٣", "+1.0.0", "1..0", ".1.0", "1.0.", "1.0.0-a.0b.01",
        )
        for (v in bad) {
            assertFailsWith<IllegalArgumentException>("a=$v") { compareVersions(v, "1.0.0") }
            assertFailsWith<IllegalArgumentException>("b=$v") { compareVersions("1.0.0", v) }
        }
    }
}
