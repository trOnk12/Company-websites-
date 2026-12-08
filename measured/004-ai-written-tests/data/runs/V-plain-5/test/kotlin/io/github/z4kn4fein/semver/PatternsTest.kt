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
    private val alnumHyphen = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()

    @Test
    fun `version regex captures groups`() {
        val m = version.matchEntire("1.22.333-alpha.1+build.5")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("22", m.groupValues[2])
        assertEquals("333", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.5", m.groupValues[5])
    }

    @Test
    fun `version regex leaves optional groups null`() {
        val m = version.matchEntire("1.2.3")
        assertNotNull(m)
        assertNull(m.groups[4])
        assertNull(m.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2.3", "0.0.0", "1.2.3-a", "1.2.3+b", "1.2.3-0A", "1.2.3-a-b+c-d", "1.2.3-1.2.3"])
    fun `version regex matches`(s: String) {
        assertTrue(version.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2", "01.2.3", "1.2.3-01", "1.2.3-", "v1.2.3", "1.2.3\n", "1.2.3-a..b", "1.2.3+"])
    fun `version regex rejects`(s: String) {
        assertFalse(version.matches(s))
    }

    @Test
    fun `loose regex captures optional parts`() {
        val m = loose.matchEntire("v1.2-rc+b")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "v1", "1.2", "v1.2", "1.2.3", "v1.2.3", "1-a", "1+b"])
    fun `loose regex matches`(s: String) {
        assertTrue(loose.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "V1", "1.2.3.4", "1.x", "01", "vv1"])
    fun `loose regex rejects`(s: String) {
        assertFalse(loose.matches(s))
    }

    @Test
    fun `only number regex`() {
        assertTrue(onlyNumber.matches("0"))
        assertTrue(onlyNumber.matches("0123"))
        assertFalse(onlyNumber.matches(""))
        assertFalse(onlyNumber.matches("12a"))
        assertFalse(onlyNumber.matches("-1"))
    }

    @Test
    fun `only alphanumeric or hyphen regex`() {
        assertTrue(alnumHyphen.matches("abc-XYZ-019"))
        assertTrue(alnumHyphen.matches("-"))
        assertFalse(alnumHyphen.matches(""))
        assertFalse(alnumHyphen.matches("a.b"))
        assertFalse(alnumHyphen.matches("a_b"))
        assertFalse(alnumHyphen.matches("a b"))
    }

    @Test
    fun `operator condition regex matches operators and x ranges`() {
        val r = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
        assertTrue(r.matches(">=1.2.3"))
        assertTrue(r.matches("~> 1.2.x"))
        assertTrue(r.matches("^v1.*"))
        assertTrue(r.matches("<=1.2.3-alpha+b"))
        assertEquals(">=", r.matchEntire(">=1.2.3")!!.groupValues[1])
        assertFalse(r.matches("1.2.3 foo"))
    }

    @Test
    fun `hyphen condition regex`() {
        val r = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
        assertTrue(r.matches("1.2.3 - 2.0.0"))
        assertTrue(r.matches(" 1.x - v2 "))
        assertFalse(r.matches("1.2.3-2.0.0 "))
    }

    @Test
    fun `maven range regex`() {
        val r = Patterns.MAVEN_RANGE_REGEX.toRegex()
        assertTrue(r.matches("[1.0,2.0)"))
        assertTrue(r.matches("(1.2.3, 2.0.0]"))
        assertTrue(r.matches("[1.0]"))
        assertTrue(r.matches("(,2.0)"))
        assertTrue(Patterns.MAVEN_VERSION_REGEX.toRegex().matches("1.2.3-a+b"))
    }
}
