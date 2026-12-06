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
    private val strict = Regex(Patterns.VERSION_REGEX)
    private val loose = Regex(Patterns.LOOSE_VERSION_REGEX)
    private val onlyNumber = Regex(Patterns.ONLY_NUMBER_REGEX)
    private val alnum = Regex(Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX)

    @Test
    fun strictCapturesGroups() {
        val m = strict.matchEntire("1.22.333-alpha.1+build.7")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("22", m.groupValues[2])
        assertEquals("333", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.7", m.groupValues[5])
    }

    @Test
    fun strictOptionalGroupsAreNull() {
        val m = strict.matchEntire("1.2.3")!!
        assertNull(m.groups[4])
        assertNull(m.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2", "v1.2.3", "1.2.3-", "01.2.3", "1.2.3-01", "1.2.3+", "1.2.3 "])
    fun strictNoMatch(s: String) {
        assertFalse(strict.matches(s))
    }

    @Test
    fun looseCapturesGroups() {
        val m = loose.matchEntire("v1.2-rc.1+b")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc.1", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "1.2.3", "v1", "v1.2.3-a+b", "0"])
    fun looseMatches(s: String) {
        assertTrue(loose.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "1.2.3.4", "01", "1.", "vv1", "V1"])
    fun looseNoMatch(s: String) {
        assertFalse(loose.matches(s))
    }

    @Test
    fun onlyNumberPattern() {
        assertTrue(onlyNumber.matches("0123"))
        assertFalse(onlyNumber.matches(""))
        assertFalse(onlyNumber.matches("12a"))
        assertFalse(onlyNumber.matches("-1"))
    }

    @Test
    fun alphanumericOrHyphenPattern() {
        assertTrue(alnum.matches("a-Z-09"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a_b"))
    }

    @Test
    fun mavenPatternMatchesLooseVersion() {
        assertNotNull(Regex("^" + Patterns.MAVEN_VERSION_REGEX + "$").matchEntire("1.2.3-a+b"))
    }
}
