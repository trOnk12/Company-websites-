import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SemVerTest {
    private fun assertLess(a: String, b: String) {
        assertTrue(compareVersions(a, b) < 0, "$a should be < $b")
        assertTrue(compareVersions(b, a) > 0, "$b should be > $a")
    }

    @Test
    fun orderingFromSpecSection11() {
        val ordered = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            "2.0.0", "2.1.0", "2.1.1",
        )
        for (i in ordered.indices) for (j in ordered.indices) {
            assertEquals(i.compareTo(j).coerceIn(-1, 1), compareVersions(ordered[i], ordered[j]).coerceIn(-1, 1), "${ordered[i]} vs ${ordered[j]}")
        }
    }

    @Test
    fun numericComparisonNotLexical() {
        assertLess("1.2.3", "1.10.0")
        assertLess("1.9.0", "1.10.0")
        assertLess("2.0.0", "10.0.0")
        assertLess("1.0.9", "1.0.10")
    }

    @Test
    fun hugeNumbersDoNotOverflow() {
        assertLess("1.0.99999999999999999999", "1.0.100000000000000000000")
        assertLess("1.0.0-99999999999999999999", "1.0.0-100000000000000000000")
        assertEquals(0, compareVersions("99999999999999999999.0.0", "99999999999999999999.0.0"))
    }

    @Test
    fun buildMetadataIsIgnored() {
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0+b"))
        assertEquals(0, compareVersions("1.0.0+build", "1.0.0"))
        assertEquals(0, compareVersions("1.0.0-rc.1+x", "1.0.0-rc.1+y"))
        assertLess("1.0.0-alpha+zzz", "1.0.0+aaa")
    }

    @Test
    fun numericPreReleaseIdentifiersAreLowerThanAlphanumeric() {
        assertLess("1.0.0-1", "1.0.0-a")
        assertLess("1.0.0-999", "1.0.0-a")
        assertLess("1.0.0-2", "1.0.0-10")
    }

    @Test
    fun alphanumericIdentifiersCompareInAsciiOrder() {
        assertLess("1.0.0-Z", "1.0.0-a")
        assertLess("1.0.0-a-", "1.0.0-a0")
        assertLess("1.0.0-1a", "1.0.0-1b")
        assertLess("1.0.0-0a", "1.0.0-a")
    }

    @Test
    fun largerSetOfPreReleaseFieldsWinsWhenPrefixEqual() {
        assertLess("1.0.0-alpha", "1.0.0-alpha.0")
        assertLess("1.0.0-alpha.1", "1.0.0-alpha.1.0")
    }

    @Test
    fun identicalVersionsAreEqual() {
        assertEquals(0, compareVersions("1.2.3", "1.2.3"))
        assertEquals(0, compareVersions("0.0.0", "0.0.0"))
        assertEquals(0, compareVersions("1.0.0-alpha.1", "1.0.0-alpha.1"))
    }

    @Test
    fun validVersionsAreAccepted() {
        for (v in listOf("0.0.4", "1.2.3", "10.20.30", "1.1.2-prerelease+meta", "1.1.2+meta", "1.1.2+meta-valid",
            "1.0.0-alpha", "1.0.0-alpha.beta", "1.0.0-alpha.1", "1.0.0-alpha0.valid", "1.0.0-alpha.0valid",
            "1.0.0-rc.1+build.1", "1.0.0-0A.is.legal", "1.0.0-x.7.z.92", "1.0.0-x-y-z.--", "1.0.0+0.build.1-rc.10000aaa-kk-0.1",
            "1.0.0+001", "1.0.0-alpha+001", "1.0.0+---", "1.0.0-0", "1.0.0--")) {
            assertEquals(0, compareVersions(v, v), v)
        }
    }

    @Test
    fun invalidVersionsThrow() {
        val invalid = listOf(
            "", " ", "1", "1.2", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.-2.3",
            "v1.2.3", "V1.2.3", "=1.2.3", " 1.2.3", "1.2.3 ", "1.2.3\n", "\n1.2.3", "1.2.3\t",
            "1.2.3-", "1.2.3+", "1.2.3-+", "1.2.3-+build", "1.2.3-.", "1.2.3-a.", "1.2.3-.a", "1.2.3-a..b",
            "1.2.3-01", "1.2.3-a.01", "1.2.3-a.00", "1.2.3+.", "1.2.3+a.", "1.2.3+.a", "1.2.3+a..b",
            "1.2.3-a_b", "1.2.3+a_b", "1.2.3-é", "1.2.3+é", "1.2.3-a b", "1.2.3+a b",
            "1.2.3+a+b", "1.2.3-a+b+c", "1.2.a", "a.b.c", "1.2.3.", ".1.2.3", "1..3", "1.2.",
            "١.٢.٣", "1.2.3-٣", "+1.2.3", "1.+2.3", "1.2.3-alpha_beta", "1,2,3", "1.2.3/",
        )
        for (v in invalid) {
            assertFailsWith<IllegalArgumentException>("first arg: '$v'") { compareVersions(v, "1.0.0") }
            assertFailsWith<IllegalArgumentException>("second arg: '$v'") { compareVersions("1.0.0", v) }
        }
    }

    @Test
    fun invalidInputThrowsEvenWhenOtherIsInvalidToo() {
        assertFailsWith<IllegalArgumentException> { compareVersions("x", "y") }
    }
}
