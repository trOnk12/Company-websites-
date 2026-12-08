package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PatternsTest {
    private val strict = Regex(Patterns.VERSION_REGEX)
    private val loose = Regex(Patterns.LOOSE_VERSION_REGEX)
    private val number = Regex(Patterns.ONLY_NUMBER_REGEX)
    private val alnum = Regex(Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX)
    private val maven = Regex(Patterns.MAVEN_RANGE_REGEX)

    @Test
    fun strictCapturesGroups() {
        val m = strict.matchEntire("1.2.3-alpha.1+b.2")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("b.2", m.groupValues[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["0.0.0", "10.20.30", "1.0.0-0", "1.0.0-x.7.z.92", "1.0.0-0A.is.legal", "1.0.0+20130313144700", "1.0.0--"])
    fun strictMatches(input: String) {
        assertTrue(strict.matches(input), input)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "v1.2.3", "1.2.3-", "1.2.3-01", "00.1.2", "1.2.3\n", "1.2.3-a.\n"])
    fun strictDoesNotMatch(input: String) {
        assertFalse(strict.matches(input), input)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "1.2.3", "v1", "v1.2.3-a+b", "0.0"])
    fun looseMatches(input: String) {
        assertTrue(loose.matches(input), input)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "vv1", "V1", "1.2.3.4", "1.", ".1", "01"])
    fun looseDoesNotMatch(input: String) {
        assertFalse(loose.matches(input), input)
    }

    @Test
    fun looseCapturesMissingParts() {
        val m = loose.matchEntire("v1")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("", m.groupValues[2])
        assertEquals("", m.groupValues[3])
    }

    @Test
    fun onlyNumber() {
        assertTrue(number.matches("0123"))
        assertFalse(number.matches(""))
        assertFalse(number.matches("12a"))
        assertFalse(number.matches("-1"))
    }

    @Test
    fun onlyAlphanumericOrHyphen() {
        assertTrue(alnum.matches("a-Z-09"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a_b"))
        assertFalse(alnum.matches("a.b"))
    }

    @Test
    fun operatorConditionRegex() {
        val r = Regex(Patterns.OPERATOR_CONDITION_REGEX)
        assertTrue(r.matches(">=1.2.3"))
        assertTrue(r.matches("~> v1.2.x"))
        assertTrue(r.matches("^1.*"))
        assertFalse(r.matches("1.2.3 foo"))
    }

    @Test
    fun hyphenConditionRegex() {
        val r = Regex(Patterns.HYPHEN_CONDITION_REGEX)
        assertTrue(r.matches("1.2.3 - 2.0.0"))
        assertTrue(r.matches(" 1.x - v2.1 "))
        assertFalse(r.matches("1.2.3-2.0.0"))
    }

    @Test
    fun mavenRangeRegex() {
        assertTrue(maven.matches("[1.0.0,2.0.0)"))
        assertTrue(maven.matches("(1.0,)"))
        assertTrue(maven.matches("(,2.0]"))
        assertTrue(maven.matches("1.0.0"))
        assertTrue(Regex(Patterns.MAVEN_VERSION_REGEX).matches("1.2-a+b"))
    }
}
