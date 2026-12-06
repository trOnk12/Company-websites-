package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTest {
    @Test
    fun `parses dot separated parts`() {
        assertEquals("alpha.1.x-y", PreRelease("alpha.1.x-y").toString())
        assertEquals("alpha", PreRelease("alpha").identity)
        assertEquals("alpha", PreRelease("alpha.1").identity)
    }

    @Test
    fun `default is zero`() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun `string extension builds a pre-release`() {
        assertEquals("a.b", "a.b".toPreRelease().toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "1", "alpha", "a.b", "0.0", "x-y-z.--", "0A", "1a", "a1", "-", "--", "10.20", "alpha-1", "A.B"])
    fun `accepts valid`(s: String) {
        assertEquals(s, PreRelease(s).toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["01", "00", "a.01", "a..b", ".a", "a.", "a b", "a_b", "a+b", "a.b!", "é", "a.٣", "1.2.003", "a. .b"])
    fun `rejects invalid`(s: String) {
        assertFailsWith<VersionFormatException> { PreRelease(s) }
    }

    @Test
    fun `leading zero error message names the part`() {
        val ex = assertFailsWith<VersionFormatException> { PreRelease("a.007") }
        assertTrue(ex.message!!.contains("007"))
    }

    @Test
    fun `increment bumps a trailing number`() {
        assertEquals("alpha.2", PreRelease("alpha.1").increment().toString())
        assertEquals("alpha.10", PreRelease("alpha.9").increment().toString())
        assertEquals("5", PreRelease("4").increment().toString())
    }

    @Test
    fun `increment appends zero when there is no number`() {
        assertEquals("alpha.0", PreRelease("alpha").increment().toString())
        assertEquals("alpha.beta.0", PreRelease("alpha.beta").increment().toString())
        assertEquals("1a.0", PreRelease("1a").increment().toString())
    }

    @Test
    fun `increment returns a new object`() {
        val p = PreRelease("a.1")
        val q = p.increment()
        assertEquals("a.1", p.toString())
        assertEquals("a.2", q.toString())
    }

    @Test
    fun `compare follows the spec`() {
        val order = listOf("alpha", "alpha.1", "alpha.beta", "beta", "beta.2", "beta.11", "rc.1").map { PreRelease(it) }
        for (i in order.indices) for (j in order.indices) {
            assertEquals(i.compareTo(j), order[i].compareTo(order[j]).coerceIn(-1, 1))
        }
    }

    @Test
    fun `numeric parts rank below text parts`() {
        assertTrue(PreRelease("1") < PreRelease("a"))
        assertTrue(PreRelease("99999") < PreRelease("0a"))
        assertTrue(PreRelease("a.1") < PreRelease("a.a"))
    }

    @Test
    fun `equals and hashCode`() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertNotEquals(PreRelease("a"), PreRelease("A"))
        assertFalse(PreRelease("a").equals(null))
        assertFalse(PreRelease("a").equals("a"))
    }
}
