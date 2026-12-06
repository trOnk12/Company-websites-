import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SemVerTest {
    private fun lt(a: String, b: String) {
        assertTrue(compareVersions(a, b) < 0, "$a should be < $b")
        assertTrue(compareVersions(b, a) > 0, "$b should be > $a")
    }

    private fun eq(a: String, b: String) {
        assertEquals(0, compareVersions(a, b), "$a should == $b")
        assertEquals(0, compareVersions(b, a), "$b should == $a")
    }

    @Test fun numericCoreOrdering() {
        lt("1.0.0", "2.0.0"); lt("2.0.0", "2.1.0"); lt("2.1.0", "2.1.1")
        lt("1.9.0", "1.10.0"); lt("1.2.9", "1.2.10")
    }

    @Test fun largeNumbersDoNotOverflow() {
        lt("1.0.99999999999999999999", "1.0.100000000000000000000")
        eq("1.0.99999999999999999999", "1.0.99999999999999999999")
    }

    @Test fun preReleaseLowerThanRelease() {
        lt("1.0.0-alpha", "1.0.0")
    }

    @Test fun specExamplePrecedenceChain() {
        val chain = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
        )
        for (i in chain.indices) for (j in chain.indices) {
            assertEquals(i.compareTo(j).coerceIn(-1, 1), compareVersions(chain[i], chain[j]).coerceIn(-1, 1), "${chain[i]} vs ${chain[j]}")
        }
    }

    @Test fun numericIdentifierLowerThanAlphanumeric() {
        lt("1.0.0-1", "1.0.0-a"); lt("1.0.0-99", "1.0.0-a"); lt("1.0.0-alpha.1", "1.0.0-alpha.a")
    }

    @Test fun numericIdentifiersCompareNumerically() {
        lt("1.0.0-2", "1.0.0-10")
        lt("1.0.0-99999999999999999999", "1.0.0-100000000000000000000")
    }

    @Test fun alphanumericComparedLexicallyInAscii() {
        lt("1.0.0-a", "1.0.0-b"); lt("1.0.0-Z", "1.0.0-a"); lt("1.0.0-a-b", "1.0.0-a-c")
        lt("1.0.0-9a", "1.0.0-a"); lt("1.0.0-alpha", "1.0.0-alpha-")
    }

    @Test fun largerSetOfFieldsHasHigherPrecedence() {
        lt("1.0.0-alpha", "1.0.0-alpha.0"); lt("1.0.0-a.b", "1.0.0-a.b.c")
    }

    @Test fun buildMetadataIgnored() {
        eq("1.0.0+build1", "1.0.0+build2"); eq("1.0.0+abc", "1.0.0")
        eq("1.0.0-rc.1+x", "1.0.0-rc.1+y"); lt("1.0.0-rc.1+zzz", "1.0.0+aaa")
        eq("1.0.0+001", "1.0.0+1"); eq("1.0.0+-", "1.0.0")
    }

    @Test fun validVersionsAccepted() {
        for (v in listOf("0.0.0", "1.0.0-0", "1.0.0-0.0", "1.0.0-x.7.z.92", "1.0.0-x-y-z.--", "1.0.0-0A", "1.0.0-alpha+001",
            "1.0.0+20130313144700", "1.0.0-beta+exp.sha.5114f85", "1.0.0+21AF26D3----117B344092BD", "1.0.0-a.0b", "1.0.0-01a")) {
            compareVersions(v, v)
        }
    }

    @Test fun invalidVersionsRejectedOnEitherSide() {
        val bad = listOf(
            "", " ", "1", "1.0", "1.0.0.0", "1.0.", ".1.0", "1..0", "v1.0.0", "=1.0.0", "01.0.0", "1.01.0", "1.0.01",
            "-1.0.0", "1.-1.0", "1.0.0-", "1.0.0+", "1.0.0-+", "1.0.0-alpha..1", "1.0.0-alpha.", "1.0.0-.alpha",
            "1.0.0-01", "1.0.0-alpha.01", "1.0.0+a..b", "1.0.0+a.", "1.0.0+.a", "1.0.0-a_b", "1.0.0+a_b", "1.0.0-é",
            "1.0.0 ", " 1.0.0", "1.0.0\n", "1.0.0-a b", "a.b.c", "1.0.x", "1.0.0-alpha+", "1.0.0+a+b", "1.0.0-a+b+c",
            "1.0.0-٣", "١.0.0", "1.0.0\u0000",
        )
        for (b in bad) {
            assertFailsWith<IllegalArgumentException>("a=[$b]") { compareVersions(b, "1.0.0") }
            assertFailsWith<IllegalArgumentException>("b=[$b]") { compareVersions("1.0.0", b) }
        }
    }
}
