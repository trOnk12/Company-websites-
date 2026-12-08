package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ParsingTests {
    // Valid versions taken from the semver.org reference test list.
    @ParameterizedTest
    @ValueSource(
        strings = [
            "0.0.4", "1.2.3", "10.20.30", "1.1.2-prerelease+meta", "1.1.2+meta", "1.1.2+meta-valid",
            "1.0.0-alpha", "1.0.0-beta", "1.0.0-alpha.beta", "1.0.0-alpha.beta.1", "1.0.0-alpha.1",
            "1.0.0-alpha0.valid", "1.0.0-alpha.0valid",
            "1.0.0-alpha-a.b-c-somethinglong+build.1-aef.1-its-okay", "1.0.0-rc.1+build.1",
            "2.0.0-rc.1+build.123", "1.2.3-beta", "10.2.3-DEV-SNAPSHOT", "1.2.3-SNAPSHOT-123",
            "1.0.0", "2.0.0", "1.1.7", "2.0.0+build.1848", "2.0.1-alpha.1227", "1.0.0-alpha+beta",
            "1.2.3----RC-SNAPSHOT.12.9.1--.12+788", "1.2.3----R-S.12.9.1--.12+meta",
            "1.2.3----RC-SNAPSHOT.12.9.1--.12", "1.0.0+0.build.1-rc.10000aaa-kk-0.1",
            "1.0.0-0A.is.legal",
        ],
    )
    fun validStrictVersionsParse(input: String) {
        val v = input.toVersion()
        assertEquals(input, v.toString())
        assertNotNullVersion(input.toVersionOrNull())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "1.2.3-0123", "1.2.3-0123.0123", "1.1.2+.123", "+invalid", "-invalid",
            "-invalid+invalid", "-invalid.01", "alpha", "alpha.beta", "alpha.beta.1", "alpha.1",
            "alpha+beta", "alpha_beta", "alpha.", "alpha..", "beta", "1.0.0-alpha_beta", "-alpha.",
            "1.0.0-alpha..", "1.0.0-alpha..1", "1.0.0-alpha...1", "01.1.1", "1.01.1", "1.1.01",
            "1.2.3.DEV", "1.2-SNAPSHOT", "1.2.31.2.3----RC-SNAPSHOT.12.9.1--.12+788",
            "1.2-RC-SNAPSHOT", "-1.0.3-gamma+b7718", "+justmeta", "9.8.7+meta+meta",
            "9.8.7-whatever+meta+meta", "v1.2.3", " 1.2.3", "1.2.3 ", "1.2.3-", "1.2.3+",
            "1.2.3-alpha.", "1.2.3+a..b", "1.2.3-a+b_c", "-1.2.3", "1.-2.3", "1.2.3-é",
            "99999999999999999999999.999999999999999999.99999999999999999----RC-SNAPSHOT.12.9.1--.12+META",
            "2147483648.0.0", "1.2147483648.0", "1.0.2147483648",
        ],
    )
    fun invalidStrictVersionsAreRejected(input: String) {
        assertFailsWith<VersionFormatException> { input.toVersion() }
        assertFailsWith<VersionFormatException> { Version.parse(input) }
        assertNull(input.toVersionOrNull())
    }

    @Test
    fun parsesAllComponents() {
        val v = "1.2.3-alpha.1+build.5".toVersion()
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertTrue(v.isPreRelease)
    }

    @Test
    fun parsesPlainVersionWithoutSuffixes() {
        val v = "4.5.6".toVersion()
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertFalse(v.isPreRelease)
    }

    @Test
    fun parsesBuildMetadataOnly() {
        val v = "1.0.0+20130313144700".toVersion()
        assertNull(v.preRelease)
        assertEquals("20130313144700", v.buildMetadata)
    }

    @Test
    fun buildMetadataMayHaveLeadingZeros() {
        assertEquals("001", "1.0.0+001".toVersion().buildMetadata)
        assertEquals("0.01", "1.0.0+0.01".toVersion().buildMetadata)
    }

    @Test
    fun parsesMaxIntComponents() {
        val v = "2147483647.2147483647.2147483647".toVersion()
        assertEquals(Int.MAX_VALUE, v.major)
        assertEquals(Int.MAX_VALUE, v.minor)
        assertEquals(Int.MAX_VALUE, v.patch)
    }

    @Test
    fun parseWithCompanionMatchesExtension() {
        assertEquals("1.2.3-rc.1+b".toVersion(), Version.parse("1.2.3-rc.1+b"))
        assertEquals("1.2.3-rc.1+b", Version.parse("1.2.3-rc.1+b").toString())
    }

    @Test
    fun errorMessageContainsInput() {
        val ex = assertFailsWith<VersionFormatException> { "not-a-version".toVersion() }
        assertTrue(ex.message!!.contains("not-a-version"))
    }

    @Test
    fun strictModeRejectsPartialAndPrefixedVersions() {
        assertFailsWith<VersionFormatException> { "1.0".toVersion(strict = true) }
        assertFailsWith<VersionFormatException> { "1".toVersion(strict = true) }
        assertFailsWith<VersionFormatException> { "v1.0.0".toVersion(strict = true) }
        assertNull("v1.0.0".toVersionOrNull(strict = true))
    }

    @Test
    fun looseModeAcceptsPartialVersions() {
        assertEquals(Version(1, 0, 0), "1".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "1.2".toVersion(strict = false))
        assertEquals(Version(1, 2, 3), "1.2.3".toVersion(strict = false))
        assertEquals("1.0.0", "1".toVersion(strict = false).toString())
        assertEquals("1.2.0", "1.2".toVersion(strict = false).toString())
    }

    @Test
    fun looseModeAcceptsVPrefix() {
        assertEquals(Version(1, 2, 3), "v1.2.3".toVersion(strict = false))
        assertEquals(Version(1, 0, 0), "v1".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "v1.2".toVersion(strict = false))
    }

    @Test
    fun looseModeKeepsSuffixes() {
        val v = "v1.2-alpha.1+build".toVersion(strict = false)
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(0, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build", v.buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "1..2", "1.2.3.4", "a.b.c", "01", "1.02", "1.2.03", "1.2.3-01", "1.2.3-", "x", "1.x", "V1.2.3", "vv1.2.3"])
    fun looseModeStillRejectsGarbage(input: String) {
        assertFailsWith<VersionFormatException> { input.toVersion(strict = false) }
        assertNull(input.toVersionOrNull(strict = false))
    }

    @Test
    fun toVersionOrNullReturnsVersionOnSuccess() {
        assertEquals(Version(1, 2, 3, "a", "b"), "1.2.3-a+b".toVersionOrNull())
    }

    @Test
    fun parseToStringRoundTrips() {
        listOf("0.0.0", "1.2.3", "1.2.3-alpha.1", "1.2.3+b", "1.2.3-alpha.1+b.2", "1.0.0-0A.is.legal").forEach {
            assertEquals(it, it.toVersion().toString())
        }
    }

    private fun assertNotNullVersion(v: Version?) {
        assertTrue(v != null)
    }
}
