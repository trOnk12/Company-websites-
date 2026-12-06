import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SemVerTest {
    private fun lt(a: String, b: String) {
        assertTrue(compareVersions(a, b) < 0, "$a < $b")
        assertTrue(compareVersions(b, a) > 0, "$b > $a")
    }

    @Test fun spec_ordering_chain() {
        val chain = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
        )
        for (i in 0 until chain.size - 1) for (j in i + 1 until chain.size) lt(chain[i], chain[j])
    }

    @Test fun core_numeric_not_lexical() {
        lt("1.2.3", "1.2.10")
        lt("1.9.0", "1.10.0")
        lt("2.0.0", "10.0.0")
        lt("1.0.0", "2.0.0")
        assertEquals(0, compareVersions("1.2.3", "1.2.3"))
    }

    @Test fun build_metadata_ignored() {
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0+b"))
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0"))
        assertEquals(0, compareVersions("1.0.0-rc.1+x", "1.0.0-rc.1+y"))
        lt("1.0.0-rc.1+zzz", "1.0.0+aaa")
    }

    @Test fun prerelease_rules() {
        lt("1.0.0-1", "1.0.0-a")          // numeric < alphanumeric
        lt("1.0.0-2", "1.0.0-10")         // numeric compare
        lt("1.0.0-a", "1.0.0-b")
        lt("1.0.0-Z", "1.0.0-a")          // ASCII order
        lt("1.0.0-a.1", "1.0.0-a.1.0")    // shorter set is lower
        lt("1.0.0-a-1", "1.0.0-a-2")
        lt("1.0.0-1a", "1.0.0-2a".replace("2a", "a")) // alnum "1a" < "a"
        assertEquals(0, compareVersions("1.0.0-0", "1.0.0-0"))
    }

    @Test fun huge_numbers() {
        lt("1.0.0", "99999999999999999999999.0.0")
        lt("99999999999999999999998.0.0", "99999999999999999999999.0.0")
        lt("1.0.0-99999999999999999999998", "1.0.0-99999999999999999999999")
    }

    @Test fun valid_edge_forms() {
        compareVersions("0.0.0", "0.0.0")
        compareVersions("1.0.0-0A.is.legal", "1.0.0-alpha-a.b-c-somethinglong+build.1-aef.1-its-okay")
        compareVersions("1.0.0+0.build.1-rc.10000aaa-kk-0.1", "1.0.0+001")
        compareVersions("1.0.0-0-0", "1.0.0-x-y-z.-")
    }

    @Test fun invalid_versions_throw() {
        val bad = listOf(
            "", "1", "1.2", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "v1.2.3", "1.2.3-", "1.2.3+",
            "1.2.3-01", "1.2.3-a..b", "1.2.3-.a", "1.2.3-a.", "1.2.3+a..b", "1.2.3+.a", "1.2.3+a.",
            "1.2.3-a_b", "1.2.3+a_b", "-1.2.3", "1.-2.3", "a.b.c", " 1.2.3", "1.2.3 ", "1.2.3\n",
            "1.2.3-é", "1.2.3-a.01", "1.2.3+é", "1.2.3-+a", "1.2.3++a", "١.٢.٣", "1.2.3-alpha beta",
        )
        for (v in bad) {
            assertFailsWith<IllegalArgumentException>("a=$v") { compareVersions(v, "1.0.0") }
            assertFailsWith<IllegalArgumentException>("b=$v") { compareVersions("1.0.0", v) }
        }
    }
}
