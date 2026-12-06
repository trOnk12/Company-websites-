package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class VersionObjectTest {
    @Test
    fun defaultConstructorIsZero() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
    }

    @Test
    fun minIsZeroZeroZero() {
        assertEquals("0.0.0", Version.min.toString())
        assertTrue(Version.min < "0.0.1".toVersion())
        assertTrue(Version.min > "0.0.0-a".toVersion())
    }

    @Test
    fun constructorNamedArgs() {
        val v = Version(major = 3, preRelease = "rc.1", buildMetadata = "b")
        assertEquals("3.0.0-rc.1+b", v.toString())
    }

    @Test
    fun negativeNumbersRejected() {
        assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }
        assertFailsWith<VersionFormatException> { Version(0, -1, 0) }
        assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
    }

    @Test
    fun invalidPreReleaseRejectedInConstructor() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "alpha..1") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a.") }
    }

    @Test
    fun isPreReleaseFlag() {
        assertTrue("1.0.0-a".toVersion().isPreRelease)
        assertFalse("1.0.0".toVersion().isPreRelease)
        assertFalse("1.0.0+b".toVersion().isPreRelease)
    }

    @Test
    fun isStableNeedsPositiveMajorAndNoPreRelease() {
        assertTrue("1.0.0".toVersion().isStable)
        assertTrue("2.3.4+b".toVersion().isStable)
        assertFalse("0.9.0".toVersion().isStable)
        assertFalse("1.0.0-rc.1".toVersion().isStable)
        assertFalse("0.0.0".toVersion().isStable)
        assertFalse("0.1.0-a".toVersion().isStable)
    }

    @Test
    fun destructuring() {
        val (major, minor, patch, pre, build) = "1.2.3-a.1+b".toVersion()
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("a.1", pre)
        assertEquals("b", build)
        val (_, _, _, p2, b2) = "1.2.3".toVersion()
        assertNull(p2)
        assertNull(b2)
    }

    @Test
    fun copyKeepsValuesByDefault() {
        val v = "1.2.3-a+b".toVersion()
        val c = v.copy()
        assertEquals("1.2.3-a+b", c.toString())
    }

    @Test
    fun copyOverridesIndividually() {
        val v = "1.2.3-a+b".toVersion()
        assertEquals("9.2.3-a+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-a+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-a+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-z+b", v.copy(preRelease = "z").toString())
        assertEquals("1.2.3-a+z", v.copy(buildMetadata = "z").toString())
    }

    @Test
    fun copyCanClearPreReleaseAndBuild() {
        val v = "1.2.3-a+b".toVersion()
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-a", v.copy(buildMetadata = null).toString())
    }

    @Test
    fun copyValidates() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(major = -1) }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(preRelease = "01") }
    }

    @Test
    fun equalsAndHashCodeIgnoreBuildMetadata() {
        val a = "1.2.3+one".toVersion()
        val b = "1.2.3+two".toVersion()
        val c = "1.2.3".toVersion()
        assertEquals(a, b)
        assertEquals(a, c)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(a.hashCode(), c.hashCode())
        assertEquals(0, a.compareTo(b))
    }

    @Test
    fun equalsDistinguishesCoreAndPreRelease() {
        val base = "1.2.3-a".toVersion()
        assertEquals(base, "1.2.3-a".toVersion())
        assertEquals(base.hashCode(), "1.2.3-a".toVersion().hashCode())
        assertNotEquals(base, "1.2.3-b".toVersion())
        assertNotEquals(base, "1.2.3".toVersion())
        assertNotEquals("1.2.3".toVersion(), "2.2.3".toVersion())
        assertNotEquals("1.2.3".toVersion(), "1.3.3".toVersion())
        assertNotEquals("1.2.3".toVersion(), "1.2.4".toVersion())
    }

    @Test
    fun equalsWithOtherTypes() {
        val v = "1.2.3".toVersion()
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.2.3"))
        assertTrue(v.equals(v))
    }

    @Test
    fun hashSetTreatsBuildVariantsAsSame() {
        val set = hashSetOf("1.0.0+a".toVersion(), "1.0.0+b".toVersion(), "1.0.1".toVersion())
        assertEquals(2, set.size)
    }

    @Test
    fun constructorAndParseAgree() {
        assertEquals(Version(1, 2, 3, "a.1", "b"), "1.2.3-a.1+b".toVersion())
    }

    @Test
    fun withoutSuffixesStripsPreReleaseAndBuild() {
        val v = "1.2.3-a.1+b".toVersion().withoutSuffixes()
        assertEquals("1.2.3", v.toString())
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
    }

    @Test
    fun immutableOriginalAfterOperations() {
        val v = "1.2.3-a.1+b".toVersion()
        v.nextMajor(); v.nextMinor(); v.nextPatch(); v.nextPreRelease(); v.withoutSuffixes(); v.copy(major = 5)
        assertEquals("1.2.3-a.1+b", v.toString())
        assertSame(v, v)
    }
}
