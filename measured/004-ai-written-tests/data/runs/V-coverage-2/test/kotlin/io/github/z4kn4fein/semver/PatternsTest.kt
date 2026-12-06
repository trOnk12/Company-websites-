package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternsTest {
    @Test
    fun onlyNumber() {
        val r = Patterns.ONLY_NUMBER_REGEX.toRegex()
        assertTrue("0123".matches(r))
        assertFalse("12a".matches(r))
        assertFalse("".matches(r))
    }

    @Test
    fun alphanumericOrHyphen() {
        val r = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()
        assertTrue("a-Z0-".matches(r))
        assertFalse("a.b".matches(r))
        assertFalse("".matches(r))
    }

    @Test
    fun versionRegexGroups() {
        val m = assertNotNull(Patterns.VERSION_REGEX.toRegex().matchEntire("1.2.3-a.b+c.d"))
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertEquals("a.b", m.groupValues[4])
        assertEquals("c.d", m.groupValues[5])
        assertNull(Patterns.VERSION_REGEX.toRegex().matchEntire("1.2"))
        assertNull(Patterns.VERSION_REGEX.toRegex().matchEntire("1.2.3\n"))
    }

    @Test
    fun looseVersionRegex() {
        val r = Patterns.LOOSE_VERSION_REGEX.toRegex()
        assertNotNull(r.matchEntire("v1"))
        assertNotNull(r.matchEntire("1.2"))
        assertNull(r.matchEntire("v"))
        assertNull(r.matchEntire("1.2.3.4"))
    }

    @Test
    fun operatorCondition() {
        val r = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
        val m = assertNotNull(r.matchEntire(">=v1.2.x"))
        assertEquals(">=", m.groupValues[1])
        assertNotNull(r.matchEntire("~1.2.3-beta+b"))
        assertNotNull(r.matchEntire("^ 1.*"))
    }

    @Test
    fun hyphenCondition() {
        val r = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
        assertNotNull(r.matchEntire(" 1.2.* - 2.0.0 "))
        assertNull(r.matchEntire("1.2.3"))
    }

    @Test
    fun mavenRegexes() {
        assertNotNull(Patterns.MAVEN_VERSION_REGEX.toRegex().matchEntire("1.2.3-a+b"))
        val r = Patterns.MAVEN_RANGE_REGEX.toRegex()
        val m = assertNotNull(r.matchEntire("[1.2.3, 2.0.0)"))
        assertEquals("[", m.groupValues[1])
        assertNotNull(r.matchEntire("(,1.0]"))
        assertNotNull(r.matchEntire("1.0"))
    }
}
