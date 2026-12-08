package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternsTest {
    private val version = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()
    private val number = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()
    private val operator = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
    private val hyphen = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
    private val maven = Patterns.MAVEN_RANGE_REGEX.toRegex()

    @Test
    fun `only number`() {
        assertTrue(number.matches("0123"))
        assertFalse(number.matches(""))
        assertFalse(number.matches("12a"))
        assertFalse(number.matches("-1"))
    }

    @Test
    fun `only alphanumeric or hyphen`() {
        assertTrue(alnum.matches("abc-XYZ-019"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a_b"))
    }

    @Test
    fun `version regex groups`() {
        val m = version.matchEntire("1.2.3-alpha.1+build.2")!!
        assertEquals(listOf("1", "2", "3", "alpha.1", "build.2"), m.groupValues.drop(1))
        val plain = version.matchEntire("1.2.3")!!
        assertNull(plain.groups[4])
        assertNull(plain.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2", "v1.2.3", "01.2.3", "1.2.3-", "1.2.3-01", "1.2.3\n"])
    fun `version regex rejects`(s: String) {
        assertFalse(version.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2.3-0", "1.2.3-0a", "1.2.3-a0", "1.2.3-1.2", "1.2.3-0.0.0", "1.2.3-x-.-y"])
    fun `version regex accepts pre-release forms`(s: String) {
        assertTrue(version.matches(s))
    }

    @Test
    fun `loose regex groups`() {
        val m = loose.matchEntire("v1.2-rc+b")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
        assertTrue(loose.matches("1"))
        assertFalse(loose.matches("vv1"))
        assertFalse(loose.matches("1.2.3.4"))
    }

    @Test
    fun `operator condition`() {
        val m = operator.matchEntire(">=1.2.x")!!
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("2", m.groupValues[3])
        assertEquals("x", m.groupValues[4])
        assertTrue(operator.matches("^ v1.2.3-a+b"))
        assertTrue(operator.matches("~>1"))
        assertTrue(operator.matches("=*"))
        assertFalse(operator.matches(">=abc"))
    }

    @Test
    fun `hyphen condition`() {
        val m = hyphen.matchEntire(" 1.2.* - v2.0.0 ")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("*", m.groupValues[3])
        assertTrue(hyphen.matches("1.0.0 - 2.0.0"))
        assertFalse(hyphen.matches("1.0.0-2.0.0"))
    }

    @Test
    fun `maven range`() {
        val m = maven.matchEntire("[1.2.3, 2.0.0)")!!
        assertEquals("[", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals(",", m.groupValues[m.groupValues.indexOf(",")])
        assertTrue(m.groupValues.contains(")"))
        assertTrue(maven.matches("(,1.0]"))
        assertTrue(maven.matches("[1.0]"))
        assertFalse(maven.matches("[1.0; 2.0]"))
    }
}
