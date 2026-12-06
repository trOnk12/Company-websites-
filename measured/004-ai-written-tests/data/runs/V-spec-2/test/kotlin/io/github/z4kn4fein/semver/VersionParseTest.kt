package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionParseTest {
    @Test
    fun parsesCoreVersion() {
        val v = "1.2.3".toVersion()
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
    }

    @Test
    fun parsesPreReleaseAndBuild() {
        val v = "1.2.3-alpha.1+build.5".toVersion()
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertTrue(v.isPreRelease)
    }

    @Test
    fun parsesBuildOnly() {
        val v = "1.0.0+20130313144700".toVersion()
        assertNull(v.preRelease)
        assertEquals("20130313144700", v.buildMetadata)
    }

    @Test
    fun parsesSpecExamples() {
        listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-0.3.7", "1.0.0-x.7.z.92", "1.0.0-x-y-z.--",
            "1.0.0-alpha+001", "1.0.0+20130313144700", "1.0.0-beta+exp.sha.5114f85",
            "1.0.0+21AF26D3----117B344092BD",
        ).forEach { assertEquals(it, it.toVersion().toString()) }
    }

    @Test
    fun hyphenOnlyPreReleaseIdentifierIsValid() {
        assertEquals("-", "1.0.0--".toVersion().preRelease)
    }

    @Test
    fun buildMetadataMayHaveLeadingZeros() {
        assertEquals("001", "1.0.0+001".toVersion().buildMetadata)
    }

    @Test
    fun alphanumericPreReleaseWithLeadingDigitsAndZeroIsValid() {
        assertEquals("0a", "1.0.0-0a".toVersion().preRelease)
        assertEquals("01a", "1.0.0-01a".toVersion().preRelease)
    }

    @Test
    fun zeroIsValidNumericIdentifier() {
        assertEquals("0.0.0", "0.0.0".toVersion().toString())
        assertEquals("0", "1.0.0-0".toVersion().preRelease)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", " ", "1", "1.2", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "v1.2.3", "V1.2.3", " 1.2.3", "1.2.3 ",
            "1.2.3-", "1.2.3+", "1.2.3-+", "1.2.3-01", "1.2.3-alpha.01", "1.2.3-alpha..1", "1.2.3-.alpha",
            "1.2.3-alpha.", "1.2.3+build..1", "1.2.3+.b", "1.2.3+b.", "1.2.3-al_pha", "1.2.3+bu_ild", "1.2.3-a b",
            "-1.2.3", "1.-2.3", "1.2.-3", "a.b.c", "1.2.3-alpha+", "1.2.3+a+b", "1.2.3\n", "1.2.3-é", "1.2.3+é",
            "1.2.x", "1,2,3", "+1.2.3",
        ],
    )
    fun strictRejectsInvalid(input: String) {
        assertFailsWith<VersionFormatException> { input.toVersion() }
        assertNull(input.toVersionOrNull())
        assertFailsWith<VersionFormatException> { Version.parse(input) }
    }

    @Test
    fun exceptionMessageMentionsInput() {
        val e = assertFailsWith<VersionFormatException> { "nope".toVersion() }
        assertTrue(e.message!!.contains("nope"))
    }

    @Test
    fun numbersTooLargeForIntAreRejected() {
        assertFailsWith<VersionFormatException> { "99999999999.0.0".toVersion() }
        assertEquals(Int.MAX_VALUE, "2147483647.0.0".toVersion().major)
    }

    @Test
    fun looseAcceptsPartialAndPrefixed() {
        assertEquals(Version(1, 0, 0), "1".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "1.2".toVersion(strict = false))
        assertEquals(Version(1, 2, 3), "v1.2.3".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "v1.2".toVersion(strict = false))
        assertEquals(Version(1, 0, 0), "v1".toVersion(strict = false))
        val v = "1.2-beta+b".toVersion(strict = false)
        assertEquals("1.2.0-beta+b", v.toString())
        assertEquals("1.0.0-rc.1", "1-rc.1".toVersion(strict = false).toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "a", "1.2.3.4", "01", "1.02", "vv1", "1.", "1.2.", "x", "1.2.3-01", " 1", "1.2.3-"])
    fun looseRejectsInvalid(input: String) {
        assertFailsWith<VersionFormatException> { input.toVersion(strict = false) }
        assertNull(input.toVersionOrNull(strict = false))
    }

    @Test
    fun toVersionOrNullReturnsVersionWhenValid() {
        assertNotNull("1.2.3".toVersionOrNull())
        assertNull("1.2".toVersionOrNull())
        assertEquals(Version(1, 2, 0), "1.2".toVersionOrNull(strict = false))
    }

    @Test
    fun parseDefaultsToStrict() {
        assertFailsWith<VersionFormatException> { Version.parse("1.2") }
        assertEquals(Version(1, 2, 0), Version.parse("1.2", strict = false))
    }

    @Test
    fun toStringRoundTrips() {
        listOf("0.0.0", "1.2.3", "1.2.3-a.b.1", "1.2.3+x.y", "1.2.3-a+x").forEach {
            assertEquals(it, it.toVersion().toString())
        }
    }

    @Test
    fun toStringOmitsMissingParts() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, buildMetadata = "b").toString())
        assertEquals("1.2.3-a+b", Version(1, 2, 3, "a", "b").toString())
    }

    @Test
    fun versionFormatExceptionIsAnException() {
        assertTrue(Exception::class.java.isAssignableFrom(VersionFormatException::class.java))
        assertFalse(RuntimeException::class.java.isAssignableFrom(VersionFormatException::class.java))
    }
}
