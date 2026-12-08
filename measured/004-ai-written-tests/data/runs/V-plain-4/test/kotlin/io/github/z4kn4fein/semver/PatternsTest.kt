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
    private val only = Regex(Patterns.ONLY_NUMBER_REGEX)
    private val alnum = Regex(Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX)
    private val strict = Regex(Patterns.VERSION_REGEX)
    private val loose = Regex(Patterns.LOOSE_VERSION_REGEX)
    private val maven = Regex(Patterns.MAVEN_VERSION_REGEX)
    private val op = Regex(Patterns.OPERATOR_CONDITION_REGEX)
    private val hyphen = Regex(Patterns.HYPHEN_CONDITION_REGEX)
    private val mavenRange = Regex(Patterns.MAVEN_RANGE_REGEX)

    @ParameterizedTest
    @ValueSource(strings = ["0", "123", "007"])
    fun `only number matches digits`(s: String) {
        assertTrue(only.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "a", "1a", "-1", "1.0", " 1"])
    fun `only number rejects others`(s: String) {
        assertFalse(only.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["a", "A", "0", "-", "a-b", "Z9-"])
    fun `alphanumeric or hyphen matches`(s: String) {
        assertTrue(alnum.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "a.b", "a_b", "a b", "é", "a+b"])
    fun `alphanumeric or hyphen rejects`(s: String) {
        assertFalse(alnum.matches(s))
    }

    @Test
    fun `strict version regex captures groups`() {
        val m = strict.matchEntire("1.2.3-alpha.1+build.5")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.5", m.groupValues[5])
    }

    @Test
    fun `strict version regex leaves optional groups unset`() {
        val m = strict.matchEntire("1.2.3")!!
        assertNull(m.groups[4])
        assertNull(m.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "v1.2.3", "01.2.3", "1.2.3-", "1.2.3+", "1.2.3-01", "1.2.3 "])
    fun `strict version regex rejects`(s: String) {
        assertNull(strict.matchEntire(s))
    }

    @Test
    fun `loose version regex captures groups`() {
        val m = loose.matchEntire("v1.2-rc.1+b")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc.1", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "1.2.3", "v1", "v1.2.3-a+b", "0"])
    fun `loose version regex accepts`(s: String) {
        assertNotNull(loose.matchEntire(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "vv1", "1.2.3.4", "x", "01"])
    fun `loose version regex rejects`(s: String) {
        assertNull(loose.matchEntire(s))
    }

    @Test
    fun `maven version regex has no v prefix`() {
        assertNotNull(maven.matchEntire("1.2"))
        assertNull(maven.matchEntire("v1.2"))
    }

    @Test
    fun `operator condition regex captures operator and version`() {
        val m = op.matchEntire(">=1.2.3")!!
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("2", m.groupValues[3])
        assertEquals("3", m.groupValues[4])
        val m2 = op.matchEntire("~> v1.x")!!
        assertEquals("~>", m2.groupValues[1])
        assertEquals("1", m2.groupValues[2])
        assertEquals("x", m2.groupValues[3])
    }

    @ParameterizedTest
    @ValueSource(strings = ["=1.0.0", "!=1.0.0", "<1", "<=1.2", "=<1", ">1.*", ">=1.2.X", "=>1", "^1.2.3", "~1.2.3", "~>1.2"])
    fun `operator condition regex accepts operators`(s: String) {
        assertNotNull(op.matchEntire(s))
    }

    @Test
    fun `hyphen condition regex captures both sides`() {
        val m = hyphen.matchEntire(" 1.2.3 - 2.0.0 ")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertEquals("2", m.groupValues[6])
        assertEquals("0", m.groupValues[7])
        assertEquals("0", m.groupValues[8])
        assertNotNull(hyphen.matchEntire("v1.x - v2.*"))
        assertNull(hyphen.matchEntire("1.2.3-2.0.0"))
    }

    @Test
    fun `maven range regex matches typical ranges`() {
        for (s in listOf("[1.0,2.0]", "(1.0,2.0)", "[1.0,)", "(,2.0]", "[1.0]", "1.0")) {
            assertNotNull(mavenRange.matchEntire(s), s)
        }
        val m = mavenRange.matchEntire("[1.2.3, 2.0.0)")!!
        assertEquals("[", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals(",", m.groupValues[7])
        assertEquals(")", m.groupValues[m.groupValues.size - 1])
    }
}
