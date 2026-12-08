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
        val v = Version.parse("1.2.3")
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
        val v = "1.2.3+exp.sha.5114f85".toVersion()
        assertNull(v.preRelease)
        assertEquals("exp.sha.5114f85", v.buildMetadata)
    }

    @Test
    fun parsesHyphenatedPreReleaseAndBuild() {
        val v = "1.0.0-alpha-beta.x-y+b-1".toVersion()
        assertEquals("alpha-beta.x-y", v.preRelease)
        assertEquals("b-1", v.buildMetadata)
    }

    @Test
    fun parsesAlphanumericPreReleasePartsStartingWithDigits() {
        assertEquals("1a.2b", "1.0.0-1a.2b".toVersion().preRelease)
    }

    @Test
    fun buildMetadataMayHaveLeadingZeros() {
        assertEquals("001", "1.0.0+001".toVersion().buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "1.2.3.4", "v1.2.3", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.-2.3",
            "1.2.3-", "1.2.3+", "1.2.3-01", "1.2.3-alpha..1", "1.2.3-alpha.", "1.2.3-.alpha",
            "1.2.3-al_pha", "1.2.3+a_b", "1.2.3+a..b", " 1.2.3", "1.2.3 ", "a.b.c", "1.2.x",
            "1.2.3-alpha+", "1.2.3 -alpha", "99999999999.0.0",
        ],
    )
    fun strictRejectsInvalid(input: String) {
        assertFailsWith<VersionFormatException> { Version.parse(input) }
        assertFailsWith<VersionFormatException> { input.toVersion() }
        assertNull(input.toVersionOrNull())
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "v1", "v1.2", "v1.2.3"])
    fun strictRejectsPartialAndPrefixed(input: String) {
        assertNull(input.toVersionOrNull(strict = true))
    }

    @Test
    fun looseFillsMissingParts() {
        assertEquals(Version(1, 0, 0), "1".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "1.2".toVersion(strict = false))
        assertEquals(Version(1, 2, 3), "1.2.3".toVersion(strict = false))
    }

    @Test
    fun looseAcceptsVPrefix() {
        assertEquals(Version(1, 2, 3), "v1.2.3".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "v1.2".toVersion(strict = false))
    }

    @Test
    fun loosePreReleaseAndBuildOnPartialVersion() {
        val v = "v1.2-alpha.1+b5".toVersion(strict = false)
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(0, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("b5", v.buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "V1.2.3", "vv1", "1.2.3.4", "v", "x.1.2", "1..2", "01", "1.2.3-01", " 1", "v-1"])
    fun looseRejectsInvalid(input: String) {
        assertFailsWith<VersionFormatException> { Version.parse(input, strict = false) }
        assertNull(input.toVersionOrNull(strict = false))
    }

    @Test
    fun toVersionOrNullReturnsVersionForValid() {
        assertNotNull("1.2.3".toVersionOrNull())
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
    }

    @Test
    fun exceptionMessageContainsInput() {
        val e = assertFailsWith<VersionFormatException> { "nope".toVersion() }
        assertTrue(e.message!!.contains("nope"))
    }

    @Test
    fun parsesZeroVersionAndLargeInts() {
        assertEquals(Version.min, "0.0.0".toVersion())
        val v = "2147483647.2147483647.2147483647".toVersion()
        assertEquals(Int.MAX_VALUE, v.major)
        assertEquals(Int.MAX_VALUE, v.patch)
    }

    @Test
    fun overflowingNumberIsRejected() {
        assertFalse("2147483648.0.0".toVersionOrNull() != null)
        assertNull("1.0.2147483648".toVersionOrNull())
    }

    @Test
    fun roundTripToString() {
        listOf("1.2.3", "1.2.3-alpha.1", "1.2.3+b", "1.2.3-rc.1+b.2", "0.0.0-0").forEach {
            assertEquals(it, it.toVersion().toString())
        }
    }
}
