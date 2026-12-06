package io.github.z4kn4fein.semver

// NOT compiled (outside src/). Each test asserts the CORRECT behaviour and currently FAILS.
// To run: copy into src/test/kotlin/io/github/z4kn4fein/semver/ and run `gradle test --offline`.

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SuspectedBugsTest {
    // 1. PreRelease.increment bumps the FIRST part equal in value to the last numeric part (uses indexOf on the value).
    //    Actual: "1.0.0-1.alpha.1" -> "1.0.0-2.alpha.1"; "1.0.0-0.0" -> "1.0.0-1.0"
    @Test
    fun `nextPreRelease increments the last numeric identifier`() {
        assertEquals("1.0.0-1.alpha.2", "1.0.0-1.alpha.1".toVersion().nextPreRelease().toString())
        assertEquals("1.0.0-0.1", "1.0.0-0.0".toVersion().nextPreRelease().toString())
    }

    // 2. Numeric identifier 2147483647 incremented overflows Int and produces an invalid, negative identifier.
    //    Actual: "1.0.0--2147483648"
    @Test
    fun `nextPreRelease does not overflow on a large numeric identifier`() {
        val r = "1.0.0-2147483647".toVersion().nextPreRelease()
        assertEquals("1.0.0-2147483648", r.toString())
    }

    // 3. Numeric identifiers above Int.MAX_VALUE are compared as text (toIntOrNull fails), SemVer 11.4.1 says numerically.
    //    Actual: compareTo returns > 0 for 3000000000 vs 10000000000
    @Test
    fun `large numeric pre-release identifiers compare numerically`() {
        assertTrue("1.0.0-3000000000".toVersion() < "1.0.0-10000000000".toVersion())
    }

    // 4. "-1" is a valid ALPHANUMERIC identifier (contains a hyphen) but toIntOrNull treats it as the number -1.
    //    SemVer 11.4.3: alphanumeric identifiers have higher precedence than numeric ones, so alpha.5 < alpha.-1.
    //    Actual: alpha.-1 < alpha.5. Also incrementing "alpha.-1" yields "alpha.0" instead of "alpha.-1.0".
    @Test
    fun `identifier with a leading hyphen is alphanumeric`() {
        assertTrue("1.0.0-alpha.5".toVersion() < "1.0.0-alpha.-1".toVersion())
        assertEquals("1.0.0-alpha.-1.0", "1.0.0-alpha.-1".toVersion().nextPreRelease().toString())
    }

    // 5. Loose parsing silently turns an out-of-range minor/patch into 0 (strict mode correctly throws).
    //    Actual: "1.99999999999.2" -> 1.0.2 and "1.2.99999999999" -> 1.2.0
    @Test
    fun `loose parse rejects minor and patch that do not fit in an Int`() {
        assertFailsWith<VersionFormatException> { "1.99999999999.2".toVersion(strict = false) }
        assertFailsWith<VersionFormatException> { "1.2.99999999999".toVersion(strict = false) }
    }

    // 6. The public constructor and copy() validate pre-release but not build metadata, so they can build a Version
    //    whose toString() is not a valid semver (SemVer 10: identifiers are non-empty [0-9A-Za-z-]).
    //    Actual: Version(1, 0, 0, null, "a..b!") is accepted and prints "1.0.0+a..b!".
    @Test
    fun `constructor rejects invalid build metadata`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, null, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, null, "a!") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(buildMetadata = "") }
    }
}
