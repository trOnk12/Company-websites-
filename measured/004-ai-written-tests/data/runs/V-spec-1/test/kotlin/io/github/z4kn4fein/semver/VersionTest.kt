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
    fun `constructor defaults to zero`() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals("0.0.0", v.toString())
    }

    @Test
    fun `min is 0 0 0`() {
        assertEquals(Version(0, 0, 0), Version.min)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun `constructor stores all parts`() {
        val v = Version(1, 2, 3, "beta.2", "b5")
        assertEquals("1.2.3-beta.2+b5", v.toString())
        assertEquals("beta.2", v.preRelease)
        assertEquals("b5", v.buildMetadata)
    }

    @Test
    fun `constructor rejects negative numbers`() {
        assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }
        assertFailsWith<VersionFormatException> { Version(0, -1, 0) }
        assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
    }

    @Test
    fun `constructor rejects invalid pre-release`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a.") }
    }

    @Test
    fun `isStable needs positive major and no pre-release`() {
        assertTrue(Version(1, 0, 0).isStable)
        assertTrue(Version(2, 3, 4, buildMetadata = "x").isStable)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(0, 0, 0).isStable)
        assertFalse(Version(1, 0, 0, "alpha").isStable)
    }

    @Test
    fun `isPreRelease reflects the pre-release part`() {
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(1, 0, 0, buildMetadata = "b").isPreRelease)
    }

    @Test
    fun `destructuring gives all components`() {
        val (major, minor, patch, pre, build) = "1.2.3-rc.1+b".toVersion()
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc.1", pre)
        assertEquals("b", build)
        val (_, _, _, pre2, build2) = "1.2.3".toVersion()
        assertNull(pre2)
        assertNull(build2)
    }

    @Test
    fun `copy without arguments keeps everything`() {
        val v = "1.2.3-rc.1+b".toVersion()
        val c = v.copy()
        assertEquals("1.2.3-rc.1+b", c.toString())
    }

    @Test
    fun `copy changes only the given parts`() {
        val v = "1.2.3-rc.1+b".toVersion()
        assertEquals("9.2.3-rc.1+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-rc.1+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-rc.1+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-beta+b", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3-rc.1+other", v.copy(buildMetadata = "other").toString())
    }

    @Test
    fun `copy can remove pre-release and build`() {
        val v = "1.2.3-rc.1+b".toVersion()
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-rc.1", v.copy(buildMetadata = null).toString())
    }

    @Test
    fun `copy does not change the original`() {
        val v = "1.2.3-rc.1+b".toVersion()
        v.copy(major = 5, preRelease = null, buildMetadata = null)
        assertEquals("1.2.3-rc.1+b", v.toString())
    }

    @Test
    fun `copy validates its arguments`() {
        val v = Version(1, 0, 0)
        assertFailsWith<VersionFormatException> { v.copy(major = -1) }
        assertFailsWith<VersionFormatException> { v.copy(preRelease = "01") }
    }

    @Test
    fun `equals and hashCode agree for equal versions`() {
        val a = "1.2.3-alpha.1".toVersion()
        val b = Version(1, 2, 3, "alpha.1")
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(Version(0, 0, 0).hashCode(), Version.min.hashCode())
    }

    @Test
    fun `build metadata does not affect equality or hash`() {
        val a = "1.0.0+a".toVersion()
        val b = "1.0.0+b".toVersion()
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals("1.0.0-rc+x".toVersion(), "1.0.0-rc".toVersion())
    }

    @Test
    fun `different versions are not equal`() {
        assertNotEquals(Version(1, 0, 0), Version(2, 0, 0))
        assertNotEquals(Version(1, 0, 0), Version(1, 1, 0))
        assertNotEquals(Version(1, 0, 0), Version(1, 0, 1))
        assertNotEquals(Version(1, 0, 0), Version(1, 0, 0, "alpha"))
        assertNotEquals(Version(1, 0, 0, "alpha"), Version(1, 0, 0, "beta"))
    }

    @Test
    fun `equals handles other types and null`() {
        val v = Version(1, 0, 0)
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.0.0"))
        assertFalse(v.equals(1))
    }

    @Test
    fun `toString omits missing parts`() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, buildMetadata = "b").toString())
        assertEquals("1.2.3-a+b", Version(1, 2, 3, "a", "b").toString())
    }

    @Test
    fun `versions can be used in sets and maps`() {
        val set = hashSetOf("1.0.0".toVersion(), "1.0.0+build".toVersion(), "1.0.1".toVersion())
        assertEquals(2, set.size)
        assertTrue("1.0.1".toVersion() in set)
    }
}
