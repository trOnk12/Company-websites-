import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SemVerTest {
    private fun lt(a: String, b: String) {
        assertTrue(compareVersions(a, b) < 0, "$a < $b")
        assertTrue(compareVersions(b, a) > 0, "$b > $a")
    }

    @Test fun coreOrdering() {
        lt("1.0.0", "2.0.0"); lt("2.0.0", "2.1.0"); lt("2.1.0", "2.1.1")
        lt("1.9.0", "1.10.0"); lt("1.2.9", "1.2.10")
    }

    @Test fun equal() {
        assertEquals(0, compareVersions("1.2.3", "1.2.3"))
        assertEquals(0, compareVersions("1.0.0-alpha.1", "1.0.0-alpha.1"))
    }

    @Test fun specPrereleaseChain() {
        val chain = listOf("1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0")
        for (i in 0 until chain.size - 1) for (j in i + 1 until chain.size) lt(chain[i], chain[j])
    }

    @Test fun numericVsAlphanumeric() {
        lt("1.0.0-1", "1.0.0-a"); lt("1.0.0-9", "1.0.0-10"); lt("1.0.0-Z", "1.0.0-a")
        lt("1.0.0-alpha", "1.0.0-alpha0"); lt("1.0.0-1a", "1.0.0-1b")
        lt("1.0.0-99999999999999999999", "1.0.0-100000000000000000000")
    }

    @Test fun buildMetadataIgnored() {
        assertEquals(0, compareVersions("1.0.0+build1", "1.0.0+build2"))
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0"))
        assertEquals(0, compareVersions("1.0.0-rc.1+x", "1.0.0-rc.1+y"))
        lt("1.0.0-rc.1+zzz", "1.0.0+aaa")
    }

    @Test fun hugeNumbers() {
        lt("1.0.0", "99999999999999999999.0.0")
        assertEquals(0, compareVersions("99999999999999999999.0.0", "99999999999999999999.0.0"))
    }

    @Test fun invalid() {
        listOf("", "1", "1.2", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "v1.2.3", "1.2.3-", "1.2.3+",
            "1.2.3-01", "1.2.3-a..b", "1.2.3-a.", "1.2.3+a..b", "1.2.3-a_b", "1.2.3+a+b", "1.2.-3",
            "-1.2.3", " 1.2.3", "1.2.3 ", "1.2.3\n", "1.2.3-é", "1.2.3+", "1.2.3-+a", "a.b.c", "1.2.3-a b")
            .forEach { bad ->
                assertFailsWith<IllegalArgumentException>("a=$bad") { compareVersions(bad, "1.0.0") }
                assertFailsWith<IllegalArgumentException>("b=$bad") { compareVersions("1.0.0", bad) }
            }
    }

    @Test fun validEdgeCases() {
        assertEquals(0, compareVersions("0.0.0", "0.0.0"))
        assertEquals(0, compareVersions("1.0.0-0", "1.0.0-0"))
        lt("1.0.0-0", "1.0.0-0A")
        assertEquals(0, compareVersions("1.0.0+001", "1.0.0+1"))
        assertEquals(0, compareVersions("1.0.0-x-y.z-", "1.0.0-x-y.z-"))
        lt("1.0.0-0.3.7", "1.0.0-x.7.z.92")
    }
}
