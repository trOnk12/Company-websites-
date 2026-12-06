package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternsTest {
    private val strict = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()
    private val onlyNumber = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()

    @Test
    fun onlyNumber() {
        assertTrue(onlyNumber.matches("0123456789"))
        assertFalse(onlyNumber.matches(""))
        assertFalse(onlyNumber.matches("12a"))
        assertFalse(onlyNumber.matches("-1"))
        assertFalse(onlyNumber.matches("1.2"))
    }

    @Test
    fun onlyAlphanumericOrHyphen() {
        assertTrue(alnum.matches("abcXYZ019-"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a_b"))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a b"))
        assertFalse(alnum.matches("a+b"))
    }

    @Test
    fun strictGroups() {
        val m = strict.matchEntire("1.22.333-alpha.1+build.5")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("22", m.groupValues[2])
        assertEquals("333", m.groupValues[3])
        assertEquals("alpha.1", m.groups[4]?.value)
        assertEquals("build.5", m.groups[5]?.value)
        val plain = strict.matchEntire("0.0.0")
        assertNotNull(plain)
        assertNull(plain.groups[4])
        assertNull(plain.groups[5])
        assertNull(strict.matchEntire("1.2.3+b")!!.groups[4])
        assertEquals("b", strict.matchEntire("1.2.3+b")!!.groups[5]?.value)
        assertEquals("a", strict.matchEntire("1.2.3-a")!!.groups[4]?.value)
        assertNull(strict.matchEntire("1.2.3-a")!!.groups[5])
    }

    @Test
    fun looseGroups() {
        val m = loose.matchEntire("v1.2-beta+b")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("beta", m.groups[4]?.value)
        assertEquals("b", m.groups[5]?.value)
        assertNotNull(loose.matchEntire("1"))
        assertNotNull(loose.matchEntire("1.2.3"))
        assertNull(loose.matchEntire("1.2.3.4"))
        assertNull(loose.matchEntire("vv1"))
        assertNull(loose.matchEntire("1.2.3\n"))
    }

    @Test
    fun strictRejectsNonStrict() {
        assertNull(strict.matchEntire("1.2.3\n"))
        assertNull(strict.matchEntire("1.2"))
        assertNull(strict.matchEntire("v1.2.3"))
        assertNull(strict.matchEntire("1.2.3-"))
        assertNull(strict.matchEntire("1.2.3-a..b"))
        assertNull(strict.matchEntire("1.2.3+a..b"))
        assertNull(strict.matchEntire("01.2.3"))
        assertNotNull(strict.matchEntire("1.2.3-0"))
        assertNotNull(strict.matchEntire("1.2.3-a-b"))
        assertNotNull(strict.matchEntire("1.2.3-1a2"))
        assertNotNull(strict.matchEntire("1.2.3-a.-"))
        assertNotNull(strict.matchEntire("1.2.3+001"))
    }

    @Test
    fun operatorConditionRegex() {
        val r = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
        for (op in listOf("=", "!=", "<", "<=", "=<", ">", ">=", "=>", "^", "~>", "~")) {
            val m = r.matchEntire("${op}1.2.3")
            assertNotNull(m, op)
            assertEquals(op, m.groupValues[1])
            assertEquals("1", m.groupValues[2])
            assertEquals("2", m.groupValues[3])
            assertEquals("3", m.groupValues[4])
        }
        val m = r.matchEntire(">= v1.x-beta.1+b")
        assertNull(m)
        val m2 = r.matchEntire(">= v1.2.3-beta.1+b")!!
        assertEquals(">=", m2.groupValues[1])
        assertEquals("beta.1", m2.groupValues[5])
        assertEquals("b", m2.groupValues[6])
        val x = r.matchEntire("<1.X.*")!!
        assertEquals("X", x.groupValues[3])
        assertEquals("*", x.groupValues[4])
        assertEquals("x", r.matchEntire("1.x")!!.let { "x" })
        assertEquals("", r.matchEntire("=1")!!.groupValues[3])
    }

    @Test
    fun hyphenConditionRegex() {
        val r = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
        val m = r.matchEntire("  1.2.3 - v2.x  ")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertEquals("2", m.groupValues[6])
        assertEquals("x", m.groupValues[7])
        assertNull(r.matchEntire("1.2.3-2.0.0"))
        assertNotNull(r.matchEntire("1.2.3 - 2.0.0"))
        assertNotNull(r.matchEntire("1.2.* - 2.0.0-rc.1+b"))
    }

    @Test
    fun mavenRegexes() {
        val v = Patterns.MAVEN_VERSION_REGEX.toRegex()
        assertNotNull(v.matchEntire("1.2.3-a+b"))
        assertNotNull(v.matchEntire("1"))
        assertNull(v.matchEntire("v1"))
        val r = Patterns.MAVEN_RANGE_REGEX.toRegex()
        val m = r.matchEntire("[1.2.3, 2.0.0)")!!
        assertEquals("[", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertNotNull(r.matchEntire("(1.0,2.0]"))
        assertNotNull(r.matchEntire("[1.0]"))
        assertNotNull(r.matchEntire("(,1.0]"))
        assertNotNull(r.matchEntire("[1.0,)"))
        assertNull(r.matchEntire("{1.0,2.0}"))
    }
}
