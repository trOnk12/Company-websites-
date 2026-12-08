package io.github.z4kn4fein.semver

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTest {
    @ParameterizedTest
    @ValueSource(strings = ["alpha", "alpha.1", "0", "1.2.3", "x-y.z", "-", "a-b", "0a", "01a", "alpha.beta.1"])
    fun `valid pre-releases round trip through toString`(value: String) {
        assertEquals(value, PreRelease(value).toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "   "])
    fun `blank string yields default zero`(value: String) {
        assertEquals("0", PreRelease(value).toString())
    }

    @Test
    fun `default is zero`() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun `surrounding whitespace is trimmed`() {
        assertEquals("alpha.1", PreRelease("  alpha.1  ").toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["alpha..1", ".alpha", "alpha.", "01", "alpha.01", "al pha", "alpha_1", "a+b", "é", "alpha.1.."])
    fun `invalid pre-releases throw`(value: String) {
        assertThrows<VersionFormatException> { PreRelease(value) }
    }

    @Test
    fun `error messages describe the problem`() {
        assertTrue(assertThrows<VersionFormatException> { PreRelease("a..b") }.message!!.contains("empty part"))
        assertTrue(assertThrows<VersionFormatException> { PreRelease("a.01") }.message!!.contains("leading zero"))
        assertTrue(assertThrows<VersionFormatException> { PreRelease("a.b!") }.message!!.contains("invalid character"))
        assertTrue(assertThrows<VersionFormatException> { PreRelease("a.b!") }.message!!.contains("(a.b!)"))
    }

    @Test
    fun `identity is the first part`() {
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("3", PreRelease("3.alpha").identity)
    }

    @ParameterizedTest
    @CsvSource("alpha,alpha.0", "alpha.1,alpha.2", "alpha.9,alpha.10", "0,1", "alpha.1.beta,alpha.2.beta", "alpha.beta,alpha.beta.0")
    fun `increment`(from: String, expected: String) {
        assertEquals(expected, PreRelease(from).increment().toString())
    }

    @Test
    fun `increment does not modify the original`() {
        val p = PreRelease("alpha.1")
        p.increment()
        assertEquals("alpha.1", p.toString())
    }

    @ParameterizedTest
    @CsvSource(
        "alpha,alpha.1,-1",
        "alpha.1,alpha,1",
        "alpha,alpha,0",
        "alpha,beta,-1",
        "beta,alpha,1",
        "alpha.1,alpha.2,-1",
        "alpha.2,alpha.10,-1",
        "alpha.10,alpha.2,1",
        "1,alpha,-1",
        "alpha,1,1",
        "1,2,-1",
        "alpha.beta,alpha.1,1",
        "alpha.1,alpha.beta,-1",
        "Alpha,alpha,-1",
    )
    fun `compareTo follows the semver precedence rules`(a: String, b: String, expected: Int) {
        assertEquals(expected, PreRelease(a).compareTo(PreRelease(b)).coerceIn(-1, 1))
    }

    @Test
    fun `spec precedence chain is strictly increasing`() {
        val chain =
            listOf("alpha", "alpha.1", "alpha.beta", "beta", "beta.2", "beta.11", "rc.1")
                .map { PreRelease(it) }
        for (i in 0 until chain.size - 1) {
            assertTrue(chain[i] < chain[i + 1], "${chain[i]} should be < ${chain[i + 1]}")
        }
    }

    @Test
    fun `equality and hash code`() {
        assertEquals(PreRelease("alpha.1"), PreRelease("alpha.1"))
        assertEquals(PreRelease("alpha.1").hashCode(), PreRelease("alpha.1").hashCode())
        assertNotEquals(PreRelease("alpha.1"), PreRelease("alpha.2"))
        assertNotEquals<Any?>(PreRelease("alpha"), "alpha")
        assertNotEquals<Any?>(PreRelease("alpha"), null)
    }

    @Test
    fun `toPreRelease extension`() {
        "beta.2".toPreRelease().toString() shouldBe "beta.2"
        assertThrows<VersionFormatException> { "a..b".toPreRelease() }
    }
}
