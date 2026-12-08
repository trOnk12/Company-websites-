package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IncTest {
    @Test
    fun enumValues() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.values().toList())
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3, 2.0.0",
        "0.2.3, 1.0.0",
        "1.2.3-alpha, 2.0.0",
        "1.2.3+build, 2.0.0",
        "1.2.3-alpha+build, 2.0.0",
    )
    fun nextMajor(input: String, expected: String) {
        assertEquals(expected, input.toVersion().nextMajor().toString())
        assertEquals(expected, input.toVersion().inc(Inc.MAJOR).toString())
    }

    @Test
    fun nextMajorWithPreRelease() {
        assertEquals("2.0.0-alpha", "1.2.3".toVersion().nextMajor("alpha").toString())
        assertEquals("2.0.0-rc.1", "1.2.3-beta".toVersion().nextMajor("rc.1").toString())
        assertEquals("2.0.0-rc", "1.2.3".toVersion().inc(Inc.MAJOR, "rc").toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3, 1.3.0",
        "1.2.3-alpha, 1.3.0",
        "1.2.3+build, 1.3.0",
        "0.0.0, 0.1.0",
    )
    fun nextMinor(input: String, expected: String) {
        assertEquals(expected, input.toVersion().nextMinor().toString())
        assertEquals(expected, input.toVersion().inc(Inc.MINOR).toString())
    }

    @Test
    fun nextMinorWithPreRelease() {
        assertEquals("1.3.0-alpha", "1.2.3".toVersion().nextMinor("alpha").toString())
        assertEquals("1.3.0-alpha", "1.2.3".toVersion().inc(Inc.MINOR, "alpha").toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3, 1.2.4",
        "1.2.3+build, 1.2.4",
        "1.2.3-alpha, 1.2.3",
        "1.2.3-alpha.1+build, 1.2.3",
    )
    fun nextPatch(input: String, expected: String) {
        assertEquals(expected, input.toVersion().nextPatch().toString())
        assertEquals(expected, input.toVersion().inc(Inc.PATCH).toString())
    }

    @Test
    fun nextPatchWithPreRelease() {
        assertEquals("1.2.4-alpha", "1.2.3".toVersion().nextPatch("alpha").toString())
        assertEquals("1.2.4-beta", "1.2.3-alpha".toVersion().nextPatch("beta").toString())
        assertEquals("1.2.4-beta", "1.2.3-alpha".toVersion().inc(Inc.PATCH, "beta").toString())
    }

    @Test
    fun nextPreReleaseOfStable() {
        assertEquals("1.2.4-0", "1.2.3".toVersion().nextPreRelease().toString())
        assertEquals("1.2.4-beta", "1.2.3".toVersion().nextPreRelease("beta").toString())
        assertEquals("1.2.4-0", "1.2.3+b".toVersion().inc(Inc.PRE_RELEASE).toString())
    }

    @Test
    fun nextPreReleaseOfPreRelease() {
        assertEquals("1.2.3-alpha.0", "1.2.3-alpha".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2", "1.2.3-alpha.1".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-1", "1.2.3-0".toVersion().nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseSameIdentity() {
        assertEquals("1.2.3-rc.2", "1.2.3-rc.1".toVersion().nextPreRelease("rc").toString())
        assertEquals("1.2.3-rc.0", "1.2.3-rc".toVersion().nextPreRelease("rc").toString())
    }

    @Test
    fun nextPreReleaseDifferentIdentity() {
        assertEquals("1.2.3-beta", "1.2.3-alpha.4".toVersion().nextPreRelease("beta").toString())
        assertEquals("1.2.3-beta.1", "1.2.3-alpha.4".toVersion().nextPreRelease("beta.1").toString())
    }

    @Test
    fun buildMetadataIsDroppedByIncrements() {
        val v = "1.2.3-rc.1+b".toVersion()
        listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE).forEach {
            assertEquals(null, v.inc(it).buildMetadata, it.name)
        }
    }

    @Test
    fun originalIsUnchanged() {
        val v = "1.2.3-rc.1+b".toVersion()
        v.inc(Inc.MAJOR)
        v.inc(Inc.PRE_RELEASE)
        assertEquals("1.2.3-rc.1+b", v.toString())
    }

    @Test
    fun invalidPreReleaseIdentifierThrows() {
        val v = "1.0.0".toVersion()
        assertFailsWith<VersionFormatException> { v.nextMajor("a..b") }
        assertFailsWith<VersionFormatException> { v.nextMinor("01") }
        assertFailsWith<VersionFormatException> { v.nextPatch("a_b") }
        assertFailsWith<VersionFormatException> { v.nextPreRelease("a b") }
    }

    @Test
    fun incrementedVersionIsGreater() {
        val v = "1.2.3-rc.1".toVersion()
        Inc.values().forEach { assertEquals(true, v.inc(it) > v, it.name) }
    }

    @Test
    fun withoutSuffixesRemovesPreReleaseAndBuild() {
        assertEquals("1.2.3", "1.2.3-rc.1+b".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3+b".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
        assertEquals(null, "1.2.3-rc".toVersion().withoutSuffixes().preRelease)
    }
}
