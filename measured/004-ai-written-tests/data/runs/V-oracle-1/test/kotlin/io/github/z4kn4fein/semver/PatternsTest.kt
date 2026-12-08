package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternsTest {
    private val version = Regex(Patterns.VERSION_REGEX)
    private val loose = Regex(Patterns.LOOSE_VERSION_REGEX)
    private val number = Regex(Patterns.ONLY_NUMBER_REGEX)
    private val alnum = Regex(Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX)

    @Test
    fun versionRegexCapturesGroups() {
        val m = version.matchEntire("1.22.333-alpha.1+build.5")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("22", m.groupValues[2])
        assertEquals("333", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.5", m.groupValues[5])
    }

    @Test
    fun versionRegexOptionalGroupsAreNull() {
        val m = version.matchEntire("1.2.3")!!
        assertNull(m.groups[4])
        assertNull(m.groups[5])
        val b = version.matchEntire("1.2.3+x")!!
        assertNull(b.groups[4])
        assertEquals("x", b.groups[5]!!.value)
    }

    @Test
    fun versionRegexRejects() {
        listOf("1.2", "1", "01.2.3", "1.02.3", "1.2.03", "1.2.3-", "1.2.3+", "1.2.3-01", "v1.2.3", "1.2.3 ", " 1.2.3", "1.2.3.4", "1.2.3-a..b").forEach {
            assertNull(version.matchEntire(it), it)
        }
    }

    @Test
    fun versionRegexAcceptsHyphenHeavyForms() {
        assertNotNull(version.matchEntire("1.0.0--"))
        assertNotNull(version.matchEntire("1.0.0-a-b-c+d-e-f"))
        assertEquals("a-b", version.matchEntire("1.0.0-a-b")!!.groupValues[4])
    }

    @Test
    fun versionRegexIsAnchored() {
        assertFalse(version.containsMatchIn("x1.2.3"))
        assertFalse(version.containsMatchIn("1.2.3x y"))
    }

    @Test
    fun looseRegexAcceptsPartialsAndPrefix() {
        listOf("1", "1.2", "1.2.3", "v1", "v1.2", "v1.2.3", "1-a", "1.2-a+b", "v1.2.3-a+b").forEach {
            assertNotNull(loose.matchEntire(it), it)
        }
    }

    @Test
    fun looseRegexCaptureGroups() {
        val m = loose.matchEntire("v1.2-rc.1+b")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc.1", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
    }

    @Test
    fun looseRegexRejects() {
        listOf("", "v", "1.2.3.4", "01", "1.02", "V1.0.0", "vv1", "1.2.3-", "1.x", "1.2.3-01").forEach {
            assertNull(loose.matchEntire(it), it)
        }
    }

    @Test
    fun onlyNumberRegex() {
        assertTrue(number.matches("0"))
        assertTrue(number.matches("0123"))
        assertTrue(number.matches("98765432109876543210"))
        assertFalse(number.matches(""))
        assertFalse(number.matches("1a"))
        assertFalse(number.matches("-1"))
        assertFalse(number.matches("1.0"))
        assertFalse(number.matches(" 1"))
    }

    @Test
    fun onlyAlphanumericOrHyphenRegex() {
        assertTrue(alnum.matches("abc-XYZ-019"))
        assertTrue(alnum.matches("-"))
        assertTrue(alnum.matches("0"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a_b"))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a b"))
        assertFalse(alnum.matches("é"))
    }

    @Test
    fun operatorConditionRegexMatchesBasicConditions() {
        val r = Regex(Patterns.OPERATOR_CONDITION_REGEX)
        listOf(">=1.2.3", "<1.0.0", "~1.2", "^1.x", "=1.2.*", "> 1.0.0", ">=v1.2.3-alpha+b").forEach {
            assertNotNull(r.matchEntire(it), it)
        }
    }

    @Test
    fun hyphenConditionRegexMatchesRanges() {
        val r = Regex(Patterns.HYPHEN_CONDITION_REGEX)
        assertNotNull(r.matchEntire("1.2.3 - 2.0.0"))
        assertNotNull(r.matchEntire(" 1.x - 2.* "))
        assertNull(r.matchEntire("1.2.3-2.0.0"))
    }

    @Test
    fun mavenRegexMatchesRanges() {
        val r = Regex(Patterns.MAVEN_RANGE_REGEX)
        listOf("[1.0,2.0]", "(1.0,2.0)", "[1.0,)", "(,2.0]", "[1.0]", "[ 1.0.0 , 2.0.0 )").forEach {
            assertNotNull(r.matchEntire(it), it)
        }
    }
}
