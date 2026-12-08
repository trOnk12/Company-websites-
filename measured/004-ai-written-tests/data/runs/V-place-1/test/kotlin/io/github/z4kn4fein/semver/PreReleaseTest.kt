package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTest {
    @Test
    fun defaultIsZero() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun blankInputBecomesDefault() {
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("   ").toString())
    }

    @Test
    fun toStringJoinsParts() {
        assertEquals("alpha.1.x-y", PreRelease("alpha.1.x-y").toString())
    }

    @Test
    fun inputIsTrimmed() {
        assertEquals("alpha.1", PreRelease("  alpha.1 ").toString())
    }

    @Test
    fun identityIsFirstPart() {
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("7", PreRelease("7.a").identity)
    }

    @ParameterizedTest
    @ValueSource(strings = ["a..b", ".a", "a.", "01", "a.007", "a_b", "a b", "a+b", "é", "a.b.", "1.00"])
    fun rejectsInvalid(s: String) {
        assertFailsWith<VersionFormatException> { PreRelease(s) }
    }

    @Test
    fun errorMessagesDescribeProblem() {
        val empty = assertFailsWith<VersionFormatException> { PreRelease("a..b") }
        assertTrue(empty.message!!.contains("empty part"), empty.message)
        val zero = assertFailsWith<VersionFormatException> { PreRelease("a.01") }
        assertTrue(zero.message!!.contains("leading zero"), zero.message)
        val bad = assertFailsWith<VersionFormatException> { PreRelease("a.b_c") }
        assertTrue(bad.message!!.contains("invalid character"), bad.message)
        assertTrue(bad.message!!.contains("(a.b_c)"), bad.message)
    }

    @Test
    fun acceptsZeroAndLeadingZeroInAlphanumeric() {
        assertEquals("0", PreRelease("0").toString())
        assertEquals("0a", PreRelease("0a").toString())
        assertEquals("00a", PreRelease("00a").toString())
    }

    @Test
    fun incrementAddsZeroWhenNoNumber() {
        assertEquals("alpha.0", PreRelease("alpha").increment().toString())
    }

    @Test
    fun incrementBumpsTrailingNumber() {
        assertEquals("alpha.2", PreRelease("alpha.1").increment().toString())
        assertEquals("alpha.10", PreRelease("alpha.9").increment().toString())
        assertEquals("1", PreRelease("0").increment().toString())
    }

    @Test
    fun incrementBumpsLastNumberEvenWhenFollowedByText() {
        assertEquals("1.1.b", PreRelease("1.0.b").increment().toString())
        assertEquals("a.2.b", PreRelease("a.1.b").increment().toString())
    }

    @Test
    fun incrementReturnsNewObject() {
        val p = PreRelease("a.1")
        p.increment()
        assertEquals("a.1", p.toString())
    }

    @Test
    fun comparingNumericParts() {
        assertTrue(PreRelease("1") < PreRelease("2"))
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("a.2") < PreRelease("a.11"))
    }

    @Test
    fun numericIsLowerThanAlphanumeric() {
        assertTrue(PreRelease("1") < PreRelease("a"))
        assertTrue(PreRelease("a") > PreRelease("999"))
    }

    @Test
    fun alphanumericComparedLexically() {
        assertTrue(PreRelease("alpha") < PreRelease("beta"))
        assertTrue(PreRelease("Z") < PreRelease("a"))
        assertTrue(PreRelease("a") < PreRelease("a-b"))
        assertTrue(PreRelease("rc1") < PreRelease("rc2"))
        assertTrue(PreRelease("rc10") < PreRelease("rc2"))
    }

    @Test
    fun longerSetWinsWhenPrefixEqual() {
        assertTrue(PreRelease("a") < PreRelease("a.0"))
        assertTrue(PreRelease("a.b") < PreRelease("a.b.c"))
    }

    @Test
    fun firstDifferingPartDecides() {
        assertTrue(PreRelease("a.1.z") < PreRelease("a.2.a"))
    }

    @Test
    fun equalityAndHash() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertNotEquals<Any?>(PreRelease("a"), "a")
        assertNotEquals<Any?>(PreRelease("a"), null)
        assertEquals(0, PreRelease("a.b").compareTo(PreRelease("a.b")))
    }

    @Test
    fun toPreReleaseExtension() {
        assertEquals(PreRelease("x.1"), "x.1".toPreRelease())
        assertFailsWith<VersionFormatException> { "01".toPreRelease() }
    }
}
