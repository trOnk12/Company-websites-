package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Not compiled. Each test asserts the behaviour the semver 2.0.0 spec (or plain logic) requires.
class SuspectedBugsTest {
    // 1. PreRelease.increment uses indexOf(value), which finds the FIRST equal part, not the last numeric one.
    @Test
    fun incrementBumpsTheLastNumericPart() {
        assertEquals("1.a.2", PreRelease("1.a.1").increment().toString()) // actual: "2.a.1"
        assertEquals("1.2", PreRelease("1.1").increment().toString())      // actual: "2.1"
    }

    // 2. Numeric identifiers too big for Int are compared as text (toIntOrNull returns null).
    @Test
    fun hugeNumericIdentifiersCompareNumerically() {
        assertTrue("1.0.0-99999999999".toVersion() < "1.0.0-100000000000".toVersion()) // actual: reversed
    }

    // 3. A part like "-1" is alphanumeric per spec (it contains a hyphen), but toIntOrNull makes it the number -1.
    @Test
    fun hyphenNumberIsAlphanumeric() {
        assertTrue("1.0.0-a.0".toVersion() < "1.0.0-a.-1".toVersion()) // actual: -1 sorts below 0
    }

    // 4. hashCode multiplies instead of adding (hash *= 31 + x), so every 0.x.y version hashes to 0.
    @Test
    fun differentVersionsGetDifferentHashes() {
        assertTrue(Version(0, 1, 0).hashCode() != Version(0, 2, 0).hashCode())
    }

    // 5. The public constructor/copy do not validate build metadata (parsing does).
    @Test
    fun invalidBuildMetadataIsRejected() {
        kotlin.test.assertFailsWith<VersionFormatException> { Version(1, 0, 0, buildMetadata = "a_b") }
    }
}
