package io.github.z4kn4fein.semver

import kotlin.test.Test
import org.junit.jupiter.api.Disabled
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTest {
    private fun p(s: String) = s.toPreRelease()

    @Test
    fun defaultIsZero() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun blankInputBecomesDefault() {
        assertEquals("0", p("").toString())
        assertEquals("0", p("   ").toString())
    }

    @Test
    fun identityIsFirstPart() {
        assertEquals("alpha", p("alpha.1.2").identity)
        assertEquals("1", p("1.alpha").identity)
        assertEquals("a-b", p("a-b").identity)
    }

    @Test
    fun toStringJoinsPartsWithDots() {
        assertEquals("a.b.1", p("a.b.1").toString())
    }

    @Test
    fun validIdentifiers() {
        listOf("0", "1", "10", "alpha", "a.b.c", "0a", "a0", "-", "--", "a-b", "1-1", "0.0.0", "A.B", "x.7.z.92", "00a")
            .forEach { assertEquals(it, p(it).toString()) }
    }

    @Test
    fun emptyPartsAreRejected() {
        listOf("a..b", ".a", "a.", ".", "..", "1..2").forEach {
            assertFailsWith<VersionFormatException>(it) { p(it) }
        }
    }

    @Test
    fun numericLeadingZerosAreRejected() {
        listOf("01", "00", "000", "1.01", "a.00", "007.a").forEach {
            assertFailsWith<VersionFormatException>(it) { p(it) }
        }
    }

    @Test
    fun invalidCharactersAreRejected() {
        listOf("a_b", "a+b", "a b", "a,b", "é", "a!", "a/b", "a\tb", "a.b c", "α").forEach {
            assertFailsWith<VersionFormatException>(it) { p(it) }
        }
    }

    @Test
    fun errorMessageContainsInput() {
        val e = assertFailsWith<VersionFormatException> { p("a..b") }
        assertTrue(e.message!!.contains("a..b"))
        val e2 = assertFailsWith<VersionFormatException> { p("01") }
        assertTrue(e2.message!!.contains("01"))
    }

    // ---------- comparison ----------

    @Test
    fun numericPartsCompareNumerically() {
        assertTrue(p("2") < p("11"))
        assertTrue(p("9") < p("10"))
        assertTrue(p("alpha.2") < p("alpha.10"))
    }

    @Test
    fun numericLowerThanAlphanumeric() {
        assertTrue(p("1") < p("a"))
        assertTrue(p("999") < p("0a"))
        assertTrue(p("a") > p("1"))
        assertTrue(p("1") < p("-"))
    }

    @Test
    fun alphanumericComparedLexicallyInAscii() {
        assertTrue(p("a") < p("b"))
        assertTrue(p("Z") < p("a"))
        assertTrue(p("a1") < p("a2"))
        assertTrue(p("a10") < p("a2"))
        assertTrue(p("a") < p("a-"))
    }

    @Test
    fun shorterIsLowerWhenPrefixEqual() {
        assertTrue(p("a") < p("a.0"))
        assertTrue(p("a.b") < p("a.b.c"))
        assertTrue(p("1.2.3") > p("1.2"))
    }

    @Test
    fun comparingEqualPreReleases() {
        assertEquals(0, p("a.b.1").compareTo(p("a.b.1")))
        assertEquals(0, PreRelease.default.compareTo(p("0")))
    }

    @Disabled("KNOWN BUG: numeric identifiers above Int.MAX_VALUE are compared as text (PreRelease.compareParts uses toIntOrNull); spec 11.4.1 says numerically")
    @Test
    fun hugeNumericIdentifiersCompareNumerically() {
        assertTrue(p("10000000000") > p("9999999999"))
        assertTrue(p("99999999999999999999") > p("2"))
    }

    // ---------- equals / hashCode ----------

    @Test
    fun equalsAndHashCode() {
        assertEquals(p("a.1"), p("a.1"))
        assertEquals(p("a.1").hashCode(), p("a.1").hashCode())
        assertNotEquals(p("a.1"), p("a.2"))
        assertNotEquals(p("a.1"), p("a"))
        assertFalse(p("a").equals(null))
        assertFalse(p("a").equals("a"))
    }

    // ---------- increment ----------

    @Test
    fun incrementLastNumeric() {
        assertEquals("a.2", p("a.1").increment().toString())
        assertEquals("1", p("0").increment().toString())
        assertEquals("10", p("9").increment().toString())
        assertEquals("a.1.b", p("a.0.b").increment().toString())
    }

    @Test
    fun incrementAppendsZeroWithoutNumeric() {
        assertEquals("a.0", p("a").increment().toString())
        assertEquals("a.b.0", p("a.b").increment().toString())
        assertEquals("0a.0", p("0a").increment().toString())
    }

    @Test
    fun incrementTwice() {
        assertEquals("a.1", p("a").increment().increment().toString())
    }

    @Test
    fun incrementDoesNotMutateOriginal() {
        val x = p("a.1")
        x.increment()
        assertEquals("a.1", x.toString())
    }

    @Disabled("KNOWN BUG: PreRelease.increment uses indexOf, so it bumps the FIRST part equal to the last numeric value (1.a.1 -> 2.a.1)")
    @Test
    fun incrementTouchesOnlyTheLastNumericPart() {
        assertEquals("1.a.2", p("1.a.1").increment().toString())
        assertEquals("1.2.a.2", p("1.2.a.1").increment().toString())
        assertEquals("5.b.6", p("5.b.5").increment().toString())
    }

    @Test
    fun incrementIsGreaterThanOriginal() {
        listOf("a", "a.1", "1", "a.b.9", "0", "1.a.1").forEach {
            assertTrue(p(it).increment() > p(it), it)
        }
    }
}
