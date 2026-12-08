package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class VersionParseTest {
    @Test
    fun parsesPlainVersion() {
        val v = Version.parse("1.2.3")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
    }

    @Test
    fun parsesZeroVersion() {
        val v = "0.0.0".toVersion()
        assertEquals(Version.min, v)
        assertEquals("0.0.0", v.toString())
    }

    @Test
    fun parsesPreReleaseAndBuild() {
        val v = "1.2.3-alpha.1+build.5".toVersion()
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
    }

    @Test
    fun parsesBuildOnly() {
        val v = "1.0.0+20130313144700".toVersion()
        assertNull(v.preRelease)
        assertEquals("20130313144700", v.buildMetadata)
    }

    @Test
    fun parsesPreReleaseOnly() {
        val v = "1.0.0-x.7.z.92".toVersion()
        assertEquals("x.7.z.92", v.preRelease)
        assertNull(v.buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "0.0.4", "1.2.3", "10.20.30", "1.1.2-prerelease+meta", "1.1.2+meta", "1.1.2+meta-valid",
            "1.0.0-alpha", "1.0.0-beta", "1.0.0-alpha.beta", "1.0.0-alpha.beta.1", "1.0.0-alpha.1",
            "1.0.0-alpha0.valid", "1.0.0-alpha.0valid", "1.0.0-alpha-a.b-c-somethinglong+build.1-aef.1-its-okay",
            "1.0.0-rc.1+build.1", "2.0.0-rc.1+build.123", "1.2.3-beta", "10.2.3-DEV-SNAPSHOT",
            "1.2.3-SNAPSHOT-123", "1.0.0", "2.0.0", "1.1.7", "2.0.0+build.1848", "2.0.1-alpha.1227",
            "1.0.0-alpha+beta", "1.2.3----RC-SNAPSHOT.12.9.1--.12+788", "1.2.3----R-S.12.9.1--.12+meta",
            "1.2.3----RC-SNAPSHOT.12.9.1--.12", "1.0.0+0.build.1-rc.10000aaa-kk-0.1",
            "1.0.0-0A.is.legal", "1.0.0+001", "1.0.0-a+001", "1.0.0-0", "1.0.0-a.0.b",
            "1.0.0--", "1.0.0-----", "1.0.0+-", "1.0.0-1-1",
        ],
    )
    fun validStrictVersions(input: String) {
        val v = input.toVersion()
        assertEquals(input, v.toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", " ", "1", "1.2", "1.2.3-0123", "1.2.3-0123.0123", "1.1.2+.123", "+invalid", "-invalid",
            "-invalid+invalid", "-invalid.01", "alpha", "alpha.beta", "alpha.beta.1", "alpha.1", "alpha+beta",
            "alpha_beta", "alpha.", "alpha..", "beta", "1.0.0-alpha_beta", "-alpha.", "1.0.0-alpha..",
            "1.0.0-alpha..1", "1.0.0-alpha...1", "1.0.0-alpha....1", "1.0.0-alpha.....1", "1.0.0-alpha......1",
            "1.0.0-alpha.......1", "01.1.1", "1.01.1", "1.1.01", "1.2", "1.2.3.DEV", "1.2-SNAPSHOT",
            "1.2.31.2.3----RC-SNAPSHOT.12.09.1--..12+788", "1.2-RC-SNAPSHOT", "-1.0.3-gamma+b7718", "+justmeta",
            "9.8.7+meta+meta", "9.8.7-whatever+meta+meta", "1.0.0-", "1.0.0+", "1.0.0-a.", "1.0.0-.a",
            "1.0.0+a.", "1.0.0+.a", "1.0.0+a..b", "1.0.0-a..b", "1.0.0-a!", "1.0.0+a_b", "1.0.0-01",
            "1.0.0-a.01", "-1.0.0", "1.-1.0", "1.0.-1", "1.0.0 ", " 1.0.0", "1. 0.0", "1.0.0\n",
            "v1.0.0", "V1.0.0", "1.0.0.0", "1..0", "1.a.0", "x.y.z", "1.0.0-é", "1.0.0+é",
        ],
    )
    fun invalidStrictVersions(input: String) {
        assertFailsWith<VersionFormatException> { input.toVersion() }
        assertNull(input.toVersionOrNull())
        assertFailsWith<VersionFormatException> { Version.parse(input) }
    }

    @Test
    fun overflowingNumberIsRejected() {
        assertFailsWith<VersionFormatException> { "99999999999.0.0".toVersion() }
        assertFailsWith<VersionFormatException> { "1.99999999999.0".toVersion() }
        assertFailsWith<VersionFormatException> { "1.0.99999999999".toVersion() }
        assertNull("99999999999.0.0".toVersionOrNull())
    }

    @Test
    fun maxIntIsAccepted() {
        val v = "2147483647.2147483647.2147483647".toVersion()
        assertEquals(Int.MAX_VALUE, v.major)
        assertEquals(Int.MAX_VALUE, v.minor)
        assertEquals(Int.MAX_VALUE, v.patch)
    }

    @Test
    fun strictModeRejectsPartialAndPrefixed() {
        assertFailsWith<VersionFormatException> { "1.2".toVersion(strict = true) }
        assertFailsWith<VersionFormatException> { "1".toVersion(strict = true) }
        assertFailsWith<VersionFormatException> { "v1.2.3".toVersion(strict = true) }
        assertNull("v1.2.3".toVersionOrNull())
        assertNull("1.2".toVersionOrNull(strict = true))
    }

    @Test
    fun strictIsTheDefault() {
        assertFailsWith<VersionFormatException> { Version.parse("1.2") }
        assertFailsWith<VersionFormatException> { "v1.2.3".toVersion() }
    }

    @Test
    fun looseModeFillsMissingParts() {
        assertEquals(Version(1, 0, 0), "1".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "1.2".toVersion(strict = false))
        assertEquals(Version(1, 2, 3), "1.2.3".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), Version.parse("1.2", strict = false))
    }

    @Test
    fun looseModeAcceptsPrefix() {
        assertEquals(Version(1, 2, 3), "v1.2.3".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "v1.2".toVersion(strict = false))
        assertEquals(Version(1, 0, 0), "v1".toVersion(strict = false))
    }

    @Test
    fun looseModeKeepsPreReleaseAndBuild() {
        val v = "v1.2-alpha.1+b5".toVersion(strict = false)
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(0, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("b5", v.buildMetadata)
        val w = "1-rc.1".toVersion(strict = false)
        assertEquals(Version(1, 0, 0, "rc.1"), w)
    }

    @Test
    fun looseModeStillRejectsGarbage() {
        listOf("", "a", "1.2.3.4", "v", "vv1.0.0", "1.2.3-", "1.01", "01.0.0", "-1", "1.x", "1.0.0-01", "1.0.0 ").forEach {
            assertFailsWith<VersionFormatException>(it) { it.toVersion(strict = false) }
            assertNull(it.toVersionOrNull(strict = false), it)
        }
    }

    @Test
    fun toVersionOrNullReturnsVersion() {
        assertNotNull("1.2.3".toVersionOrNull())
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull(strict = false))
    }

    @Test
    fun errorMessageMentionsInput() {
        val e = assertFailsWith<VersionFormatException> { "nope".toVersion() }
        assertTrue(e.message!!.contains("nope"))
    }

    @Test
    fun parseToStringRoundTrip() {
        listOf("1.2.3", "1.2.3-a.b.1", "1.2.3+x.y", "1.2.3-rc.1+build.7").forEach {
            assertEquals(it, it.toVersion().toString())
        }
    }
}
