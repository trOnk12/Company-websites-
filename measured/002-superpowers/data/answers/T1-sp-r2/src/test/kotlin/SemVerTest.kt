import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SemVerTest {
    private fun sign(n: Int) = if (n < 0) -1 else if (n > 0) 1 else 0

    private fun assertOrder(lower: String, higher: String) {
        assertEquals(-1, sign(compareVersions(lower, higher)), "$lower < $higher")
        assertEquals(1, sign(compareVersions(higher, lower)), "$higher > $lower")
    }

    @Test
    fun spec_example_ordering() {
        val ordered = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            "2.0.0", "2.1.0", "2.1.1",
        )
        for (i in ordered.indices) for (j in ordered.indices) {
            assertEquals(sign(i.compareTo(j)), sign(compareVersions(ordered[i], ordered[j])), "${ordered[i]} vs ${ordered[j]}")
        }
    }

    @Test
    fun numeric_not_lexicographic() {
        assertOrder("1.2.3", "1.10.0")
        assertOrder("1.9.9", "10.0.0")
        assertOrder("1.0.0-2", "1.0.0-10")
    }

    @Test
    fun huge_numbers_do_not_overflow() {
        assertOrder("1.0.0", "99999999999999999999999.0.0")
        assertOrder("1.0.0-99999999999999999999998", "1.0.0-99999999999999999999999")
        assertEquals(0, compareVersions("99999999999999999999999.0.0", "99999999999999999999999.0.0"))
    }

    @Test
    fun numeric_identifiers_lower_than_alphanumeric() {
        assertOrder("1.0.0-1", "1.0.0-a")
        assertOrder("1.0.0-999", "1.0.0-a")
        assertOrder("1.0.0-alpha.1", "1.0.0-alpha.a")
    }

    @Test
    fun alphanumeric_compared_in_ascii_order() {
        assertOrder("1.0.0-Z", "1.0.0-a")
        assertOrder("1.0.0-a-b", "1.0.0-a-c")
        assertOrder("1.0.0-0a", "1.0.0-1a")
        assertOrder("1.0.0-a", "1.0.0-a-")
    }

    @Test
    fun larger_set_of_prerelease_fields_wins() {
        assertOrder("1.0.0-alpha", "1.0.0-alpha.0")
        assertOrder("1.0.0-alpha.1", "1.0.0-alpha.1.0")
    }

    @Test
    fun prerelease_lower_than_release() {
        assertOrder("1.0.0-rc.1", "1.0.0")
        assertOrder("2.0.0", "2.0.1-0")
    }

    @Test
    fun build_metadata_ignored() {
        assertEquals(0, compareVersions("1.0.0+a", "1.0.0+b"))
        assertEquals(0, compareVersions("1.0.0", "1.0.0+build.5"))
        assertEquals(0, compareVersions("1.0.0-alpha+001", "1.0.0-alpha+002"))
        assertOrder("1.0.0-alpha+zzz", "1.0.0-beta+aaa")
        assertOrder("1.0.0+zzz", "1.0.1+aaa")
    }

    @Test
    fun equal_versions() {
        assertEquals(0, compareVersions("1.2.3", "1.2.3"))
        assertEquals(0, compareVersions("0.0.0", "0.0.0"))
        assertEquals(0, compareVersions("1.2.3-alpha.1", "1.2.3-alpha.1"))
    }

    @Test
    fun valid_edge_cases_accepted() {
        listOf(
            "0.0.0", "1.0.0-0", "1.0.0-0.0", "1.0.0-0A", "1.0.0-a.0b", "1.0.0-00a", "1.0.0-x-y-z.-",
            "1.0.0+001", "1.0.0+0.0", "1.0.0+-", "1.0.0-alpha+-.-", "1.0.0-a+b+".dropLast(1),
            "1.0.0--", "1.0.0---rc", "1.0.0+20130313144700", "1.0.0-beta+exp.sha.5114f85",
        ).forEach { assertTrue(compareVersions(it, it) == 0, it) }
    }

    @Test
    fun invalid_versions_throw() {
        listOf(
            "", " ", "1", "1.0", "1.0.0.0", "v1.0.0", "01.0.0", "1.01.0", "1.0.01", "-1.0.0", "1.-1.0",
            "1.0.0-", "1.0.0+", "1.0.0-+", "1.0.0-alpha.", "1.0.0-.alpha", "1.0.0-alpha..1",
            "1.0.0-01", "1.0.0-alpha.01", "1.0.0-al_pha", "1.0.0-alpha!", "1.0.0+build.", "1.0.0+.build",
            "1.0.0+a..b", "1.0.0+a_b", "1.0.0 ", " 1.0.0", "1.0.0\n", "1.0.0\n1.0.0", "1.0.0+a+b", "1.a.0",
            "1.0.0-é", "١.٠.٠", "1.0.0-alpha beta", "1..0", ".1.0", "1.0.", "1.0.0-0.01", "1.0.0+é",
            "99999999999999999999.0.", "1.0.0-a\u0000",
        ).forEach { bad ->
            assertFailsWith<IllegalArgumentException>("a=$bad") { compareVersions(bad, "1.0.0") }
            assertFailsWith<IllegalArgumentException>("b=$bad") { compareVersions("1.0.0", bad) }
        }
    }
}
