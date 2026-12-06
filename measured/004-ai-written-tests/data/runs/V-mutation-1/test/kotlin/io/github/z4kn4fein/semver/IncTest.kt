package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class IncTest {
    @Test
    fun enumValues() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.entries)
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
        assertEquals(4, Inc.values().size)
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,2.0.0",
        "0.0.0,1.0.0",
        "1.2.3-alpha,2.0.0",
        "1.2.3+build,2.0.0",
        "1.2.3-alpha+build,2.0.0",
        "9.9.9,10.0.0",
    )
    fun nextMajor(
        from: String,
        expected: String,
    ) {
        val v = from.toVersion()
        assertEquals(expected, v.nextMajor().toString())
        assertEquals(expected, v.inc(Inc.MAJOR).toString())
        assertEquals(from, v.toString())
    }

    @Test
    fun nextMajorWithPreRelease() {
        assertEquals("2.0.0-alpha", "1.2.3".toVersion().nextMajor("alpha").toString())
        assertEquals("2.0.0-beta.1", "1.2.3-alpha".toVersion().nextMajor("beta.1").toString())
        assertEquals("2.0.0-alpha", "1.2.3".toVersion().inc(Inc.MAJOR, "alpha").toString())
        assertEquals("2.0.0-0", "1.2.3".toVersion().nextMajor(" ").toString())
        assertFailsWith<VersionFormatException> { "1.0.0".toVersion().nextMajor("01") }
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.3.0",
        "0.0.0,0.1.0",
        "1.2.3-alpha,1.3.0",
        "1.2.3+build,1.3.0",
        "1.9.3,1.10.0",
    )
    fun nextMinor(
        from: String,
        expected: String,
    ) {
        val v = from.toVersion()
        assertEquals(expected, v.nextMinor().toString())
        assertEquals(expected, v.inc(Inc.MINOR).toString())
    }

    @Test
    fun nextMinorWithPreRelease() {
        assertEquals("1.3.0-alpha", "1.2.3".toVersion().nextMinor("alpha").toString())
        assertEquals("1.3.0-rc.2", "1.2.3-beta".toVersion().inc(Inc.MINOR, "rc.2").toString())
        assertFailsWith<VersionFormatException> { "1.0.0".toVersion().nextMinor("a..b") }
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4",
        "0.0.0,0.0.1",
        "1.2.3-alpha,1.2.3",
        "1.2.3-alpha+build,1.2.3",
        "1.2.3+build,1.2.4",
        "1.2.9,1.2.10",
    )
    fun nextPatch(
        from: String,
        expected: String,
    ) {
        val v = from.toVersion()
        assertEquals(expected, v.nextPatch().toString())
        assertEquals(expected, v.inc(Inc.PATCH).toString())
    }

    @Test
    fun nextPatchWithPreRelease() {
        assertEquals("1.2.4-alpha", "1.2.3".toVersion().nextPatch("alpha").toString())
        assertEquals("1.2.4-beta", "1.2.3-alpha".toVersion().nextPatch("beta").toString())
        assertEquals("1.2.4-alpha", "1.2.3-alpha".toVersion().inc(Inc.PATCH, "alpha").toString())
        assertFailsWith<VersionFormatException> { "1.0.0".toVersion().nextPatch("a_b") }
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4-0",
        "0.0.0,0.0.1-0",
        "1.2.3+build,1.2.4-0",
        "1.2.3-alpha,1.2.3-alpha.0",
        "1.2.3-alpha.1,1.2.3-alpha.2",
        "1.2.3-alpha.9,1.2.3-alpha.10",
        "1.2.3-0,1.2.3-1",
        "1.2.3-1.alpha,1.2.3-2.alpha",
        "1.2.3-1.2.3,1.2.3-1.2.4",
        "1.2.3-alpha.1.beta,1.2.3-alpha.2.beta",
        "1.2.3-alpha.1.5,1.2.3-alpha.1.6",
        "1.2.3-alpha.beta,1.2.3-alpha.beta.0",
        "1.2.3-alpha+build,1.2.3-alpha.0",
    )
    fun nextPreReleaseWithoutIdentifier(
        from: String,
        expected: String,
    ) {
        val v = from.toVersion()
        assertEquals(expected, v.nextPreRelease().toString())
        assertEquals(expected, v.inc(Inc.PRE_RELEASE).toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,alpha,1.2.4-alpha",
        "1.2.3,alpha.1,1.2.4-alpha.1",
        "1.2.3-alpha,alpha,1.2.3-alpha.0",
        "1.2.3-alpha.1,alpha,1.2.3-alpha.2",
        "1.2.3-alpha.1,beta,1.2.3-beta",
        "1.2.3-alpha.1,beta.5,1.2.3-beta.5",
        "1.2.3-1,1,1.2.3-2",
        "1.2.3-alpha.1,alp,1.2.3-alp",
        "1.2.3-alpha.1,alpha.1,1.2.3-alpha.1",
    )
    fun nextPreReleaseWithIdentifier(
        from: String,
        identifier: String,
        expected: String,
    ) {
        val v = from.toVersion()
        assertEquals(expected, v.nextPreRelease(identifier).toString())
        assertEquals(expected, v.inc(Inc.PRE_RELEASE, identifier).toString())
    }

    @Test
    fun nextPreReleaseInvalidIdentifier() {
        assertFailsWith<VersionFormatException> { "1.0.0".toVersion().nextPreRelease("01") }
        assertFailsWith<VersionFormatException> { "1.0.0-a".toVersion().nextPreRelease("b.") }
    }

    @Test
    fun originalVersionIsUnchanged() {
        val v = "1.2.3-alpha.1+build".toVersion()
        v.nextMajor(); v.nextMinor(); v.nextPatch(); v.nextPreRelease()
        assertEquals("1.2.3-alpha.1+build", v.toString())
    }

    @Test
    fun incDropsBuildMetadata() {
        assertNull("1.2.3+build".toVersion().nextMajor().buildMetadata)
        assertNull("1.2.3+build".toVersion().nextMinor().buildMetadata)
        assertNull("1.2.3+build".toVersion().nextPatch().buildMetadata)
        assertNull("1.2.3-a+build".toVersion().nextPreRelease().buildMetadata)
    }

    @Test
    fun withoutSuffixes() {
        assertEquals("1.2.3", "1.2.3-alpha+build".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
        val stripped = "1.2.3-alpha+build".toVersion().withoutSuffixes()
        assertNull(stripped.preRelease)
        assertNull(stripped.buildMetadata)
        assertEquals("1.2.3-a.b", "1.2.3-a.b+x".toVersion().copy(buildMetadata = null).toString())
    }
}
