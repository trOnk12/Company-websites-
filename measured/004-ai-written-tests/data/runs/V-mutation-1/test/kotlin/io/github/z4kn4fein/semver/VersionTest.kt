package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class VersionTest {
    @ParameterizedTest
    @CsvSource(
        "0.0.0,0,0,0,,",
        "1.2.3,1,2,3,,",
        "10.20.30,10,20,30,,",
        "1.2.3-alpha,1,2,3,alpha,",
        "1.2.3-alpha.1,1,2,3,alpha.1,",
        "1.2.3-0.3.7,1,2,3,0.3.7,",
        "1.2.3-x-y-z.--,1,2,3,x-y-z.--,",
        "1.2.3+build,1,2,3,,build",
        "1.2.3+build.5-x,1,2,3,,build.5-x",
        "1.2.3-rc.1+001,1,2,3,rc.1,001",
        "1.2.3-1a,1,2,3,1a,",
        "1.2.3-0a,1,2,3,0a,",
        "2147483647.0.0,2147483647,0,0,,",
    )
    fun parseStrictValid(
        text: String,
        major: Int,
        minor: Int,
        patch: Int,
        pre: String?,
        build: String?,
    ) {
        val v = Version.parse(text)
        assertEquals(major, v.major)
        assertEquals(minor, v.minor)
        assertEquals(patch, v.patch)
        assertEquals(pre, v.preRelease)
        assertEquals(build, v.buildMetadata)
        assertEquals(text, v.toString())
        assertEquals(v, text.toVersion())
        assertEquals(v, text.toVersionOrNull())
        assertEquals(v, text.toVersion(strict = false))
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "v1.2.3", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.-2.3", "1.2.-3",
            "1.2.3-", "1.2.3+", "1.2.3-+", "1.2.3-01", "1.2.3-alpha..1", "1.2.3-alpha.", "1.2.3-.alpha",
            "1.2.3-al_pha", "1.2.3+bu_ild", "1.2.3+build..1", "1.2.3+build.", " 1.2.3", "1.2.3 ", "a.b.c",
            "1.2.3-alpha+", "1.2.3 -alpha", "x.2.3", "1.x.3", "1.2.x", "99999999999.0.0", "1.99999999999.0",
            "1.0.99999999999", "1.2.3-alpha\n", "1.2.3\n", "\n1.2.3", "1.2.3+build\n",
        ],
    )
    fun parseStrictInvalid(text: String) {
        val ex = assertFailsWith<VersionFormatException> { Version.parse(text) }
        assertEquals("Invalid version: $text", ex.message)
        assertFailsWith<VersionFormatException> { text.toVersion() }
        assertNull(text.toVersionOrNull())
        assertNull(text.toVersionOrNull(strict = true))
    }

    @Test
    fun parseStrictDoesNotAcceptLooseForms() {
        assertFailsWith<VersionFormatException> { Version.parse("1", strict = true) }
        assertFailsWith<VersionFormatException> { Version.parse("1.2", strict = true) }
        assertFailsWith<VersionFormatException> { Version.parse("v1.2.3", strict = true) }
        assertFailsWith<VersionFormatException> { "v1.2.3".toVersion(strict = true) }
    }

    @ParameterizedTest
    @CsvSource(
        "1,1,0,0,,",
        "1.2,1,2,0,,",
        "1.2.3,1,2,3,,",
        "v1,1,0,0,,",
        "v1.2,1,2,0,,",
        "v1.2.3,1,2,3,,",
        "1-alpha,1,0,0,alpha,",
        "v1.2-alpha.1,1,2,0,alpha.1,",
        "1.2.3-beta+build,1,2,3,beta,build",
        "1+build,1,0,0,,build",
        "v1.2+b.1,1,2,0,,b.1",
        "0,0,0,0,,",
        "0.0,0,0,0,,",
    )
    fun parseLooseValid(
        text: String,
        major: Int,
        minor: Int,
        patch: Int,
        pre: String?,
        build: String?,
    ) {
        val v = Version.parse(text, strict = false)
        assertEquals(major, v.major)
        assertEquals(minor, v.minor)
        assertEquals(patch, v.patch)
        assertEquals(pre, v.preRelease)
        assertEquals(build, v.buildMetadata)
        assertEquals(v, text.toVersion(false))
        assertEquals(v, text.toVersionOrNull(false))
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "v", "vv1.2.3", "1.2.3.4", "01", "1.02", "1.2.03", "V1.2.3", "1.", "1.2.", ".1", "1.2.3-", "1.2.3+",
            "1-01", "v1.2.3-al_pha", "x", "1.x", "99999999999", "v 1.2.3",
            " 1", "1 ", "1\n",
        ],
    )
    fun parseLooseInvalid(text: String) {
        val ex = assertFailsWith<VersionFormatException> { Version.parse(text, strict = false) }
        assertEquals("Invalid version: $text", ex.message)
        assertNull(text.toVersionOrNull(strict = false))
        assertFailsWith<VersionFormatException> { text.toVersion(strict = false) }
    }

    @Test
    fun parseLooseOverflowingMinorOrPatchFallsBackToZero() {
        assertEquals("1.0.0", Version.parse("1.99999999999", strict = false).toString())
        assertEquals("1.2.0", Version.parse("1.2.99999999999", strict = false).toString())
    }

    @Test
    fun parseDefaultsToStrict() {
        assertFailsWith<VersionFormatException> { Version.parse("1.2") }
        assertEquals(Version(1, 2, 3), Version.parse("1.2.3"))
    }

    @Test
    fun parseInvalidPreReleaseSurfacesPreReleaseError() {
        // matches the regex only if the part is valid, so the regex rejects these; ensure it is a VersionFormatException
        assertFailsWith<VersionFormatException> { "1.2.3-01".toVersion() }
        assertFailsWith<VersionFormatException> { "1.2.3-a..b".toVersion() }
    }

    @Test
    fun constructorDefaults() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals("0.0.0", v.toString())
        assertEquals(v, Version.min)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun constructorWithArguments() {
        val v = Version(1, 2, 3, "alpha.1", "build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
        assertEquals(Version(major = 4), Version(4, 0, 0))
        assertEquals("0.5.0", Version(minor = 5).toString())
        assertEquals("0.0.6", Version(patch = 6).toString())
        assertEquals("0.0.0-x", Version(preRelease = "x").toString())
        assertEquals("0.0.0+y", Version(buildMetadata = "y").toString())
    }

    @Test
    fun constructorAcceptsZeroBoundary() {
        Version(0, 0, 0)
        Version(0, 1, 0)
        Version(0, 0, 1)
    }

    @Test
    fun constructorRejectsNegativeNumbers() {
        assertEquals("The major number must be >= 0.", assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }.message)
        assertEquals("The minor number must be >= 0.", assertFailsWith<VersionFormatException> { Version(0, -1, 0) }.message)
        assertEquals("The patch number must be >= 0.", assertFailsWith<VersionFormatException> { Version(0, 0, -1) }.message)
        assertEquals("The major number must be >= 0.", assertFailsWith<VersionFormatException> { Version(-1, -1, -1) }.message)
        assertEquals("The minor number must be >= 0.", assertFailsWith<VersionFormatException> { Version(0, -1, -1) }.message)
    }

    @Test
    fun constructorValidatesPreRelease() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
    }

    @Test
    fun blankPreReleaseBecomesZero() {
        val v = Version(1, 0, 0, "  ")
        assertEquals("0", v.preRelease)
        assertTrue(v.isPreRelease)
        assertEquals("1.0.0-0", v.toString())
        assertEquals("0", Version(1, 0, 0, "").preRelease)
    }

    @Test
    fun isPreReleaseFlag() {
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(1, 0, 0, null, "build").isPreRelease)
    }

    @Test
    fun isStableFlag() {
        assertTrue(Version(1, 0, 0).isStable)
        assertTrue(Version(3, 4, 5).isStable)
        assertTrue(Version(1, 0, 0, null, "b").isStable)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(0, 0, 0).isStable)
        assertFalse(Version(1, 0, 0, "alpha").isStable)
        assertFalse(Version(0, 1, 0, "alpha").isStable)
    }

    @Test
    fun copyKeepsAndReplacesFields() {
        val v = Version(1, 2, 3, "alpha", "build")
        val same = v.copy()
        assertEquals(1, same.major)
        assertEquals(2, same.minor)
        assertEquals(3, same.patch)
        assertEquals("alpha", same.preRelease)
        assertEquals("build", same.buildMetadata)

        val c1 = v.copy(major = 9)
        assertEquals("9.2.3-alpha+build", c1.toString())
        val c2 = v.copy(minor = 9)
        assertEquals("1.9.3-alpha+build", c2.toString())
        val c3 = v.copy(patch = 9)
        assertEquals("1.2.9-alpha+build", c3.toString())
        val c4 = v.copy(preRelease = "beta.2")
        assertEquals("1.2.3-beta.2+build", c4.toString())
        val c5 = v.copy(buildMetadata = "other")
        assertEquals("1.2.3-alpha+other", c5.toString())
        val c6 = v.copy(preRelease = null)
        assertEquals("1.2.3+build", c6.toString())
        val c7 = v.copy(buildMetadata = null)
        assertEquals("1.2.3-alpha", c7.toString())
        assertEquals("1.2.3-alpha+build", v.toString())
    }

    @Test
    fun copyValidates() {
        assertFailsWith<VersionFormatException> { Version(1, 2, 3).copy(major = -1) }
        assertFailsWith<VersionFormatException> { Version(1, 2, 3).copy(minor = -1) }
        assertFailsWith<VersionFormatException> { Version(1, 2, 3).copy(patch = -1) }
        assertFailsWith<VersionFormatException> { Version(1, 2, 3).copy(preRelease = "01") }
    }

    @Test
    fun destructuring() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "alpha", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("alpha", pre)
        assertEquals("b", build)
        val (_, _, _, pre2, build2) = Version(1, 2, 3)
        assertNull(pre2)
        assertNull(build2)
    }

    @Test
    fun toStringFormats() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, null, "b").toString())
        assertEquals("1.2.3-a+b", Version(1, 2, 3, "a", "b").toString())
        assertEquals("1.2.3-a.b.c+d.e", Version(1, 2, 3, "a.b.c", "d.e").toString())
    }

    @Test
    fun compareByMajorMinorPatch() {
        assertTrue(Version(2, 0, 0) > Version(1, 9, 9))
        assertTrue(Version(1, 9, 9) < Version(2, 0, 0))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 9))
        assertTrue(Version(1, 1, 9) < Version(1, 2, 0))
        assertTrue(Version(1, 2, 4) > Version(1, 2, 3))
        assertTrue(Version(1, 2, 3) < Version(1, 2, 4))
        assertEquals(1, Version(2, 0, 0).compareTo(Version(1, 0, 0)))
        assertEquals(-1, Version(1, 0, 0).compareTo(Version(2, 0, 0)))
        assertEquals(1, Version(1, 2, 0).compareTo(Version(1, 1, 0)))
        assertEquals(-1, Version(1, 1, 0).compareTo(Version(1, 2, 0)))
        assertEquals(1, Version(1, 1, 2).compareTo(Version(1, 1, 1)))
        assertEquals(-1, Version(1, 1, 1).compareTo(Version(1, 1, 2)))
        assertEquals(0, Version(1, 1, 1).compareTo(Version(1, 1, 1)))
        // earlier component dominates
        assertTrue(Version(2, 0, 0) > Version(1, 99, 99))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 99))
        assertTrue(Version(0, 0, 1) > Version(0, 0, 0))
        assertTrue(Version(0, 1, 0) > Version(0, 0, 9))
        assertTrue(Version(1, 0, 0) > Version(0, 9, 9))
    }

    @Test
    fun compareWithPreRelease() {
        assertEquals(-1, Version(1, 0, 0, "alpha").compareTo(Version(1, 0, 0)))
        assertEquals(1, Version(1, 0, 0).compareTo(Version(1, 0, 0, "alpha")))
        assertEquals(0, Version(1, 0, 0, "alpha").compareTo(Version(1, 0, 0, "alpha")))
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 0, "beta"))
        assertTrue(Version(1, 0, 0, "beta") > Version(1, 0, 0, "alpha"))
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 1))
        assertTrue(Version(1, 0, 1, "alpha") > Version(1, 0, 0))
    }

    @Test
    fun semverSpecPrecedenceOrder() {
        val ordered =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta", "1.0.0-beta.2",
                "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        for (i in ordered.indices) {
            for (j in ordered.indices) {
                assertEquals(i.compareTo(j), ordered[i].compareTo(ordered[j]).coerceIn(-1, 1), "${ordered[i]} vs ${ordered[j]}")
            }
        }
        assertEquals(ordered, ordered.shuffled().sorted())
        assertEquals(ordered.last(), ordered.max())
        assertEquals(ordered.first(), ordered.min())
    }

    @Test
    fun buildMetadataIgnoredInComparisonAndEquality() {
        val a = Version(1, 2, 3, null, "a")
        val b = Version(1, 2, 3, null, "b")
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(Version(1, 2, 3), a)
        assertEquals(Version(1, 2, 3, "x"), Version(1, 2, 3, "x", "y"))
    }

    @Test
    fun equalsBehavior() {
        val v = Version(1, 2, 3, "a")
        assertTrue(v.equals(v))
        assertEquals(Version(1, 2, 3, "a"), v)
        assertNotEquals(Version(2, 2, 3, "a"), v)
        assertNotEquals(Version(1, 3, 3, "a"), v)
        assertNotEquals(Version(1, 2, 4, "a"), v)
        assertNotEquals(Version(1, 2, 3, "b"), v)
        assertNotEquals(Version(1, 2, 3), v)
        assertNotEquals(v, Version(1, 2, 3))
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.2.3-a"))
        assertFalse(v.equals(1))
        assertFalse(Version(1, 2, 3).equals("1.2.3"))
    }

    @Test
    fun hashCodeValues() {
        // hash = major * (31 + minor) * (31 + patch) * (31 + preReleaseHash or 1)
        assertEquals(0, Version(0, 0, 0).hashCode())
        assertEquals(1 * 33 * 34, Version(1, 2, 3).hashCode())
        assertEquals(2 * 31 * 31, Version(2, 0, 0).hashCode())
        assertEquals(1 * 32 * 31, Version(1, 1, 0).hashCode())
        assertEquals(1 * 31 * 32, Version(1, 0, 1).hashCode())
        assertEquals(5 * 36 * 37, Version(5, 5, 6).hashCode())
        assertEquals(1 * 33 * 34 * (31 + "alpha".hashCode()), Version(1, 2, 3, "alpha").hashCode())
        assertEquals(3 * 31 * 31 * (31 + "a.1".hashCode()), Version(3, 0, 0, "a.1").hashCode())
        assertEquals(Version(1, 2, 3, "alpha").hashCode(), Version(1, 2, 3, "alpha", "b").hashCode())
        assertNotEquals(Version(1, 2, 3).hashCode(), Version(1, 2, 4).hashCode())
        assertNotEquals(Version(1, 2, 3).hashCode(), Version(1, 2, 3, "a").hashCode())
    }

    @Test
    fun usableInHashSets() {
        val set = hashSetOf(Version(1, 0, 0), Version(1, 0, 0, null, "x"), Version(1, 0, 1))
        assertEquals(2, set.size)
        assertTrue(Version(1, 0, 1) in set)
    }

    @Test
    fun satisfiesExtensions() {
        val range = ">=1.0.0 <2.0.0".toConstraint()
        val other = "^3.0.0".toConstraint()
        assertTrue(Version(1, 5, 0) satisfies range)
        assertFalse(Version(2, 0, 0) satisfies range)
        assertTrue(Version(1, 5, 0) satisfiesAny listOf(range, other))
        assertTrue(Version(3, 5, 0) satisfiesAny listOf(range, other))
        assertFalse(Version(2, 5, 0) satisfiesAny listOf(range, other))
        assertFalse(Version(2, 5, 0) satisfiesAny emptyList())
        assertFalse(Version(1, 5, 0) satisfiesAll listOf(range, other))
        assertTrue(Version(1, 5, 0) satisfiesAll listOf(range, ">=1.2.0".toConstraint()))
        assertFalse(Version(1, 1, 0) satisfiesAll listOf(range, ">=1.2.0".toConstraint()))
        assertTrue(Version(1, 1, 0) satisfiesAll emptyList())
        assertNotNull(range)
    }
}
