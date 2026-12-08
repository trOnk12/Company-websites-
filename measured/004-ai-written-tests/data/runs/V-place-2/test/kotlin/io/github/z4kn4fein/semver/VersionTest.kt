package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    @Test
    fun defaultConstructorIsZero() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals(Version.min, v)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun constructorWithAllParts() {
        val v = Version(1, 2, 3, "rc.1", "b7")
        assertEquals("1.2.3-rc.1+b7", v.toString())
    }

    @Test
    fun negativeNumbersAreRejected() {
        assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }
        assertFailsWith<VersionFormatException> { Version(0, -1, 0) }
        assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
    }

    @Test
    fun invalidPreReleaseIsRejected() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a b") }
    }

    @Test
    fun flags() {
        assertTrue(Version(1, 0, 0).isStable)
        assertFalse(Version(0, 9, 0).isStable)
        assertFalse(Version(1, 0, 0, "alpha").isStable)
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(1, 0, 0, buildMetadata = "x").isPreRelease)
        assertTrue(Version(1, 0, 0, buildMetadata = "x").isStable)
    }

    @Test
    fun copyKeepsAndOverrides() {
        val v = Version(1, 2, 3, "rc.1", "b")
        assertEquals("1.2.3-rc.1+b", v.copy().toString())
        assertEquals("9.2.3-rc.1+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-rc.1+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-rc.1+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-beta+b", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3-rc.1+z", v.copy(buildMetadata = "z").toString())
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
    }

    @Test
    fun copyValidates() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(major = -3) }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(preRelease = "01") }
    }

    @Test
    fun destructuring() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc", pre)
        assertEquals("b", build)
        val (_, _, _, pre2, build2) = Version(1, 2, 3)
        assertNull(pre2)
        assertNull(build2)
    }

    @Test
    fun equalityIgnoresBuildMetadata() {
        assertEquals(Version(1, 2, 3, "a", "x"), Version(1, 2, 3, "a", "y"))
        assertEquals(Version(1, 2, 3, null, "x").hashCode(), Version(1, 2, 3, null, "y").hashCode())
    }

    @Test
    fun equalityConsidersAllOtherParts() {
        assertNotEquals(Version(1, 2, 3), Version(2, 2, 3))
        assertNotEquals(Version(1, 2, 3), Version(1, 3, 3))
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 4))
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 3, "a"))
        assertNotEquals(Version(1, 2, 3, "a"), Version(1, 2, 3, "b"))
    }

    @Test
    fun equalsWithOtherTypesAndNull() {
        assertFalse(Version(1, 0, 0).equals(null))
        assertFalse(Version(1, 0, 0).equals("1.0.0"))
        assertTrue(Version(1, 0, 0).equals(Version(1, 0, 0)))
    }

    @Test
    fun equalVersionsHaveEqualHashCodes() {
        assertEquals("1.2.3-rc.1".toVersion().hashCode(), Version(1, 2, 3, "rc.1").hashCode())
    }

    @Test
    fun usableInHashSet() {
        val set = hashSetOf(Version(1, 2, 3), Version(1, 2, 3, null, "b"), Version(1, 2, 4))
        assertEquals(2, set.size)
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0, 2.0.0",
        "2.0.0, 2.1.0",
        "2.1.0, 2.1.1",
        "1.0.0-alpha, 1.0.0",
        "1.0.0-alpha, 1.0.0-alpha.1",
        "1.0.0-alpha.1, 1.0.0-alpha.beta",
        "1.0.0-alpha.beta, 1.0.0-beta",
        "1.0.0-beta, 1.0.0-beta.2",
        "1.0.0-beta.2, 1.0.0-beta.11",
        "1.0.0-beta.11, 1.0.0-rc.1",
        "1.0.0-rc.1, 1.0.0",
        "1.0.0-1, 1.0.0-alpha",
        "1.0.0-2, 1.0.0-10",
        "1.0.0-Alpha, 1.0.0-alpha",
        "0.9.9, 1.0.0-alpha",
        "1.9.0, 1.10.0",
        "1.0.9, 1.0.10",
    )
    fun lowerIsLessThanHigher(lower: String, higher: String) {
        val a = lower.toVersion()
        val b = higher.toVersion()
        assertTrue(a < b, "$a < $b")
        assertTrue(b > a, "$b > $a")
        assertTrue(a.compareTo(b) < 0)
        assertTrue(b.compareTo(a) > 0)
        assertNotEquals(a, b)
    }

    @Test
    fun compareToIsZeroForEqualAndIgnoresBuild() {
        assertEquals(0, Version(1, 2, 3).compareTo(Version(1, 2, 3)))
        assertEquals(0, Version(1, 2, 3, null, "a").compareTo(Version(1, 2, 3, null, "b")))
        assertEquals(0, Version(1, 2, 3, "rc.1", "a").compareTo(Version(1, 2, 3, "rc.1", "b")))
    }

    @Test
    fun sorting() {
        val sorted =
            listOf("1.0.0", "1.0.0-rc.1", "0.1.0", "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-beta.2", "1.0.0-beta.11", "2.0.0")
                .map { it.toVersion() }
                .shuffled(java.util.Random(7))
                .sorted()
                .map { it.toString() }
        assertEquals(
            listOf("0.1.0", "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0", "2.0.0"),
            sorted,
        )
    }

    @Test
    fun maxAndMinOf() {
        val versions = listOf("1.2.3", "1.10.0", "1.9.9").map { it.toVersion() }
        assertEquals("1.10.0", versions.max().toString())
        assertEquals("1.2.3", versions.min().toString())
    }

    @Test
    fun toStringFormats() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, null, "b").toString())
        assertEquals("1.2.3-a+b", Version(1, 2, 3, "a", "b").toString())
    }

    @Test
    fun preReleaseTrimmedWhenConstructing() {
        assertEquals("alpha.1", Version(1, 0, 0, " alpha.1 ").preRelease)
    }
}
