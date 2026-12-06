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
    private val number = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()
    private val op = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
    private val hyphen = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
    private val maven = Patterns.MAVEN_RANGE_REGEX.toRegex()
    private val mavenVersion = "^${Patterns.MAVEN_VERSION_REGEX}$".toRegex()

    @Test
    fun `only number`() {
        assertTrue(number.matches("0"))
        assertTrue(number.matches("0123"))
        assertTrue(number.matches("9876543210"))
        assertFalse(number.matches(""))
        assertFalse(number.matches("1a"))
        assertFalse(number.matches("-1"))
        assertFalse(number.matches("1.0"))
    }

    @Test
    fun `only alphanumeric or hyphen`() {
        assertTrue(alnum.matches("abc-XYZ-019"))
        assertTrue(alnum.matches("-"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a_b"))
        assertFalse(alnum.matches("a b"))
    }

    @Test
    fun `strict version groups`() {
        val m = assertNotNull(version.matchEntire("1.22.333-rc.1+b.2"))
        assertEquals(listOf("1", "22", "333", "rc.1", "b.2"), m.groupValues.drop(1))
        val plain = assertNotNull(version.matchEntire("1.2.3"))
        assertNull(plain.groups[4])
        assertNull(plain.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2", "v1.2.3", "01.2.3", "1.2.3-", "1.2.3+", "1.2.3\n", "1.2.3-01"])
    fun `strict version rejects`(s: String) {
        assertNull(version.matchEntire(s))
    }

    @Test
    fun `loose version groups`() {
        val m = assertNotNull(loose.matchEntire("v1.2-rc+b"))
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
        assertNotNull(loose.matchEntire("1"))
        assertNotNull(loose.matchEntire("v1"))
        assertNull(loose.matchEntire("vv1"))
        assertNull(loose.matchEntire("1.2.3.4"))
    }

    @Test
    fun `operator condition`() {
        for (o in listOf("=", "!=", "<", "<=", "=<", ">", ">=", "=>", "^", "~>", "~")) {
            assertNotNull(op.find("${o}1.2.3"), o)
            assertNotNull(op.find("$o 1.2.3"), o)
            assertNotNull(op.find("${o}v1.2.3"), o)
        }
        val m = assertNotNull(op.matchEntire(">=1.2.x"))
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("2", m.groupValues[3])
        assertEquals("x", m.groupValues[4])
        val full = assertNotNull(op.matchEntire("^1.2.3-rc.1+b"))
        assertEquals("rc.1", full.groupValues[5])
        assertEquals("b", full.groupValues[6])
        for (w in listOf("1.x", "1.*", "1.X.*", "*")) assertNotNull(op.matchEntire("=$w"), w)
    }

    @Test
    fun `hyphen condition`() {
        val m = assertNotNull(hyphen.matchEntire("1.2.3 - 2.0.0"))
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertNotNull(hyphen.matchEntire(" v1.2.* - v2 "))
        assertNull(hyphen.matchEntire("1.2.3-2.0.0"))
        assertNull(hyphen.matchEntire("1.2.3"))
    }

    @Test
    fun `maven version`() {
        assertNotNull(mavenVersion.matchEntire("1.2.3"))
        assertNotNull(mavenVersion.matchEntire("1.2-rc+b"))
        assertNull(mavenVersion.matchEntire("v1.2"))
    }

    @Test
    fun `maven range`() {
        val m = assertNotNull(maven.matchEntire("[1.2.3, 2.0.0)"))
        assertEquals("[", m.groupValues[1])
        assertEquals(")", m.groupValues.last())
        assertTrue(m.groupValues.contains(","))
        assertNotNull(maven.matchEntire("(,1.0]"))
        assertNotNull(maven.matchEntire("[1.0]"))
        assertNotNull(maven.matchEntire("1.0"))
    }
}
