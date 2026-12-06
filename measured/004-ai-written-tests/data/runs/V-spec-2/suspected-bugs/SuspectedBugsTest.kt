package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// Each test asserts the CORRECT behaviour and currently FAILS against src/main.
// Not compiled by the build; copy into src/test/kotlin to run.
class SuspectedBugsTest {
    // 1. Numeric identifiers beyond Int range are compared as strings (toIntOrNull() == null).
    //    SemVer 11.4.1: identifiers consisting of only digits are compared numerically.
    @Test
    fun hugeNumericPreReleaseIdentifiersCompareNumerically() {
        assertTrue("1.0.0-9999999999".toVersion() < "1.0.0-10000000000".toVersion())
    }

    // 2. An identifier like "-1" (hyphen + digit) is alphanumeric per the spec ([0-9A-Za-z-]),
    //    but toIntOrNull() parses it as the number -1, so it sorts below numeric "1".
    //    SemVer 11.4.3: alphanumeric identifiers always have higher precedence than numeric ones.
    @Test
    fun hyphenDigitIdentifierIsAlphanumeric() {
        assertTrue("1.0.0-1".toVersion() < "1.0.0--1".toVersion())
    }

    // 3. PreRelease.increment() uses indexOf(<last numeric value>), which finds the FIRST part
    //    with that text, so a repeated number bumps the wrong part.
    @Test
    fun incrementBumpsLastNumericPartEvenWhenValueRepeats() {
        assertEquals("1.beta.2", "1.0.0-1.beta.1".toVersion().nextPreRelease().preRelease)
    }

    // 4. The public constructor / copy() never validate build metadata, although the parser does.
    //    SemVer 10: build identifiers must be non-empty [0-9A-Za-z-].
    @Test
    fun constructorValidatesBuildMetadata() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, buildMetadata = "bad meta!") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, buildMetadata = "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, buildMetadata = "") }
    }

    // 5. A blank pre-release string is silently turned into "0" instead of being rejected
    //    (SemVer 9: identifiers MUST NOT be empty). "1.0.0-" is rejected by the parser.
    @Test
    fun blankPreReleaseIsRejected() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "   ") }
    }
}
