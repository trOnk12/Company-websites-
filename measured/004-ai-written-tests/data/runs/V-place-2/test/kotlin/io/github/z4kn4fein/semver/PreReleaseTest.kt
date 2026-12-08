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
    fun parsesAndPrints() {
        assertEquals("alpha.1", PreRelease("alpha.1").toString())
        assertEquals("alpha.1", "alpha.1".toPreRelease().toString())
    }

    @Test
    fun identityIsFirstPart() {
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("rc", PreRelease("rc").identity)
        assertEquals("0", PreRelease("0").identity)
    }

    @Test
    fun blankBecomesDefault() {
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("   ").toString())
        assertEquals("0", PreRelease.default.toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["a..b", ".a", "a.", "01", "a.01", "a_b", "a b", "a.b$", "é", "a+b", "00"])
    fun invalidPartsThrow(input: String) {
        assertFailsWith<VersionFormatException> { PreRelease(input) }
    }

    @Test
    fun zeroAndHyphenAreValid() {
        PreRelease("0")
        PreRelease("a-b")
        PreRelease("-")
        PreRelease("0a")
        PreRelease("0-1")
    }

    @Test
    fun errorMessagesDescribeProblem() {
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a..b") }.message!!.contains("empty"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("01") }.message!!.contains("leading zero"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a_b") }.message!!.contains("invalid character"))
    }

    @Test
    fun incrementLastNumericPart() {
        assertEquals("alpha.2", PreRelease("alpha.1").increment().toString())
        assertEquals("alpha.10", PreRelease("alpha.9").increment().toString())
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("alpha.0", PreRelease("alpha").increment().toString())
        assertEquals("a.b.0", PreRelease("a.b").increment().toString())
    }

    @Test
    fun incrementKeepsOriginalUnchanged() {
        val p = PreRelease("rc.1")
        p.increment()
        assertEquals("rc.1", p.toString())
    }

    @Test
    fun incrementWithTwoDifferentNumericParts() {
        assertEquals("alpha.1.3", PreRelease("alpha.1.2").increment().toString())
        assertEquals("1.alpha.3", PreRelease("1.alpha.2").increment().toString())
    }

    @Test
    fun compareNumericParts() {
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("alpha.2") < PreRelease("alpha.10"))
    }

    @Test
    fun numericLowerThanAlphanumeric() {
        assertTrue(PreRelease("1") < PreRelease("a"))
        assertTrue(PreRelease("a") > PreRelease("1"))
        assertTrue(PreRelease("9") < PreRelease("1a"))
    }

    @Test
    fun alphanumericComparedLexically() {
        assertTrue(PreRelease("alpha") < PreRelease("beta"))
        assertTrue(PreRelease("B") < PreRelease("a"))
        assertTrue(PreRelease("a-b") < PreRelease("a-c"))
    }

    @Test
    fun longerSetHasHigherPrecedenceWhenPrefixEqual() {
        assertTrue(PreRelease("alpha") < PreRelease("alpha.1"))
        assertTrue(PreRelease("alpha.1") < PreRelease("alpha.1.0"))
    }

    @Test
    fun earlierPartDecides() {
        assertTrue(PreRelease("alpha.5.5") < PreRelease("beta.0.0"))
    }

    @Test
    fun equalsAndHashCode() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertNotEquals(PreRelease("a"), PreRelease("a.0"))
        assertFalse(PreRelease("a").equals(null))
        assertFalse(PreRelease("a").equals("a"))
        assertEquals(0, PreRelease("a").compareTo(PreRelease("a")))
    }

    @Test
    fun surroundingWhitespaceTrimmed() {
        assertEquals(PreRelease("a.b"), PreRelease(" a.b "))
    }
}
