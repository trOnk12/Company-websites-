package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternsTest {
    private val version = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()
    private val number = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()

    @Test
    fun versionRegexGroups() {
        val m = assertNotNull(version.matchEntire("1.22.333-alpha.1+build.5"))
        assertEquals("1", m.groups[1]?.value)
        assertEquals("22", m.groups[2]?.value)
        assertEquals("333", m.groups[3]?.value)
        assertEquals("alpha.1", m.groups[4]?.value)
        assertEquals("build.5", m.groups[5]?.value)
    }

    @Test
    fun versionRegexOptionalGroupsAreNull() {
        val m = assertNotNull(version.matchEntire("1.2.3"))
        assertNull(m.groups[4])
        assertNull(m.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2", "v1.2.3", "01.2.3", "1.2.3-", "1.2.3-01", "1.2.3+", "1.2.3\n", "1.2.3-a..b"])
    fun versionRegexRejects(s: String) {
        assertNull(version.matchEntire(s))
        assertFalse(version.containsMatchIn(s) && s == "1.2")
    }

    @Test
    fun looseRegexAcceptsPartialAndPrefix() {
        assertNotNull(loose.matchEntire("1"))
        assertNotNull(loose.matchEntire("1.2"))
        assertNotNull(loose.matchEntire("v1.2.3"))
        val m = assertNotNull(loose.matchEntire("v1.2-rc+b"))
        assertEquals("1", m.groups[1]?.value)
        assertEquals("2", m.groups[2]?.value)
        assertNull(m.groups[3])
        assertEquals("rc", m.groups[4]?.value)
        assertEquals("b", m.groups[5]?.value)
    }

    @Test
    fun looseRegexRejects() {
        assertNull(loose.matchEntire(""))
        assertNull(loose.matchEntire("v"))
        assertNull(loose.matchEntire("1.2.3.4"))
        assertNull(loose.matchEntire("V1.2.3"))
        assertNull(loose.matchEntire("01"))
    }

    @Test
    fun onlyNumber() {
        assertTrue(number.matches("0123"))
        assertTrue(number.matches("7"))
        assertFalse(number.matches(""))
        assertFalse(number.matches("1a"))
        assertFalse(number.matches("-1"))
    }

    @Test
    fun onlyAlphanumericOrHyphen() {
        assertTrue(alnum.matches("abc-XYZ-019"))
        assertTrue(alnum.matches("-"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a_b"))
        assertFalse(alnum.matches("a b"))
    }

    @Test
    fun mavenVersionRegexMatchesLooseCore() {
        val r = Patterns.MAVEN_VERSION_REGEX.toRegex()
        assertTrue(r.matches("1.2.3-a+b"))
        assertTrue(r.matches("1"))
        assertFalse(r.matches("v1"))
    }

    @Test
    fun operatorConditionRegexMatchesOperatorAndVersion() {
        val r = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
        val m = assertNotNull(r.matchEntire(">=1.2.3"))
        assertEquals(">=", m.groups[1]?.value)
        assertEquals("1", m.groups[2]?.value)
        assertTrue(r.matches("~>1.x"))
        assertTrue(r.matches("^ v1.2.*"))
    }

    @Test
    fun hyphenConditionRegex() {
        val r = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
        assertTrue(r.matches("1.2.3 - 2.0.0"))
        assertTrue(r.matches(" 1.x - 2.* "))
        assertFalse(r.matches("1.2.3-2.0.0 x"))
    }

    @Test
    fun mavenRangeRegex() {
        val r = Patterns.MAVEN_RANGE_REGEX.toRegex()
        assertTrue(r.matches("[1.0.0, 2.0.0)"))
        assertTrue(r.matches("(,2.0.0]"))
        assertTrue(r.matches("[1.0.0,)"))
    }
}
