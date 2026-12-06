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

    @Test
    fun `strict regex captures the groups`() {
        val m = strict.matchEntire("1.2.3-alpha.1+build.2")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.2", m.groupValues[5])
    }

    @Test
    fun `strict regex leaves optional groups empty`() {
        val m = strict.matchEntire("1.2.3")!!
        assertNull(m.groups[4])
        assertNull(m.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2.3", "1.2.3-a", "1.2.3+b", "0.0.0", "1.0.0-0A.is.legal", "1.0.0-x-y-z.--"])
    fun `strict regex matches`(s: String) {
        assertTrue(strict.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "v1.2.3", "01.2.3", "1.2.3-01", "1.2.3-", "1.2.3+", "1.2.3\n", "1.2.3-a..b"])
    fun `strict regex does not match`(s: String) {
        assertFalse(strict.matches(s))
    }

    @Test
    fun `loose regex captures optional minor and patch`() {
        val m = loose.matchEntire("v1-a+b")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("a", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "1.2.3", "v1", "v1.2", "v1.2.3", "1.2-a", "1.2.3-a+b"])
    fun `loose regex matches`(s: String) {
        assertTrue(loose.matches(s))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "vv1", "V1", "1.2.3.4", "01", "1.x", "1.2.3-", "1.2.3-01"])
    fun `loose regex does not match`(s: String) {
        assertFalse(loose.matches(s))
    }

    @Test
    fun `only number regex`() {
        val r = Regex(Patterns.ONLY_NUMBER_REGEX)
        assertTrue(r.matches("0"))
        assertTrue(r.matches("0123"))
        assertFalse(r.matches(""))
        assertFalse(r.matches("1a"))
        assertFalse(r.matches("-1"))
    }

    @Test
    fun `only alphanumeric or hyphen regex`() {
        val r = Regex(Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX)
        assertTrue(r.matches("abc-XYZ-019"))
        assertTrue(r.matches("-"))
        assertFalse(r.matches(""))
        assertFalse(r.matches("a.b"))
        assertFalse(r.matches("a_b"))
        assertFalse(r.matches("a b"))
    }

    @Test
    fun `operator condition regex captures operator and version`() {
        val r = Regex(Patterns.OPERATOR_CONDITION_REGEX)
        for (op in listOf(">=", "<=", ">", "<", "=", "!=", "^", "~", "~>")) {
            val m = r.matchEntire("${op}1.2.3")
            assertNotNull(m, op)
            assertEquals(op, m.groupValues[1])
        }
        val m = r.matchEntire(">= v1.2.x")!!
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("2", m.groupValues[3])
        assertEquals("x", m.groupValues[4])
    }

    @Test
    fun `hyphen condition regex matches ranges`() {
        val r = Regex(Patterns.HYPHEN_CONDITION_REGEX)
        assertTrue(r.matches("1.2.3 - 2.0.0"))
        assertTrue(r.matches(" 1.2.* - v2 "))
        assertFalse(r.matches("1.2.3-2.0.0 x"))
    }

    @Test
    fun `maven version regex matches loose versions`() {
        val r = Regex(Patterns.MAVEN_VERSION_REGEX)
        assertTrue(r.matches("1.2.3-a+b"))
        assertTrue(r.matches("1.2"))
        assertFalse(r.matches("v1"))
    }

    @Test
    fun `maven range regex matches bracket ranges`() {
        val r = Regex(Patterns.MAVEN_RANGE_REGEX)
        val m = r.matchEntire("[1.2.3, 2.0.0)")!!
        assertEquals("[", m.groupValues[1])
        assertTrue(m.groupValues.contains(","))
        assertEquals(")", m.groupValues.last())
    }
}
