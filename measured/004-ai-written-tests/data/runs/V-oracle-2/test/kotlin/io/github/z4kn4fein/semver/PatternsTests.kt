package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PatternsTests {
    private val strict = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()
    private val numbers = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnum = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()

    @Test
    fun `strict regex captures groups`() {
        val m = strict.matchEntire("1.2.3-a.1+b.2")!!
        assertEquals(listOf("1", "2", "3", "a.1", "b.2"), m.groupValues.drop(1))
    }

    @Test
    fun `strict regex requires all three numbers`() {
        assertTrue(strict.matches("1.2.3"))
        assertFalse(strict.matches("1.2"))
        assertFalse(strict.matches("v1.2.3"))
    }

    @Test
    fun `strict regex rejects leading zeros`() {
        assertFalse(strict.matches("01.2.3"))
        assertFalse(strict.matches("1.02.3"))
        assertFalse(strict.matches("1.2.03"))
        assertTrue(strict.matches("0.0.0"))
    }

    @Test
    fun `strict regex anchors at both ends`() {
        assertFalse(strict.matches("x1.2.3"))
        assertFalse(strict.matches("1.2.3x"))
    }

    @Test
    fun `loose regex accepts v prefix and partial versions`() {
        for (s in listOf("1", "1.2", "1.2.3", "v1", "v1.2", "v1.2.3", "1-a", "1.2+b")) assertTrue(loose.matches(s), s)
        assertFalse(loose.matches("vv1"))
        assertFalse(loose.matches("1.2.3.4"))
    }

    @Test
    fun `only number regex`() {
        assertTrue(numbers.matches("0123"))
        assertFalse(numbers.matches(""))
        assertFalse(numbers.matches("12a"))
        assertFalse(numbers.matches("-1"))
    }

    @Test
    fun `alphanumeric or hyphen regex`() {
        assertTrue(alnum.matches("a-Z-09"))
        assertFalse(alnum.matches(""))
        assertFalse(alnum.matches("a.b"))
        assertFalse(alnum.matches("a_b"))
        assertFalse(alnum.matches("é"))
    }

    @Test
    fun `build metadata may have leading zeros and numeric parts`() {
        assertTrue(strict.matches("1.0.0+001"))
        assertTrue(strict.matches("1.0.0+0.0"))
        assertFalse(strict.matches("1.0.0+a..b"))
        assertFalse(strict.matches("1.0.0+."))
    }

    @Test
    fun `pre-release numeric parts may not have leading zeros but alphanumeric parts may start with a digit`() {
        assertFalse(strict.matches("1.0.0-01"))
        assertFalse(strict.matches("1.0.0-a.00"))
        assertTrue(strict.matches("1.0.0-0a"))
        assertTrue(strict.matches("1.0.0-01a"))
        assertTrue(strict.matches("1.0.0-0"))
    }

    @Test
    fun `extension parsing agrees with pattern`() {
        assertFailsWith<VersionFormatException> { "1.0.0-01".toVersion() }
        assertEquals("1.0.0-0a", "1.0.0-0a".toVersion().toString())
    }
}
