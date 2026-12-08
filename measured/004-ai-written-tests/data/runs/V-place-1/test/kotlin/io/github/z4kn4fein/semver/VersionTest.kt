package io.github.z4kn4fein.semver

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
        assertEquals("0.0.0", v.toString())
    }

    @Test
    fun minIsZero() {
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun constructorSetsAllFields() {
        val v = Version(1, 2, 3, "rc.1", "b5")
        assertEquals("1.2.3-rc.1+b5", v.toString())
    }

    @Test
    fun constructorRejectsNegativeNumbers() {
        assertFailsWith<VersionFormatException> { Version(major = -1) }
        assertFailsWith<VersionFormatException> { Version(minor = -1) }
        assertFailsWith<VersionFormatException> { Version(patch = -1) }
    }

    @Test
    fun negativeMessagesNameTheField() {
        assertEquals("The major number must be >= 0.", assertFailsWith<VersionFormatException> { Version(major = -1) }.message)
        assertEquals("The minor number must be >= 0.", assertFailsWith<VersionFormatException> { Version(minor = -1) }.message)
        assertEquals("The patch number must be >= 0.", assertFailsWith<VersionFormatException> { Version(patch = -1) }.message)
    }

    @Test
    fun constructorValidatesPreRelease() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
    }

    @Test
    fun isStable() {
        assertTrue(Version(1, 0, 0).isStable)
        assertTrue(Version(1, 2, 3, buildMetadata = "x").isStable)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(0, 0, 0).isStable)
        assertFalse(Version(1, 0, 0, "alpha").isStable)
    }

    @Test
    fun isPreRelease() {
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(1, 0, 0, buildMetadata = "x").isPreRelease)
    }

    @Test
    fun destructuring() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "a", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("a", pre)
        assertEquals("b", build)
    }

    @Test
    fun copyKeepsValuesByDefault() {
        val v = Version(1, 2, 3, "a.1", "b")
        val c = v.copy()
        assertEquals("1.2.3-a.1+b", c.toString())
    }

    @Test
    fun copyChangesEachField() {
        val v = Version(1, 2, 3, "a", "b")
        assertEquals("9.2.3-a+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-a+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-a+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-z+b", v.copy(preRelease = "z").toString())
        assertEquals("1.2.3-a+z", v.copy(buildMetadata = "z").toString())
    }

    @Test
    fun copyCanClearPreReleaseAndBuild() {
        val v = Version(1, 2, 3, "a", "b")
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
    }

    @Test
    fun copyDoesNotChangeOriginal() {
        val v = Version(1, 2, 3)
        v.copy(major = 5)
        assertEquals("1.2.3", v.toString())
    }

    @Test
    fun comparisonByNumbers() {
        assertTrue(Version(2, 0, 0) > Version(1, 9, 9))
        assertTrue(Version(1, 3, 0) > Version(1, 2, 9))
        assertTrue(Version(1, 2, 4) > Version(1, 2, 3))
        assertTrue(Version(1, 2, 3) < Version(1, 2, 4))
        assertTrue(Version(1, 2, 3) < Version(1, 3, 0))
        assertTrue(Version(1, 9, 9) < Version(2, 0, 0))
    }

    @Test
    fun numbersAreComparedNumericallyNotAsText() {
        assertTrue("1.10.0".toVersion() > "1.9.0".toVersion())
        assertTrue("1.0.10".toVersion() > "1.0.9".toVersion())
        assertTrue("10.0.0".toVersion() > "9.0.0".toVersion())
    }

    @Test
    fun specPrecedenceOrder() {
        val ordered =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
                "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        for (i in 0 until ordered.size - 1) {
            assertTrue(ordered[i] < ordered[i + 1], "${ordered[i]} < ${ordered[i + 1]}")
            assertTrue(ordered[i + 1] > ordered[i])
        }
        assertEquals(ordered, ordered.shuffled(kotlin.random.Random(7)).sorted())
    }

    @Test
    fun preReleaseIsLowerThanRelease() {
        assertTrue("1.0.0-rc.1".toVersion() < "1.0.0".toVersion())
        assertTrue("1.0.0".toVersion() > "1.0.0-rc.1".toVersion())
    }

    @Test
    fun preReleaseOfLowerNumberIsStillLowerThanHigherRelease() {
        assertTrue("1.0.0-zzz".toVersion() < "1.0.1-aaa".toVersion())
    }

    @Test
    fun buildMetadataIsIgnoredInComparison() {
        val a = Version(1, 2, 3, buildMetadata = "a")
        val b = Version(1, 2, 3, buildMetadata = "b")
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a, Version(1, 2, 3))
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(a.hashCode(), Version(1, 2, 3).hashCode())
    }

    @Test
    fun equalsBasics() {
        val v = Version(1, 2, 3, "a")
        assertEquals(v, v)
        assertEquals(v, Version(1, 2, 3, "a"))
        assertNotEquals(v, Version(1, 2, 3, "b"))
        assertNotEquals(v, Version(1, 2, 3))
        assertNotEquals(v, Version(1, 2, 4, "a"))
        assertNotEquals<Any?>(v, "1.2.3-a")
        assertNotEquals<Any?>(v, null)
    }

    @Test
    fun equalVersionsHaveEqualHashCodes() {
        listOf("1.2.3", "1.2.3-a.1", "0.0.0", "4.5.6-rc.1+x").forEach {
            assertEquals(it.toVersion().hashCode(), it.toVersion().hashCode())
        }
        assertEquals("1.2.3-a.1".toVersion().hashCode(), Version(1, 2, 3, "a.1", "other").hashCode())
    }

    @Test
    fun worksAsMapKeyIgnoringBuild() {
        val map = hashMapOf(Version(1, 0, 0, buildMetadata = "x") to "found")
        assertEquals("found", map[Version(1, 0, 0, buildMetadata = "y")])
    }

    @Test
    fun maxMinOnCollections() {
        val vs = listOf("1.0.0", "2.0.0-rc.1", "1.5.0").map { it.toVersion() }
        assertEquals("2.0.0-rc.1", vs.max().toString())
        assertEquals("1.0.0", vs.min().toString())
    }

    @Test
    fun emptyPreReleaseStringBecomesZero() {
        // documented-by-code behaviour: a blank pre-release is replaced with "0"
        assertEquals("1.0.0-0", Version(1, 0, 0, "").toString())
    }
}
