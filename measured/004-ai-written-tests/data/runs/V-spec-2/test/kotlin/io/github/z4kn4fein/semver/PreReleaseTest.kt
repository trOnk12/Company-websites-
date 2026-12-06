package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class PreReleaseTest {
    @Test
    fun identityIsFirstPart() {
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("0", PreRelease("0").identity)
    }

    @Test
    fun toStringJoinsParts() {
        assertEquals("a.b.1", PreRelease("a.b.1").toString())
    }

    @Test
    fun defaultIsZero() {
        assertEquals("0", PreRelease.default.toString())
    }

    @Test
    fun stringExtension() {
        assertEquals("rc.1", "rc.1".toPreRelease().toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["a..b", ".a", "a.", "01", "a.01", "a_b", "a b", "a+b", "a.b!", "é", "-1.", "00"])
    fun invalidRejected(s: String) {
        assertFailsWith<VersionFormatException> { PreRelease(s) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "10", "a", "A", "-", "--", "a-b", "0a", "00a", "1.2.3", "x-y-z.--", "alpha.1"])
    fun validAccepted(s: String) {
        assertEquals(s, PreRelease(s).toString())
    }

    @Test
    fun exceptionMessagesDescribeProblem() {
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a..b") }.message!!.contains("empty"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("01") }.message!!.contains("leading zero"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a_b") }.message!!.contains("invalid character"))
    }

    @Test
    fun incrementAppendsZeroWhenNoNumericPart() {
        assertEquals("alpha.0", PreRelease("alpha").increment().toString())
        assertEquals("a.b.0", PreRelease("a.b").increment().toString())
    }

    @Test
    fun incrementBumpsTrailingNumber() {
        assertEquals("alpha.2", PreRelease("alpha.1").increment().toString())
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("a.10", PreRelease("a.9").increment().toString())
    }

    @Test
    fun incrementBumpsLastNumericPart() {
        assertEquals("a.2.b", PreRelease("a.1.b").increment().toString())
        assertEquals("1.a.3", PreRelease("1.a.2").increment().toString())
        assertEquals("1.3", PreRelease("1.2").increment().toString())
    }

    @Test
    fun incrementDoesNotMutate() {
        val p = PreRelease("a.1")
        p.increment()
        assertEquals("a.1", p.toString())
    }

    @Test
    fun compareParts() {
        assertTrue(PreRelease("a") < PreRelease("b"))
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("10") < PreRelease("a"))
        assertTrue(PreRelease("a") < PreRelease("a.0"))
        assertTrue(PreRelease("a.b") > PreRelease("a.1"))
        assertEquals(0, PreRelease("a.1").compareTo(PreRelease("a.1")))
    }

    @Test
    fun equalsAndHashCode() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertFalse(PreRelease("a").equals("a"))
        assertFalse(PreRelease("a").equals(null))
    }
}
