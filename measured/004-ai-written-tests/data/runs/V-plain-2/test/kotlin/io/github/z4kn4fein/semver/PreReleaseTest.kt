package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTest {
    @Test
    fun `default is 0`() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun `blank strings give the default part`() {
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("  ").toString())
        assertEquals("0", "".toPreRelease().toString())
    }

    @Test
    fun `toString joins parts with dots`() {
        assertEquals("alpha.1.x-y", PreRelease("alpha.1.x-y").toString())
        assertEquals("alpha", " alpha ".toPreRelease().toString())
    }

    @Test
    fun `identity is the first part`() {
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("5", PreRelease("5").identity)
    }

    @ParameterizedTest
    @ValueSource(strings = ["a..b", "..", ".", "a.", ".a", "a. .b", "00", "a.00", "a.0123", "a b", "a_b", "a+b", "ü"])
    fun `invalid input throws`(input: String) {
        val e = assertFailsWith<VersionFormatException> { PreRelease(input) }
        assertTrue(e.message!!.endsWith("($input)"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "1", "10", "a", "A", "-", "--", "a-b", "0a", "00a", "1-1", "a.0.b", "x.7.z-y"])
    fun `valid input is accepted`(input: String) {
        assertEquals(input, PreRelease(input).toString())
    }

    // ---------- increment ----------

    @ParameterizedTest
    @CsvSource(
        "0,1",
        "9,10",
        "alpha,alpha.0",
        "alpha.0,alpha.1",
        "alpha.1,alpha.2",
        "alpha.1.beta,alpha.2.beta",
        "alpha.beta,alpha.beta.0",
        "1.alpha,2.alpha",
        "0a,0a.0",
    )
    fun increment(input: String, expected: String) {
        assertEquals(expected, PreRelease(input).increment().toString())
    }

    @Test
    fun `increment returns a new object`() {
        val p = PreRelease("a.1")
        val q = p.increment()
        assertEquals("a.1", p.toString())
        assertEquals("a.2", q.toString())
    }

    // ---------- comparison ----------

    @ParameterizedTest
    @CsvSource(
        "alpha,alpha.1",
        "alpha.1,alpha.beta",
        "alpha.beta,beta",
        "beta,beta.2",
        "beta.2,beta.11",
        "beta.11,rc.1",
        "1,2",
        "2,10",
        "9,10",
        "1,alpha",
        "99,a",
        "A,a",
        "Z,a",
        "a,b",
        "a,a-",
        "1.2,1.3",
        "1.9,1.10",
        "a.b,a.c",
        "alpha,alphb",
        "a,aa",
    )
    fun `left is lower than right`(left: String, right: String) {
        val l = PreRelease(left)
        val r = PreRelease(right)
        assertTrue(l < r, "$left < $right")
        assertTrue(r > l, "$right > $left")
        assertTrue(l.compareTo(r) < 0)
        assertTrue(r.compareTo(l) > 0)
        assertNotEquals(l, r)
    }

    @Test
    fun `equal pre-releases compare to zero`() {
        assertEquals(0, PreRelease("a.1").compareTo(PreRelease("a.1")))
        assertEquals(0, PreRelease("5").compareTo(PreRelease("5")))
    }

    @Test
    fun `numeric parts are lower than text parts`() {
        assertEquals(-1, PreRelease("1").compareTo(PreRelease("a")).coerceIn(-1, 1))
        assertEquals(1, PreRelease("a").compareTo(PreRelease("1")).coerceIn(-1, 1))
    }

    @Test
    fun `text parts compare in plain character order`() {
        assertTrue(PreRelease("B") < PreRelease("a"))
        assertTrue(PreRelease("a") < PreRelease("b"))
        assertTrue(PreRelease("a") < PreRelease("a-"))
    }

    // ---------- equality ----------

    @Test
    fun `equals and hashCode follow the parts`() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertEquals(PreRelease("").hashCode(), PreRelease.default.hashCode())
        assertEquals(PreRelease("a.1").toString().hashCode(), PreRelease("a.1").hashCode())
    }

    @Test
    fun `equals rejects other types`() {
        val p = PreRelease("a")
        assertFalse(p.equals(null))
        assertFalse(p.equals("a"))
        assertTrue(p.equals(p))
    }
}
