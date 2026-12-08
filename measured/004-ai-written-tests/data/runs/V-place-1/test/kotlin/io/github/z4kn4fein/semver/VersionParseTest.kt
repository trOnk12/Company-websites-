package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionParseTest {
    @Test
    fun parsesPlainVersion() {
        val v = Version.parse("1.2.3")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertFalse(v.isPreRelease)
    }

    @Test
    fun parsesPreReleaseAndBuild() {
        val v = "1.2.3-alpha.1+build.5".toVersion()
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertTrue(v.isPreRelease)
    }

    @Test
    fun parsesBuildWithoutPreRelease() {
        val v = "1.2.3+exp.sha.5114f85".toVersion()
        assertNull(v.preRelease)
        assertEquals("exp.sha.5114f85", v.buildMetadata)
    }

    @Test
    fun parsesZeroVersion() {
        assertEquals(Version.min, "0.0.0".toVersion())
    }

    @Test
    fun parsesPreReleaseWithHyphens() {
        assertEquals("a-b.c-d", "1.0.0-a-b.c-d".toVersion().preRelease)
        assertEquals("0a", "1.0.0-0a".toVersion().preRelease)
    }

    @Test
    fun buildMetadataMayHaveLeadingZeros() {
        assertEquals("001", "1.0.0+001".toVersion().buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "1.2.3.4", "v1.2.3", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.2.3-", "1.2.3+",
            "1.2.3-01", "1.2.3-a..b", "1.2.3-a.", "1.2.3+a..b", "1.2.3+a_b", "1.2.3-a_b", " 1.2.3", "1.2.3 ",
            "1.2.3\n", "a.b.c", "1.2.x", "99999999999.0.0", "1.2.3-alpha+", "1.2.3+build+more",
        ],
    )
    fun strictRejectsInvalid(s: String) {
        assertFailsWith<VersionFormatException> { s.toVersion() }
        assertNull(s.toVersionOrNull())
    }

    @Test
    fun exceptionMessageContainsInput() {
        val e = assertFailsWith<VersionFormatException> { Version.parse("nope") }
        assertEquals("Invalid version: nope", e.message)
    }

    @Test
    fun looseParsesPartialVersions() {
        assertEquals(Version(1, 0, 0), "1".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "1.2".toVersion(strict = false))
        assertEquals(Version(1, 2, 3), "1.2.3".toVersion(strict = false))
    }

    @Test
    fun looseAcceptsVPrefix() {
        assertEquals(Version(1, 2, 3), "v1.2.3".toVersion(false))
        assertEquals(Version(1, 2, 0), "v1.2".toVersion(false))
    }

    @Test
    fun loosePartialWithPreReleaseAndBuild() {
        val v = "v1.2-beta.1+b7".toVersion(false)
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(0, v.patch)
        assertEquals("beta.1", v.preRelease)
        assertEquals("b7", v.buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "x", "1.2.3.4", "01", "1.2.3-01", "vv1", "1.", ".1", "99999999999"])
    fun looseRejectsInvalid(s: String) {
        assertFailsWith<VersionFormatException> { s.toVersion(false) }
        assertNull(s.toVersionOrNull(false))
    }

    @Test
    fun toVersionOrNullReturnsVersion() {
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
        assertNull("1.2".toVersionOrNull())
        assertEquals(Version(1, 2, 0), "1.2".toVersionOrNull(strict = false))
    }

    @Test
    fun maxIntBoundary() {
        val v = "2147483647.2147483647.2147483647".toVersion()
        assertEquals(Int.MAX_VALUE, v.major)
        assertNull("2147483648.0.0".toVersionOrNull())
    }

    @Test
    fun toStringRoundTrips() {
        listOf("0.0.0", "1.2.3", "1.2.3-alpha.1", "1.2.3+b", "1.2.3-rc.1+build.7", "10.20.30-a-b.0").forEach {
            assertEquals(it, it.toVersion().toString())
        }
    }
}
