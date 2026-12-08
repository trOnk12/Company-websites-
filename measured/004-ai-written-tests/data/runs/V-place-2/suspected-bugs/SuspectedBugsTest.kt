package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.assertNotEquals

// Not compiled. Each test asserts the behaviour I believe is correct; each fails against kotlin-semver 3.1.0.
class SuspectedBugsTest {
    // 1. PreRelease.increment() uses indexOf(value) on the last numeric part, which finds the FIRST part with that text.
    @Test
    fun incrementTouchesLastNumericPart() {
        assertEquals("1.0.0-1.alpha.2", "1.0.0-1.alpha.1".toVersion().nextPreRelease().toString()) // actual: 2.alpha.1
        assertEquals("1.0.0-alpha.1.2", "1.0.0-alpha.1.1".toVersion().nextPreRelease().toString()) // actual: alpha.2.1
    }

    // 2. Numeric identifiers that overflow Int are compared as text, not as numbers.
    @Test
    fun hugeNumericPreReleaseCompareNumerically() {
        assertTrue("1.0.0-99999999999".toVersion() < "1.0.0-100000000000".toVersion()) // actual: greater
    }

    // 3. "-1" is alphanumeric per semver (not all digits), but toIntOrNull() treats it as the number -1.
    @Test
    fun hyphenDigitIdentifierIsAlphanumeric() {
        assertTrue("1.0.0-alpha.-1".toVersion() > "1.0.0-alpha.0".toVersion()) // actual: less
    }

    // 4. Build metadata is not validated by the Version constructor/copy (only by the parser).
    @Test
    fun constructorValidatesBuildMetadata() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, buildMetadata = "a b!") }
    }

    // 5. hashCode multiplies instead of adding, so every 0.x.y collides (hash 0) and 1.1.0 collides with 1.0.1.
    @Test
    fun hashCodeSpreadsValues() {
        assertNotEquals(Version(0, 1, 0).hashCode(), Version(0, 2, 0).hashCode())
        assertNotEquals(Version(1, 1, 0).hashCode(), Version(1, 0, 1).hashCode())
    }
}
