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
    fun `default is zero`() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "   ", "\t"])
    fun `blank string gives default part`(s: String) {
        assertEquals("0", PreRelease(s).toString())
        assertEquals(PreRelease.default, PreRelease(s))
    }

    @Test
    fun `parses dot separated parts and exposes identity`() {
        val p = PreRelease("alpha.1.beta")
        assertEquals("alpha.1.beta", p.toString())
        assertEquals("alpha", p.identity)
        assertEquals("alpha", "alpha".toPreRelease().identity)
    }

    @Test
    fun `surrounding whitespace is trimmed`() {
        assertEquals("alpha.1", PreRelease("  alpha.1  ").toString())
    }

    @Test
    fun `accepts hyphens and zero`() {
        assertEquals("a-b.0.--", PreRelease("a-b.0.--").toString())
        assertEquals("0", PreRelease("0").toString())
        assertEquals("0a", PreRelease("0a").toString())
        assertEquals("10", PreRelease("10").toString())
    }

    @Test
    fun `rejects empty parts`() {
        val e1 = assertFailsWith<VersionFormatException> { PreRelease("a..b") }
        assertEquals("Pre-release identity contains an empty part. (a..b)", e1.message)
        assertFailsWith<VersionFormatException> { PreRelease(".a") }
        assertFailsWith<VersionFormatException> { PreRelease("a.") }
        assertFailsWith<VersionFormatException> { PreRelease("a. .b") }
    }

    @Test
    fun `rejects numeric leading zero`() {
        val e = assertFailsWith<VersionFormatException> { PreRelease("a.01") }
        assertEquals("Pre-release part '01' is numeric but contains a leading zero. (a.01)", e.message)
        assertFailsWith<VersionFormatException> { PreRelease("00") }
    }

    @ParameterizedTest
    @ValueSource(strings = ["a_b", "a+b", "a b.c", "é", "a#"])
    fun `rejects invalid characters`(s: String) {
        val e = assertFailsWith<VersionFormatException> { PreRelease(s) }
        assertTrue(e.message!!.contains("invalid character"))
        assertTrue(e.message!!.endsWith("($s)"))
    }

    @ParameterizedTest
    @CsvSource(
        "alpha,alpha.0",
        "alpha.1,alpha.2",
        "alpha.9,alpha.10",
        "1,2",
        "0,1",
        "1.2.3,1.2.4",
        "1.a.2.b,1.a.3.b",
        "a.1.b.2,a.1.b.3",
        "a1,a1.0",
        "a.b,a.b.0",
    )
    fun `increment`(
        start: String,
        expected: String,
    ) {
        assertEquals(expected, PreRelease(start).increment().toString())
    }

    @Test
    fun `increment does not mutate`() {
        val p = PreRelease("a.1")
        p.increment()
        assertEquals("a.1", p.toString())
    }

    @Test
    fun `increment on repeated numeric value updates the last occurrence's first index`() {
        // indexOf finds the first occurrence of the value, so for equal numeric parts the first one changes.
        assertEquals("2.1", PreRelease("1.1").increment().toString())
    }

    @Test
    fun `numeric parts compare numerically`() {
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("10") > PreRelease("2"))
        assertEquals(0, PreRelease("5").compareTo(PreRelease("5")))
    }

    @Test
    fun `numeric is lower than alphanumeric`() {
        assertTrue(PreRelease("1") < PreRelease("a"))
        assertTrue(PreRelease("a") > PreRelease("1"))
        assertTrue(PreRelease("999") < PreRelease("0a"))
    }

    @Test
    fun `alphanumeric parts compare lexically in ASCII order`() {
        assertTrue(PreRelease("alpha") < PreRelease("beta"))
        assertTrue(PreRelease("B") < PreRelease("a"))
        assertTrue(PreRelease("a") < PreRelease("ab"))
    }

    @Test
    fun `longer set is greater when prefix is equal`() {
        assertTrue(PreRelease("alpha") < PreRelease("alpha.1"))
        assertTrue(PreRelease("alpha.1") > PreRelease("alpha"))
        assertTrue(PreRelease("a.1") < PreRelease("a.1.0"))
    }

    @Test
    fun `earlier part decides before later parts and length`() {
        assertTrue(PreRelease("a.9.9") < PreRelease("b"))
        assertTrue(PreRelease("a.2") < PreRelease("a.10"))
    }

    @Test
    fun `equality and hash code`() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertNotEquals(PreRelease("a.1"), PreRelease("a"))
        assertFalse(PreRelease("a").equals(null))
        assertFalse(PreRelease("a").equals("a"))
        val p = PreRelease("a")
        assertTrue(p == p)
    }

    @Test
    fun `numeric part larger than Int range compares as string`() {
        // toIntOrNull fails for these, so they are treated as alphanumeric
        val big = "99999999999"
        val bigger = "99999999998"
        assertTrue(PreRelease(bigger) < PreRelease(big))
        assertTrue(PreRelease("5") < PreRelease(big))
    }
}
