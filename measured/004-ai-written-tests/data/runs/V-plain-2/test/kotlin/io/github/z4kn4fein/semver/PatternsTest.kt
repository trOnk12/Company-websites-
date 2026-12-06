package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternsTest {
    private val version = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()
    private val onlyNumber = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()
    private val operator = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
    private val hyphen = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
    private val maven = Patterns.MAVEN_RANGE_REGEX.toRegex()
    private val mavenVersion = Patterns.MAVEN_VERSION_REGEX.toRegex()

    @Test
    fun `version regex captures the five groups`() {
        val m = assertNotNull(version.matchEntire("1.22.333-alpha.1+build.5"))
        assertEquals("1", m.groupValues[1])
        assertEquals("22", m.groupValues[2])
        assertEquals("333", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.5", m.groupValues[5])
    }

    @Test
    fun `version regex leaves optional groups unmatched`() {
        val m = assertNotNull(version.matchEntire("1.2.3"))
        assertNull(m.groups[4])
        assertNull(m.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["0.0.0", "1.2.3", "1.2.3-a", "1.2.3+b", "1.2.3-a+b", "1.2.3-0", "1.2.3-0a", "1.2.3-a.b.c"])
    fun `version regex accepts`(s: String) {
        assertTrue(version.matches(s), s)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "1", "1.2", "v1.2.3", "01.2.3", "1.2.3-01", "1.2.3-", "1.2.3+", "1.2.3-a..b", "1.2.3 ", "1.2.3\n", "x.y.z"])
    fun `version regex rejects`(s: String) {
        assertFalse(version.matches(s), s)
    }

    @Test
    fun `loose regex captures optional parts`() {
        val m = assertNotNull(loose.matchEntire("v1.2-rc.1+b"))
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc.1", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "v1", "1.2", "v1.2", "1.2.3", "v1.2.3", "1-a", "v1.2.3-a+b"])
    fun `loose regex accepts`(s: String) {
        assertTrue(loose.matches(s), s)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "V1", "vv1", "1.", "01", "1.2.3.4", "1.x"])
    fun `loose regex rejects`(s: String) {
        assertFalse(loose.matches(s), s)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "123", "007"])
    fun `only number accepts digits`(s: String) {
        assertTrue(onlyNumber.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "a", "1a", "-1", "1.0", " 1"])
    fun `only number rejects the rest`(s: String) {
        assertFalse(onlyNumber.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["a", "Z", "0", "-", "a-B-9"])
    fun `alphanumeric or hyphen accepts`(s: String) {
        assertTrue(alnum.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "a.b", "a b", "a_b", "a+b", "é"])
    fun `alphanumeric or hyphen rejects`(s: String) {
        assertFalse(alnum.matches(s))
    }

    @Test
    fun `operator condition captures operator and parts`() {
        val m = assertNotNull(operator.matchEntire(">=1.2.3-rc.1+b"))
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("2", m.groupValues[3])
        assertEquals("3", m.groupValues[4])
        assertEquals("rc.1", m.groupValues[5])
        assertEquals("b", m.groupValues[6])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2.3", "=1.2.3", "!=1.2.3", "<1", ">1.2", "<=1.x", "=<1.2.*", ">=v1.2.3", "^1.2.3", "~1.2.3", "~>1.2", "=>1.X", "> 1.2.3", "*", "x"])
    fun `operator condition accepts`(s: String) {
        assertTrue(operator.matches(s), s)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", ">=", ">>1.0.0", "1.2.3.4", "abc", "^"])
    fun `operator condition rejects`(s: String) {
        assertFalse(operator.matches(s), s)
    }

    @Test
    fun `hyphen condition matches a range`() {
        assertTrue(hyphen.matches("1.2.3 - 2.0.0"))
        assertTrue(hyphen.matches(" v1.2 - v2 "))
        assertTrue(hyphen.matches("1.x - 2.*"))
        assertFalse(hyphen.matches("1.2.3-2.0.0"))
        assertFalse(hyphen.matches("1.2.3 -"))
    }

    @Test
    fun `maven range captures brackets and comma`() {
        val m = assertNotNull(maven.matchEntire("[1.2.3, 2.0.0)"))
        assertEquals("[", m.groupValues[1])
        assertEquals(",", m.groupValues[7])
        assertEquals(")", m.groupValues[m.groupValues.size - 1])
    }

    @Test
    fun `maven range accepts open ended forms`() {
        assertTrue(maven.matches("(,1.0.0]"))
        assertTrue(maven.matches("[1.0.0,)"))
        assertTrue(maven.matches("[1.0.0]"))
    }

    @Test
    fun `maven version regex matches loose versions without prefix`() {
        assertTrue(mavenVersion.matches("1"))
        assertTrue(mavenVersion.matches("1.2-alpha+b"))
        assertFalse(mavenVersion.matches("v1.2"))
    }
}
