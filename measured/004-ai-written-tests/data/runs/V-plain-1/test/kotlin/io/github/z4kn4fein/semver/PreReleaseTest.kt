package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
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
        assertEquals(PreRelease.default, PreRelease(""))
    }

    @Test
    fun `identity is the first part`() {
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("alpha", "alpha".toPreRelease().identity)
        assertEquals("1", PreRelease("1.a").identity)
    }

    @Test
    fun `toString joins parts and trims`() {
        assertEquals("a.b.1", PreRelease(" a.b.1 ").toString())
        assertEquals("x-y.--", PreRelease("x-y.--").toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "1", "10", "a", "A", "a-b", "-", "--", "0a", "1a", "a.b.c", "0.0.0", "a.1", "1.a"])
    fun `valid strings`(s: String) {
        assertEquals(s, PreRelease(s).toString())
    }

    @Test
    fun `empty part message`() {
        val e = assertFailsWith<VersionFormatException> { PreRelease("a..b") }
        assertEquals("Pre-release identity contains an empty part. (a..b)", e.message)
        assertFailsWith<VersionFormatException> { PreRelease(".a") }
        assertFailsWith<VersionFormatException> { PreRelease("a.") }
        assertFailsWith<VersionFormatException> { PreRelease("a. .b") }
    }

    @Test
    fun `leading zero message`() {
        val e = assertFailsWith<VersionFormatException> { PreRelease("a.01") }
        assertEquals("Pre-release part '01' is numeric but contains a leading zero. (a.01)", e.message)
        assertFailsWith<VersionFormatException> { PreRelease("00") }
    }

    @Test
    fun `invalid character message`() {
        val e = assertFailsWith<VersionFormatException> { PreRelease("a.b_c") }
        assertEquals("Pre-release part 'b_c' contains an invalid character. (a.b_c)", e.message)
        assertFailsWith<VersionFormatException> { PreRelease("a+b") }
        assertFailsWith<VersionFormatException> { PreRelease("a b") }
        assertFailsWith<VersionFormatException> { PreRelease("é") }
    }

    @Test
    fun `increment adds 0 when there is no numeric part`() {
        assertEquals("alpha.0", PreRelease("alpha").increment().toString())
        assertEquals("a.b.0", PreRelease("a.b").increment().toString())
    }

    @Test
    fun `increment bumps the last numeric part`() {
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("alpha.2", PreRelease("alpha.1").increment().toString())
        assertEquals("1.b.3", PreRelease("1.b.2").increment().toString())
        assertEquals("10", PreRelease("9").increment().toString())
    }

    @Test
    fun `increment does not change the original`() {
        val p = PreRelease("a.1")
        p.increment()
        assertEquals("a.1", p.toString())
    }

    @Test
    fun `increment with a repeated numeric value bumps the first occurrence (current behaviour, likely a bug)`() {
        // increment() looks the last numeric value up with indexOf, which finds the FIRST equal part
        assertEquals("2.1", PreRelease("1.1").increment().toString())
        assertEquals("a.2.b.1", PreRelease("a.1.b.1").increment().toString())
    }

    @Test
    fun `compare numeric vs numeric is numeric`() {
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("10") > PreRelease("2"))
    }

    @Test
    fun `compare numeric is lower than alphanumeric`() {
        assertTrue(PreRelease("99") < PreRelease("a"))
        assertTrue(PreRelease("a") > PreRelease("99"))
    }

    @Test
    fun `compare alphanumeric lexically`() {
        assertTrue(PreRelease("alpha") < PreRelease("beta"))
        assertTrue(PreRelease("Z") < PreRelease("a"))
        assertTrue(PreRelease("a-") > PreRelease("a"))
    }

    @Test
    fun `shorter is lower when prefix matches`() {
        assertTrue(PreRelease("a") < PreRelease("a.0"))
        assertTrue(PreRelease("a.0") > PreRelease("a"))
        assertTrue(PreRelease("a.b") < PreRelease("a.b.c"))
    }

    @Test
    fun `earlier difference dominates`() {
        assertTrue(PreRelease("a.9.9") < PreRelease("b.0"))
        assertTrue(PreRelease("a.1.z") < PreRelease("a.2.a"))
    }

    @Test
    fun `equality and hash code`() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertNotEquals(PreRelease("a"), PreRelease("a.0"))
        assertFalse(PreRelease("a").equals(null))
        assertFalse(PreRelease("a").equals("a"))
        assertEquals(0, PreRelease("a").compareTo(PreRelease("a")))
    }

    @Test
    fun `numbers too large for Int are compared as text`() {
        // 10 digit numbers do not fit in an Int so they behave like alphanumeric parts
        assertTrue(PreRelease("99999999999") > PreRelease("5"))
        assertTrue(PreRelease("99999999999") < PreRelease("a"))
        assertTrue(PreRelease("99999999999") < PreRelease("999999999990"))
    }

    @Test
    fun `string extension`() {
        assertEquals(PreRelease("a.1"), "a.1".toPreRelease())
    }
}
