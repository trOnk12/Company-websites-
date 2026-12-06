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
    fun defaultAndBlank() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("   ").toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun identity() {
        assertEquals("alpha", "alpha.1.2".toPreRelease().identity)
    }

    @ParameterizedTest
    @ValueSource(strings = ["a.", ".a", "a..b", "01", "a.01", "a b", "a_b", "a.b!", "é"])
    fun invalid(input: String) {
        assertFailsWith<VersionFormatException> { PreRelease(input) }
    }

    @Test
    fun errorMessages() {
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a..b") }.message!!.contains("empty part"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a.01") }.message!!.contains("leading zero"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a.b$") }.message!!.contains("invalid character"))
    }

    @Test
    fun validEdgeCases() {
        assertEquals("0", PreRelease("0").toString())
        assertEquals("10", PreRelease("10").toString())
        assertEquals("0a", PreRelease("0a").toString())
        assertEquals("a-b.--", PreRelease("a-b.--").toString())
        assertEquals("a.b", PreRelease("  a.b  ").toString())
    }

    @Test
    fun incrementBehaviour() {
        assertEquals("alpha.0", PreRelease("alpha").increment().toString())
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("alpha.2", PreRelease("alpha.1").increment().toString())
        assertEquals("1.3.a", PreRelease("1.2.a").increment().toString())
        assertEquals("a.9.b.8".let { "a.9.b.9" }, PreRelease("a.9.b.8").increment().toString())
        assertEquals("a.10", PreRelease("a.9").increment().toString())
    }

    @Test
    fun incrementWithDuplicateNumericPartsBumpsFirstMatch() {
        // current behaviour: the first part equal to the last numeric value is incremented
        assertEquals("a.10.b.9", PreRelease("a.9.b.9").increment().toString())
    }

    @Test
    fun compare() {
        assertTrue(PreRelease("1") < PreRelease("2"))
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("10") < PreRelease("a"))
        assertTrue(PreRelease("a") > PreRelease("10"))
        assertTrue(PreRelease("a") < PreRelease("b"))
        assertTrue(PreRelease("a") < PreRelease("a.1"))
        assertTrue(PreRelease("a.1") > PreRelease("a"))
        assertEquals(0, PreRelease("a.1").compareTo(PreRelease("a.1")))
        assertTrue(PreRelease("alpha") < PreRelease("alpha-1"))
    }

    @Test
    fun equalsHashCode() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertFalse(PreRelease("a").equals(null))
        assertFalse(PreRelease("a").equals("a"))
    }
}
