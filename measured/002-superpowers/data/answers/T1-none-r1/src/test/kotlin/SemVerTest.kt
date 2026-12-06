import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SemVerTest {
    private fun lt(a: String, b: String) {
        assertEquals(-1, Integer.signum(compareVersions(a, b)), "$a < $b")
        assertEquals(1, Integer.signum(compareVersions(b, a)), "$b > $a")
    }

    @Test fun specChain() {
        val chain = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0", "2.0.0", "2.1.0", "2.1.1"
        )
        for (i in chain.indices) for (j in chain.indices)
            assertEquals(i.compareTo(j), Integer.signum(compareVersions(chain[i], chain[j])), "${chain[i]} vs ${chain[j]}")
    }

    @Test fun numericNotLexical() { lt("1.2.9", "1.10.0"); lt("1.0.0-2", "1.0.0-10") }
    @Test fun numericBelowAlpha() { lt("1.0.0-1", "1.0.0-a"); lt("1.0.0-99", "1.0.0-1a") }
    @Test fun asciiOrder() { lt("1.0.0-Z", "1.0.0-a"); lt("1.0.0-a-", "1.0.0-a0") }
    @Test fun hugeNumbers() {
        lt("1.0.0", "99999999999999999999999.0.0")
        lt("1.0.0-99999999999999999999", "1.0.0-100000000000000000000")
    }
    @Test fun buildIgnored() {
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0+b"))
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0"))
        assertEquals(0, compareVersions("1.0.0-rc.1+x", "1.0.0-rc.1+y"))
        lt("1.0.0-rc.1+z", "1.0.0+a")
    }
    @Test fun valid() {
        for (v in listOf("0.0.0", "1.0.0-0", "1.0.0-0A.is.legal", "1.0.0+001", "1.0.0-a+01.b-c", "1.0.0--", "1.0.0-x.7.z.92", "1.0.0+-"))
            assertEquals(0, compareVersions(v, v))
    }
    @Test fun invalid() {
        val bad = listOf("", "1", "1.0", "1.0.0.0", "01.0.0", "1.01.0", "1.0.01", "v1.0.0", "1.0.0-", "1.0.0+",
            "1.0.0-01", "1.0.0-a..b", "1.0.0-a.", "1.0.0+a..b", "1.0.0-a_b", "-1.0.0", "1.0.-1", " 1.0.0", "1.0.0 ",
            "1.0.0\n", "1.0.0-é", "١.0.0", "1.0.0+a+b", "1.0.0-a+")
        for (v in bad) {
            assertFailsWith<IllegalArgumentException>(v) { compareVersions(v, "1.0.0") }
            assertFailsWith<IllegalArgumentException>(v) { compareVersions("1.0.0", v) }
        }
    }
}
