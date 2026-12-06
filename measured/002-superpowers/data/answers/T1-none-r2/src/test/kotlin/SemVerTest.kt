import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SemVerTest {
    private fun lt(a: String, b: String) {
        assertEquals(-1, compareVersions(a, b), "$a < $b")
        assertEquals(1, compareVersions(b, a), "$b > $a")
    }

    @Test fun spec_chain() {
        val chain = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
        )
        for (i in 0 until chain.size - 1) lt(chain[i], chain[i + 1])
    }

    @Test fun core_numeric() {
        lt("1.9.0", "1.10.0"); lt("1.10.0", "1.11.0"); lt("1.0.0", "2.0.0"); lt("2.1.0", "2.1.1")
        lt("99999999999999999999.0.0", "100000000000000000000.0.0")
    }

    @Test fun build_ignored() {
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0+b"))
        assertEquals(0, compareVersions("1.0.0", "1.0.0+build.5"))
        assertEquals(0, compareVersions("1.0.0-rc.1+x", "1.0.0-rc.1+y"))
        lt("1.0.0-rc.1+z", "1.0.0+a")
    }

    @Test fun prerelease_rules() {
        lt("1.0.0-1", "1.0.0-a"); lt("1.0.0-2", "1.0.0-10"); lt("1.0.0-Z", "1.0.0-a")
        lt("1.0.0-a", "1.0.0-a.0"); lt("1.0.0-0a", "1.0.0-0b"); lt("1.0.0-a-b", "1.0.0-a-c")
        lt("1.0.0-99999999999999999999", "1.0.0-100000000000000000000")
    }

    @Test fun valid_edge() {
        assertEquals(0, compareVersions("0.0.0", "0.0.0"))
        assertEquals(0, compareVersions("1.0.0-0.0", "1.0.0-0.0"))
        assertEquals(0, compareVersions("1.0.0+001", "1.0.0+1"))
        assertEquals(0, compareVersions("1.0.0-x-.-y", "1.0.0-x-.-y".replace("x-.-y", "x-.-y")))
    }

    @Test fun invalid() {
        listOf(
            "", "1", "1.0", "1.0.0.0", "01.0.0", "1.01.0", "1.0.01", "-1.0.0", "1.0.-1", "v1.0.0", " 1.0.0", "1.0.0 ",
            "1.0.0\n", "1.0.0-", "1.0.0+", "1.0.0-01", "1.0.0-a..b", "1.0.0-a.", "1.0.0+a..b", "1.0.0-a_b",
            "1.0.0-é", "1.0.0+é", "١.٠.٠", "1.0.0-+", "1.0.0+a+b", "1.a.0", "1.0.0-rc.01",
        ).forEach { bad ->
            assertFailsWith<IllegalArgumentException>(bad) { compareVersions(bad, "1.0.0") }
            assertFailsWith<IllegalArgumentException>(bad) { compareVersions("1.0.0", bad) }
        }
    }
}
