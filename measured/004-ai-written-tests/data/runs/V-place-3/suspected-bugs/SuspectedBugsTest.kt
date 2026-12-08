package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// Each test asserts what I believe is the correct behaviour. They currently FAIL.
class SuspectedBugsTest {
    // 1. PreRelease.increment uses indexOf(value), which finds the FIRST equal part, not the last numeric one.
    @Test
    fun `increment bumps the last numeric part even when an earlier part has the same value`() {
        assertEquals("alpha.1.2", PreRelease("alpha.1.1").increment().toString())
        assertEquals("1.1.2", PreRelease("1.1.1").increment().toString())
    }

    // 2. Numeric pre-release parts above Int.MAX_VALUE are treated as text (toIntOrNull gives null),
    //    so they sort above every alphanumeric-free numeric part and compare lexically with each other.
    @Test
    fun `large numeric pre-release parts compare numerically`() {
        assertTrue(PreRelease("9999999999") < PreRelease("10000000000"))
        assertTrue(PreRelease("99999999999") < PreRelease("a"))
        assertTrue(PreRelease("2147483648") > PreRelease("1"))
    }

    // 3. Build metadata is never validated by the constructor or copy(), so a Version can print a string
    //    that its own parser rejects.
    @Test
    fun `invalid build metadata is rejected`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, null, "bad meta!") }
        assertFailsWith<VersionFormatException> { Version(1).copy(buildMetadata = "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, null, "") }
    }

    // 4. nextPreRelease increments a numeric part that overflows Int by appending ".0" instead.
    @Test
    fun `increment works on large numeric part`() {
        assertEquals("rc.2147483648", PreRelease("rc.2147483647").increment().toString())
    }
}
