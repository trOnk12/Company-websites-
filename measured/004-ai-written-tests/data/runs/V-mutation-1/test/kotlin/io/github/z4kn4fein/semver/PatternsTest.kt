package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class PatternsTest {
    private val only = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()
    private val strict = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()
    private val op = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
    private val hyphen = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
    private val maven = Patterns.MAVEN_RANGE_REGEX.toRegex()
    private val mavenVersion = Patterns.MAVEN_VERSION_REGEX.toRegex()

    @Test
    fun onlyNumber() {
        assertTrue(only.matches("0"))
        assertTrue(only.matches("0123"))
        assertTrue(only.matches("99"))
        assertFalse(only.matches(""))
        assertFalse(only.matches("1a"))
        assertFalse(only.matches("a1"))
        assertFalse(only.matches("-1"))
        assertFalse(only.matches("1.2"))
        assertFalse(only.matches("1\n"))
    }

    @Test
    fun onlyAlphanumericOrHyphen() {
        assertTrue(alnum.matches("abc"))
        assertTrue(alnum.matches("A-z-0-9"))
        assertTrue(alnum.matches("-"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a_b"))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a b"))
        assertFalse(alnum.matches("a+b"))
    }

    @Test
    fun strictVersionGroups() {
        val m = strict.matchEntire("1.22.333-alpha.1+build.5")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("22", m.groupValues[2])
        assertEquals("333", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.5", m.groupValues[5])
        val plain = strict.matchEntire("0.0.0")
        assertNotNull(plain)
        assertNull(plain.groups[4])
        assertNull(plain.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2.3", "0.0.0", "1.2.3-a", "1.2.3+b", "1.2.3-a+b", "1.2.3-0", "1.2.3-0.0", "1.2.3-a-b.c-d", "1.2.3-1a"])
    fun strictMatches(text: String) {
        assertTrue(strict.matches(text), text)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2", "01.2.3", "1.2.3-01", "1.2.3-", "1.2.3+", "v1.2.3", "1.2.3.4", "1.2.3-a_b", "1.2.3 ", "1.2.3\n", "1.2.3-a..b"])
    fun strictRejects(text: String) {
        assertFalse(strict.matches(text), text)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "1.2.3", "v1", "v1.2", "v1.2.3", "1-a", "1.2-a+b", "v1+b", "0", "1.2.3-a.b+c.d"])
    fun looseMatches(text: String) {
        assertTrue(loose.matches(text), text)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "01", "1.", "1.2.3.4", "V1", "1-", "1+", "1-01", "1.2.3\n", " 1", "vv1"])
    fun looseRejects(text: String) {
        assertFalse(loose.matches(text), text)
    }

    @Test
    fun looseGroups() {
        val m = loose.matchEntire("v1.2-a+b")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("a", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
    }

    @Test
    fun operatorCondition() {
        val m = op.matchEntire(">=v1.2.x")
        assertNotNull(m)
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("2", m.groupValues[3])
        assertEquals("x", m.groupValues[4])
        for (o in listOf("=", "!=", "<", "<=", "=<", ">", ">=", "=>", "^", "~>", "~")) {
            val r = op.matchEntire("$o 1.2.3")
            assertNotNull(r, o)
            assertEquals(o, r.groupValues[1])
        }
        assertNotNull(op.matchEntire("1.2.3"))
        assertEquals("", op.matchEntire("1.2.3")!!.groupValues[1])
        assertNotNull(op.matchEntire(">=1.*.*"))
        assertNotNull(op.matchEntire(">=1.X"))
        assertNotNull(op.matchEntire("~1.2.3-a.b+c"))
        assertEquals("a.b", op.matchEntire("~1.2.3-a.b+c")!!.groupValues[5])
        assertEquals("c", op.matchEntire("~1.2.3-a.b+c")!!.groupValues[6])
        assertNull(op.matchEntire(">=a"))
        assertNull(op.matchEntire(">=01.2.3"))
    }

    @Test
    fun hyphenCondition() {
        val m = hyphen.matchEntire(" v1.2.3 - 2.x ")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertNotNull(hyphen.matchEntire("1.2.* - 2.0.0"))
        assertNotNull(hyphen.matchEntire("1 - 2"))
        assertNull(hyphen.matchEntire("1.2.3-2.0.0"))
        assertNull(hyphen.matchEntire("1.2.3"))
    }

    @Test
    fun mavenVersion() {
        assertTrue(mavenVersion.matches("1.2.3-a+b"))
        assertTrue(mavenVersion.matches("1"))
        assertFalse(mavenVersion.matches("v1"))
        assertFalse(mavenVersion.matches(""))
    }

    @Test
    fun mavenRange() {
        val m = maven.matchEntire("[1.2.3, 2.0.0)")
        assertNotNull(m)
        assertEquals("[", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals(",", m.groupValues[7])
        assertEquals("2", m.groupValues[8])
        assertEquals(")", m.groupValues[13])
        assertNotNull(maven.matchEntire("(,1.0]"))
        assertNotNull(maven.matchEntire("[1.0,)"))
        assertNotNull(maven.matchEntire("[1.0]"))
        assertNotNull(maven.matchEntire("1.0"))
        assertNull(maven.matchEntire("[1.0;2.0]"))
        assertNull(maven.matchEntire("{1.0}"))
    }
}
