package io.github.z4kn4fein.semver

import io.kotest.matchers.shouldBe
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternsTests {
    private val version = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()
    private val onlyNumber = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()
    private val operator = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
    private val hyphen = Patterns.HYPHEN_CONDITION_REGEX.toRegex()
    private val maven = Patterns.MAVEN_RANGE_REGEX.toRegex()

    @Test
    fun versionRegexGroups() {
        val m = assertNotNull(version.matchEntire("1.2.3-alpha.1+b.2"))
        assertEquals(listOf("1", "2", "3", "alpha.1", "b.2"), m.groupValues.drop(1))
        val m2 = assertNotNull(version.matchEntire("1.2.3"))
        assertNull(m2.groups[4])
        assertNull(m2.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2", "1", "v1.2.3", "01.2.3", "1.2.3-", "1.2.3+", "1.2.3\n", "1.2.3-01"])
    fun versionRegexRejects(s: String) {
        assertNull(version.matchEntire(s))
        assertFalse(version.containsMatchIn(s) && version.matches(s))
    }

    @Test
    fun looseRegexGroups() {
        val m = assertNotNull(loose.matchEntire("v1.2-rc+b"))
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc", m.groupValues[4])
        assertEquals("b", m.groupValues[5])
        assertNotNull(loose.matchEntire("1"))
        assertNull(loose.matchEntire("vv1"))
    }

    @Test
    fun onlyNumber() {
        assertTrue(onlyNumber.matches("0123"))
        assertFalse(onlyNumber.matches(""))
        assertFalse(onlyNumber.matches("12a"))
        assertFalse(onlyNumber.matches("-1"))
    }

    @Test
    fun onlyAlphanumericOrHyphen() {
        assertTrue(alnum.matches("a-Z9"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a_b"))
    }

    @Test
    fun operatorConditionRegex() {
        for (op in listOf("=", "!=", "<", "<=", "=<", ">", ">=", "=>", "^", "~>", "~")) {
            val m = assertNotNull(operator.matchEntire("${op}1.2.3"), op)
            assertEquals(op, m.groupValues[1])
        }
        val m = assertNotNull(operator.matchEntire(">= v1.x"))
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
        assertEquals("x", m.groupValues[3])
        assertNotNull(operator.matchEntire("<2.*.*"))
        assertNotNull(operator.matchEntire("~1.2.3-beta+b"))
    }

    @Test
    fun hyphenConditionRegex() {
        val m = assertNotNull(hyphen.matchEntire("1.2.3 - 2.0.0"))
        assertEquals("1", m.groupValues[1])
        assertTrue(m.groupValues.contains("2"))
        assertNotNull(hyphen.matchEntire(" v1.x - v2.x "))
        assertNull(hyphen.matchEntire("1.2.3-2.0.0"))
    }

    @Test
    fun mavenRegexMatchesRanges() {
        assertNotNull(maven.matchEntire("[1.2.3,2.0.0)"))
        assertNotNull(maven.matchEntire("(1.2.3, 2.0.0]"))
        assertNotNull(maven.matchEntire("[1.2.3]"))
    }

    @Test
    fun propertyOnlyNumberMatchesDigitStrings() =
        runBlocking {
            checkAll(numberArb) { n ->
                onlyNumber.matches(n.toString()) shouldBe true
                onlyNumber.matches("${n}x") shouldBe false
            }
        }

    @Test
    fun propertyPreReleaseAndBuildPartsMatchAlnumRegex() =
        runBlocking {
            checkAll(preReleasePartArb, buildPartArb) { p, b ->
                alnum.matches(p) shouldBe true
                alnum.matches(b) shouldBe true
                alnum.matches("$p.") shouldBe false
            }
        }

    @Test
    fun propertyGeneratedVersionsMatchStrictRegex() =
        runBlocking {
            checkAll(versionArb) { v ->
                val m = version.matchEntire(v.toString())!!
                m.groupValues[1] shouldBe v.major.toString()
                m.groupValues[2] shouldBe v.minor.toString()
                m.groupValues[3] shouldBe v.patch.toString()
                loose.matches(v.toString()) shouldBe true
                loose.matches("v$v") shouldBe true
                version.matches("v$v") shouldBe false
            }
        }
}
