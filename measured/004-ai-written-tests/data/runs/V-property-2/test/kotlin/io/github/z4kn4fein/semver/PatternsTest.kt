package io.github.z4kn4fein.semver

import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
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
    private val maven = Patterns.MAVEN_RANGE_REGEX.toRegex()
    private val operator = Patterns.OPERATOR_CONDITION_REGEX.toRegex()
    private val hyphen = Patterns.HYPHEN_CONDITION_REGEX.toRegex()

    @Test
    fun `version regex captures groups`() {
        val m = version.matchEntire("1.2.3-alpha.1+build.5")
        assertNotNull(m)
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("3", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.5", m.groupValues[5])
    }

    @Test
    fun `version regex without suffixes has null groups`() {
        val m = version.matchEntire("1.2.3")!!
        assertNull(m.groups[4])
        assertNull(m.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2", "1", "v1.2.3", "01.0.0", "1.2.3-", "1.2.3+", "1.2.3\n", "1.2.3-01"])
    fun `version regex rejects`(s: String) {
        assertFalse(version.matches(s))
    }

    @Test
    fun `loose regex accepts partial and prefixed`() {
        assertTrue(loose.matches("1"))
        assertTrue(loose.matches("v1"))
        assertTrue(loose.matches("1.2"))
        assertTrue(loose.matches("v1.2.3-a+b"))
        assertFalse(loose.matches("V1"))
        assertFalse(loose.matches("1.2.3.4"))
        val m = loose.matchEntire("v1.2")!!
        assertEquals("", m.groupValues[3])
    }

    @Test
    fun `helper regexes`() {
        assertTrue(onlyNumber.matches("0123"))
        assertFalse(onlyNumber.matches(""))
        assertFalse(onlyNumber.matches("12a"))
        assertTrue(alnum.matches("a-Z0"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a_b"))
    }

    @Test
    fun `operator condition regex`() {
        for (s in listOf(">=1.2.3", "<1.x", "~>1.2", "^1.2.3-a+b", "= v1.2.*", "!=1.0.0", "=<2", "=>2")) {
            assertTrue(operator.matches(s), s)
        }
        val m = operator.matchEntire(">=1.2.3")!!
        assertEquals(">=", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
    }

    @Test
    fun `hyphen condition regex`() {
        assertTrue(hyphen.matches("1.2.3 - 2.0.0"))
        assertTrue(hyphen.matches(" v1.x - 2.* "))
        assertFalse(hyphen.matches("1.2.3-2.0.0"))
    }

    @Test
    fun `maven range regex`() {
        assertTrue(maven.matches("[1.0,2.0)"))
        assertTrue(maven.matches("(,1.0]"))
        assertTrue(maven.matches("[1.0]"))
        val m = maven.matchEntire("[1.2.3, 2.0.0)")!!
        assertEquals("[", m.groupValues[1])
        assertEquals("1", m.groupValues[2])
    }

    @Test
    fun `property strict regex matches any canonical version`() =
        runBlocking {
            checkAll(versionArb) { v ->
                assertTrue(version.matches(v.toString()))
                assertTrue(loose.matches(v.toString()))
            }
        }

    @Test
    fun `property leading zero core numbers rejected`() =
        runBlocking {
            checkAll(Arb.int(0..99)) { n ->
                assertFalse(version.matches("0$n.0.0"))
                assertFalse(version.matches("0.0$n.0"))
                assertFalse(version.matches("0.0.0$n"))
            }
        }
}
