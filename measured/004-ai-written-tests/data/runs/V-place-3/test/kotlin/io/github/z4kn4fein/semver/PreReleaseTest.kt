package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTest {
    @Test
    fun `parses and prints parts`() {
        assertEquals("alpha.1.x-y", PreRelease("alpha.1.x-y").toString())
        assertEquals("alpha", PreRelease("alpha").identity)
        assertEquals("alpha", PreRelease("alpha.2").identity)
    }

    @Test
    fun `blank input becomes default zero`() {
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("   ").toString())
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun `input is trimmed`() {
        assertEquals("alpha.1", PreRelease("  alpha.1 ").toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["a..b", ".a", "a.", "01", "a.007", "a b", "a_b", "a+b", "a. b", "é", "00"])
    fun `invalid input throws`(input: String) {
        assertFailsWith<VersionFormatException> { PreRelease(input) }
    }

    @Test
    fun `error message mentions the reason and input`() {
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a..b") }.message!!.contains("empty part"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a.01") }.message!!.contains("leading zero"))
        val invalid = assertFailsWith<VersionFormatException> { PreRelease("a.b!") }.message!!
        assertTrue(invalid.contains("invalid character"))
        assertTrue(invalid.contains("a.b!"))
    }

    @Test
    fun `zero and hyphen-leading parts are valid`() {
        assertEquals("0", PreRelease("0").toString())
        assertEquals("-", PreRelease("-").toString())
        assertEquals("0a", PreRelease("0a").toString())
        assertEquals("01a", PreRelease("01a").toString())
    }

    @Test
    fun `increment bumps last numeric part`() {
        assertEquals("alpha.2", PreRelease("alpha.1").increment().toString())
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("10", PreRelease("9").increment().toString())
        assertEquals("alpha.2.beta", PreRelease("alpha.1.beta").increment().toString())
        assertEquals("1.beta.4", PreRelease("1.beta.3").increment().toString())
    }

    @Test
    fun `increment appends zero when no numeric part`() {
        assertEquals("alpha.0", PreRelease("alpha").increment().toString())
        assertEquals("a.b.0", PreRelease("a.b").increment().toString())
    }

    @Test
    fun `increment returns a new object`() {
        val p = PreRelease("a.1")
        p.increment()
        assertEquals("a.1", p.toString())
    }

    @Test
    fun `compare numeric parts numerically`() {
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("beta.2") < PreRelease("beta.11"))
    }

    @Test
    fun `compare alphanumeric parts lexically`() {
        assertTrue(PreRelease("alpha") < PreRelease("beta"))
        assertTrue(PreRelease("Z") < PreRelease("a"))
        assertTrue(PreRelease("a-b") < PreRelease("a-c"))
    }

    @Test
    fun `numeric is lower than alphanumeric`() {
        assertTrue(PreRelease("1") < PreRelease("a"))
        assertTrue(PreRelease("a") > PreRelease("999"))
        assertTrue(PreRelease("alpha.1") < PreRelease("alpha.beta"))
    }

    @Test
    fun `longer is greater when prefix equal`() {
        assertTrue(PreRelease("alpha") < PreRelease("alpha.1"))
        assertTrue(PreRelease("alpha.1") > PreRelease("alpha"))
    }

    @Test
    fun `first difference wins over length`() {
        assertTrue(PreRelease("a.1.1.1") < PreRelease("b"))
    }

    @Test
    fun `equality and hash code`() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertNotEquals<Any?>(PreRelease("a"), "a")
        assertNotEquals<Any?>(PreRelease("a"), null)
        assertEquals(0, PreRelease("a.b").compareTo(PreRelease("a.b")))
    }

    @Test
    fun `string extension`() {
        assertEquals(PreRelease("x.1"), "x.1".toPreRelease())
    }
}
