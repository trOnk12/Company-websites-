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
    private val onlyNumber = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val onlyAlnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()

    @ParameterizedTest
    @ValueSource(strings = ["0", "1", "123", "007", "9876543210"])
    fun `only number matches digits`(s: String) {
        assertTrue(onlyNumber.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "a", "1a", "a1", "1.2", "-1", " 1", "1 ", "1\n"])
    fun `only number rejects others`(s: String) {
        assertFalse(onlyNumber.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["a", "Z", "0", "-", "a-b-1", "ABC123xyz-"])
    fun `alphanumeric or hyphen matches`(s: String) {
        assertTrue(onlyAlnum.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "a.b", "a_b", "a b", "a+b", "é", "a\n"])
    fun `alphanumeric or hyphen rejects`(s: String) {
        assertFalse(onlyAlnum.matches(s))
    }

    @Test
    fun `version regex captures the five groups`() {
        val m = version.matchEntire("1.2.3-alpha.1+build.5")
        assertNotNull(m)
        assertEquals(listOf("1.2.3-alpha.1+build.5", "1", "2", "3", "alpha.1", "build.5"), m.groupValues)
    }

    @Test
    fun `version regex leaves missing groups empty`() {
        val m = version.matchEntire("1.2.3")
        assertNotNull(m)
        assertNull(m.groups[4])
        assertNull(m.groups[5])
        val p = version.matchEntire("1.2.3-a")
        assertNotNull(p)
        assertEquals("a", p.groups[4]?.value)
        assertNull(p.groups[5])
        val b = version.matchEntire("1.2.3+a")
        assertNotNull(b)
        assertNull(b.groups[4])
        assertEquals("a", b.groups[5]?.value)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "v1.2.3", "1.2.3.4", "1.2.3\n", "1.2.x", "01.2.3", "1.2.3-", "v1.2.3"])
    fun `version regex rejects`(s: String) {
        assertNull(version.matchEntire(s))
    }

    @Test
    fun `version regex is anchored`() {
        assertTrue(version.containsMatchIn("1.2.3"))
        assertFalse(version.containsMatchIn("x1.2.3"))
        assertFalse(version.containsMatchIn("1.2.3x!"))
    }

    @Test
    fun `loose regex captures optional parts`() {
        val m = loose.matchEntire("v1.2-rc.1+b")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc.1", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
        val only = loose.matchEntire("7")
        assertNotNull(only)
        assertEquals("7", only.groupValues[1])
        assertEquals("", only.groupValues[2])
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "V1", "vv1", "1.2.3.4", "01", "1.", "x.y"])
    fun `loose regex rejects`(s: String) {
        assertNull(loose.matchEntire(s))
    }

    @ParameterizedTest
    @ValueSource(strings = [">=1.2.3", "<1.2", "^1", "~>1.2.x", "=v1.2.3-rc.1+b", "!= 1.*", ">= 1.2.3", "~1"])
    fun `operator condition regex matches a condition`(s: String) {
        assertTrue(Regex(Patterns.OPERATOR_CONDITION_REGEX).matches(s))
    }

    @Test
    fun `operator condition regex captures operator and parts`() {
        val m = Regex(Patterns.OPERATOR_CONDITION_REGEX).matchEntire(">= v1.2.x")
        assertNotNull(m)
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("2", m.groupValues[3])
        assertEquals("x", m.groupValues[4])
    }

    @Test
    fun `hyphen condition regex matches ranges`() {
        val r = Regex(Patterns.HYPHEN_CONDITION_REGEX)
        val m = r.matchEntire("1.2.3 - 2.0.0")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertNotNull(r.matchEntire(" v1.x - v2.*.* "))
    }

    @Test
    fun `maven regex matches range syntax`() {
        val r = Regex(Patterns.MAVEN_RANGE_REGEX)
        assertNotNull(r.matchEntire("[1.0.0,2.0.0)"))
        assertNotNull(r.matchEntire("(1.0, 2.0]"))
        assertNotNull(r.matchEntire("[1.0.0]"))
        val m = r.matchEntire("[1.2.3, 2.0.0)")
        assertNotNull(m)
        assertEquals("[", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("2", m.groupValues[3])
        assertEquals("3", m.groupValues[4])
        assertEquals(")", m.groupValues.last())
    }

    @Test
    fun `maven version regex allows partial versions`() {
        val r = Patterns.MAVEN_VERSION_REGEX.toRegex()
        assertTrue(r.matches("1"))
        assertTrue(r.matches("1.2"))
        assertTrue(r.matches("1.2.3-a+b"))
        assertFalse(r.matches("v1"))
        assertFalse(r.matches(""))
    }
}
