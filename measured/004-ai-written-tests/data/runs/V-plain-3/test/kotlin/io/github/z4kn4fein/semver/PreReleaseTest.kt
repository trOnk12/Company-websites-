package io.github.z4kn4fein.semver

import io.kotest.assertions.throwables.shouldThrow
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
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
    fun `blank input gives the default`() {
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("   ").toString())
        assertEquals(PreRelease.default, PreRelease(""))
    }

    @Test
    fun `identity is the first part`() {
        assertEquals("alpha", PreRelease("alpha").identity)
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("1", PreRelease("1.alpha").identity)
    }

    @Test
    fun `toString joins the parts`() {
        assertEquals("alpha.1.x-y", PreRelease("alpha.1.x-y").toString())
        assertEquals("alpha.1", " alpha.1 ".toPreRelease().toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["a", "0", "10", "a-b", "-", "--", "a.b.c", "0a", "1.2.3", "ALPHA", "x.7.z.92"])
    fun `valid inputs`(s: String) {
        assertEquals(s, PreRelease(s).toString())
    }

    @Test
    fun `empty parts are rejected`() {
        val e = assertFailsWith<VersionFormatException> { PreRelease("a..b") }
        assertEquals("Pre-release identity contains an empty part. (a..b)", e.message)
        shouldThrow<VersionFormatException> { PreRelease(".a") }
        shouldThrow<VersionFormatException> { PreRelease("a.") }
        shouldThrow<VersionFormatException> { PreRelease("a. .b") }
    }

    @Test
    fun `numeric parts with leading zero are rejected`() {
        val e = assertFailsWith<VersionFormatException> { PreRelease("a.01") }
        assertEquals("Pre-release part '01' is numeric but contains a leading zero. (a.01)", e.message)
        shouldThrow<VersionFormatException> { PreRelease("00") }
        PreRelease("0")
        PreRelease("0a")
        PreRelease("a.0")
    }

    @ParameterizedTest
    @ValueSource(strings = ["a_b", "a b", "a+b", "é", "a.b#", "a/b"])
    fun `invalid characters are rejected`(s: String) {
        val e = assertFailsWith<VersionFormatException> { PreRelease(s) }
        assertTrue(e.message!!.contains("contains an invalid character."))
        assertTrue(e.message!!.endsWith("($s)"))
    }

    @Test
    fun `increment bumps the last numeric part`() {
        assertEquals("beta.2", PreRelease("beta.1").increment().toString())
        assertEquals("beta.10", PreRelease("beta.9").increment().toString())
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("rc.1.4", PreRelease("rc.1.3").increment().toString())
        assertEquals("rc.5.x", PreRelease("rc.4.x").increment().toString())
    }

    @Test
    fun `increment appends 0 when nothing is numeric`() {
        assertEquals("beta.0", PreRelease("beta").increment().toString())
        assertEquals("a.b.0", PreRelease("a.b").increment().toString())
        assertEquals("0a.0", PreRelease("0a").increment().toString())
    }

    @Test
    fun `increment does not change the original`() {
        val p = PreRelease("beta.1")
        p.increment()
        assertEquals("beta.1", p.toString())
        val d = PreRelease.default
        d.increment()
        assertEquals("0", d.toString())
    }

    @Test
    fun `increment twice`() {
        assertEquals("beta.1", PreRelease("beta").increment().increment().toString())
    }

    @Test
    fun `numeric parts are compared as numbers`() {
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("1.2") < PreRelease("1.10"))
        assertTrue(PreRelease("11") > PreRelease("9"))
    }

    @Test
    fun `numeric parts are lower than alphanumeric ones`() {
        assertTrue(PreRelease("999") < PreRelease("a"))
        assertTrue(PreRelease("a") > PreRelease("999"))
        assertTrue(PreRelease("1") < PreRelease("0a"))
    }

    @Test
    fun `alphanumeric parts compare in ASCII order`() {
        assertTrue(PreRelease("alpha") < PreRelease("beta"))
        assertTrue(PreRelease("Z") < PreRelease("a"))
        assertTrue(PreRelease("a-") > PreRelease("a"))
        assertTrue(PreRelease("a1") < PreRelease("a2"))
        assertTrue(PreRelease("a10") < PreRelease("a2"))
    }

    @Test
    fun `a shorter list is lower when it is a prefix`() {
        assertTrue(PreRelease("alpha") < PreRelease("alpha.1"))
        assertTrue(PreRelease("alpha.1") > PreRelease("alpha"))
        assertTrue(PreRelease("alpha.1") < PreRelease("alpha.beta"))
        assertTrue(PreRelease("alpha.1.1") > PreRelease("alpha.1"))
    }

    @Test
    fun `first difference wins over length`() {
        assertTrue(PreRelease("a.b.c.d") < PreRelease("b"))
        assertTrue(PreRelease("b") > PreRelease("a.z.z"))
    }

    @Test
    fun `compareTo is zero for equal values`() {
        assertEquals(0, PreRelease("a.1").compareTo(PreRelease("a.1")))
        assertEquals(0, PreRelease("1").compareTo(PreRelease("1")))
    }

    @Test
    fun `equals and hashCode`() {
        val a = PreRelease("a.1")
        assertEquals(a, a)
        assertEquals(a, PreRelease("a.1"))
        assertEquals(a.hashCode(), PreRelease("a.1").hashCode())
        assertEquals(a.toString().hashCode(), a.hashCode())
        assertNotEquals(a, PreRelease("a.2"))
        assertNotEquals(a, PreRelease("a"))
        assertFalse(a.equals(null))
        assertFalse(a.equals("a.1"))
    }

    @ParameterizedTest
    @CsvSource("a, a.0", "a.1, a.2", "0, 1")
    fun `increment table`(
        from: String,
        to: String,
    ) {
        assertEquals(to, PreRelease(from).increment().toString())
    }
}
