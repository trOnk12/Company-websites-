package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VersionCompareTest {
    private fun cmp(
        a: String,
        b: String,
    ): Int = a.toVersion().compareTo(b.toVersion())

    @Test
    fun `spec example ordering of core versions`() {
        val ordered = listOf("1.0.0", "2.0.0", "2.1.0", "2.1.1").map { it.toVersion() }
        assertEquals(ordered, ordered.shuffled().sorted())
        for (i in ordered.indices) for (j in ordered.indices) {
            assertEquals(i.compareTo(j), ordered[i].compareTo(ordered[j]).coerceIn(-1, 1))
        }
    }

    @Test
    fun `spec example ordering of pre-releases`() {
        val ordered =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
                "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        assertEquals(ordered, ordered.reversed().sorted())
        for (i in ordered.indices) for (j in ordered.indices) {
            assertEquals(i.compareTo(j), ordered[i].compareTo(ordered[j]).coerceIn(-1, 1), "${ordered[i]} vs ${ordered[j]}")
        }
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0, 2.0.0",
        "2.0.0, 10.0.0",
        "1.2.0, 1.10.0",
        "1.0.2, 1.0.10",
        "0.9.9, 1.0.0",
        "1.0.0-rc.1, 1.0.0",
        "1.0.0-1, 1.0.0-alpha",
        "1.0.0-2, 1.0.0-10",
        "1.0.0-alpha, 1.0.0-alpha.0",
        "1.0.0-alpha.1, 1.0.0-alpha.beta",
        "1.0.0-a, 1.0.0-b",
        "1.0.0-B, 1.0.0-a",
        "1.0.0-a1, 1.0.0-a2",
        "1.0.0-alpha.2, 1.0.0-alpha.10",
        "1.0.0-0, 1.0.0-0.0",
        "1.0.0-1.5, 1.0.0-2",
        "1.0.0-alpha-1, 1.0.0-alpha-2",
        "1.0.0-1, 1.0.0-0A",
        "1.0.0-9, 1.0.0-1a",
        "1.0.0-alpha.1.1, 1.0.0-alpha.2",
        "1.0.0-x.7.z.92, 1.0.0-x.7.z.100",
        "1.0.0-rc.1, 1.0.1-alpha",
    )
    fun `lower is lower`(
        lower: String,
        higher: String,
    ) {
        assertTrue(cmp(lower, higher) < 0, "$lower < $higher")
        assertTrue(cmp(higher, lower) > 0, "$higher > $lower")
        assertTrue(lower.toVersion() < higher.toVersion())
        assertTrue(higher.toVersion() > lower.toVersion())
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0, 1.0.0",
        "1.0.0+a, 1.0.0+b",
        "1.0.0+a, 1.0.0",
        "1.0.0-alpha+a, 1.0.0-alpha+b",
        "1.0.0-alpha.1, 1.0.0-alpha.1",
        "1.0.0-0, 1.0.0-0",
    )
    fun `equal precedence`(
        a: String,
        b: String,
    ) {
        assertEquals(0, cmp(a, b))
        assertEquals(0, cmp(b, a))
    }

    @Test
    fun `build metadata is ignored when comparing`() {
        assertEquals(0, cmp("1.0.0+999", "1.0.0+1"))
        assertEquals(0, cmp("1.0.0-rc.1+zzz", "1.0.0-rc.1+aaa"))
    }

    @Test
    fun `numeric identifiers are compared as numbers not text`() {
        assertTrue(cmp("1.0.0-alpha.9", "1.0.0-alpha.10") < 0)
        assertTrue(cmp("1.0.0-100", "1.0.0-99") > 0)
    }

    @Test
    fun `alphanumeric identifiers are compared in ASCII order`() {
        assertTrue(cmp("1.0.0-Z", "1.0.0-a") < 0)
        assertTrue(cmp("1.0.0-a", "1.0.0-b") < 0)
        assertTrue(cmp("1.0.0-a-", "1.0.0-a0") < 0) // '-' (45) < '0' (48)
        assertTrue(cmp("1.0.0-abc", "1.0.0-abd") < 0)
        assertTrue(cmp("1.0.0-ab", "1.0.0-abc") < 0)
    }

    @Test
    fun `a larger set of fields wins when the common prefix is equal`() {
        assertTrue(cmp("1.0.0-a.b", "1.0.0-a.b.c") < 0)
        assertTrue(cmp("1.0.0-a", "1.0.0-a.0") < 0)
    }

    @Test
    fun `sorting a mixed list gives precedence order`() {
        val input = listOf("1.0.0", "1.0.0-rc.1", "0.9.0", "1.0.0-alpha", "1.0.1-beta", "1.0.0-alpha.1", "1.0.0-beta.11", "1.0.0-beta.2")
        val expected = listOf("0.9.0", "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0", "1.0.1-beta")
        assertEquals(expected, input.map { it.toVersion() }.sorted().map { it.toString() })
    }

    @Test
    fun `comparison is transitive on a sample`() {
        val vs = listOf("0.0.1", "0.1.0", "1.0.0-a", "1.0.0-a.1", "1.0.0-1", "1.0.0", "1.0.1", "2.0.0-rc").map { it.toVersion() }
        for (a in vs) for (b in vs) for (c in vs) {
            if (a < b && b < c) assertTrue(a < c)
        }
    }

    @Test
    fun `compareTo is antisymmetric`() {
        val vs = listOf("0.0.1", "1.0.0-a", "1.0.0-1", "1.0.0", "1.2.3+b").map { it.toVersion() }
        for (a in vs) for (b in vs) {
            assertEquals(a.compareTo(b).coerceIn(-1, 1), -b.compareTo(a).coerceIn(-1, 1))
        }
    }

    @Test
    fun `max and min work through Comparable`() {
        val vs = listOf("1.0.0", "1.0.0-rc.1", "2.0.0-alpha", "0.1.0").map { it.toVersion() }
        assertEquals("2.0.0-alpha", vs.max().toString())
        assertEquals("0.1.0", vs.min().toString())
    }
}
