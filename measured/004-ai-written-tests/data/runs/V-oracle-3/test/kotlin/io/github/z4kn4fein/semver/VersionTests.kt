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

class VersionTests {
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
    fun minIsZeroZeroZero() {
        assertEquals(Version(0, 0, 0), Version.min)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun constructorSetsAllProperties() {
        val v = Version(1, 2, 3, "alpha.1", "build.7")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.7", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.7", v.toString())
    }

    @Test
    fun constructorWithNamedArguments() {
        val v = Version(minor = 4, preRelease = "rc")
        assertEquals("0.4.0-rc", v.toString())
    }

    @Test
    fun negativeNumbersAreRejected() {
        assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }
        assertFailsWith<VersionFormatException> { Version(0, -1, 0) }
        assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
    }

    @Test
    fun invalidPreReleaseInConstructorIsRejected() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "alpha.") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, ".alpha") }
    }

    @Test
    fun validPreReleaseInConstructor() {
        assertEquals("0", Version(1, 0, 0, "0").preRelease)
        assertEquals("a-b.1", Version(1, 0, 0, "a-b.1").preRelease)
        assertEquals("0A.is.legal", Version(1, 0, 0, "0A.is.legal").preRelease)
    }

    @Test
    fun isPreRelease() {
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(1, 0, 0, buildMetadata = "b").isPreRelease)
    }

    @Test
    fun isStableRequiresPositiveMajorAndNoPreRelease() {
        assertTrue(Version(1, 0, 0).isStable)
        assertTrue(Version(3, 2, 1, buildMetadata = "b").isStable)
        assertFalse(Version(0, 9, 9).isStable)
        assertFalse(Version(1, 0, 0, "rc.1").isStable)
        assertFalse(Version(0, 1, 0, "rc.1").isStable)
        assertFalse(Version.min.isStable)
    }

    @Test
    fun destructuring() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc.1", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc.1", pre)
        assertEquals("b", build)

        val (_, _, _, pre2, build2) = Version(1, 2, 3)
        assertNull(pre2)
        assertNull(build2)
    }

    @Test
    fun copyWithoutArgumentsIsEqual() {
        val v = Version(1, 2, 3, "rc.1", "b")
        val c = v.copy()
        assertEquals(v, c)
        assertEquals("1.2.3-rc.1+b", c.toString())
    }

    @Test
    fun copyChangesOnlyRequestedFields() {
        val v = Version(1, 2, 3, "rc.1", "b")
        assertEquals("9.2.3-rc.1+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-rc.1+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-rc.1+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-beta+b", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3-rc.1+z", v.copy(buildMetadata = "z").toString())
    }

    @Test
    fun copyCanRemoveSuffixes() {
        val v = Version(1, 2, 3, "rc.1", "b")
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-rc.1", v.copy(buildMetadata = null).toString())
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
    }

    @Test
    fun copyDoesNotModifyOriginal() {
        val v = Version(1, 2, 3, "rc.1", "b")
        v.copy(major = 7, preRelease = null, buildMetadata = null)
        assertEquals("1.2.3-rc.1+b", v.toString())
    }

    @Test
    fun copyValidatesArguments() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(major = -1) }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(preRelease = "01") }
    }

    @Test
    fun toStringFormats() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, buildMetadata = "b").toString())
        assertEquals("1.2.3-a+b", Version(1, 2, 3, "a", "b").toString())
    }

    // ---- precedence (semver 2.0.0 section 11) ----

    @Test
    fun precedenceMajorMinorPatchAreComparedNumerically() {
        assertTrue(Version(1, 0, 0) < Version(2, 0, 0))
        assertTrue(Version(2, 0, 0) < Version(2, 1, 0))
        assertTrue(Version(2, 1, 0) < Version(2, 1, 1))
        // numerically, not lexically
        assertTrue(Version(2, 0, 0) < Version(10, 0, 0))
        assertTrue(Version(1, 2, 0) < Version(1, 10, 0))
        assertTrue(Version(1, 0, 2) < Version(1, 0, 10))
        assertTrue(Version(2, 0, 0) > Version(1, 99, 99))
    }

    @Test
    fun precedenceExampleChainFromSpec() {
        val chain = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta", "1.0.0-beta.2",
            "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
        ).map { it.toVersion() }
        for (i in chain.indices) {
            for (j in chain.indices) {
                assertEquals(i.compareTo(j).sign(), chain[i].compareTo(chain[j]).sign(), "${chain[i]} vs ${chain[j]}")
            }
        }
        assertEquals(chain, chain.shuffled(kotlin.random.Random(42)).sorted())
        assertEquals(chain, chain.reversed().sorted())
    }

    @Test
    fun releaseOutranksPreReleaseOfSameCore() {
        assertTrue(Version(1, 0, 0, "rc.1") < Version(1, 0, 0))
        assertTrue(Version(1, 0, 0) > Version(1, 0, 0, "rc.1"))
        assertTrue(Version(1, 0, 0, "zzz") < Version(1, 0, 0))
    }

    @Test
    fun corePrecedesPreReleaseTag() {
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 1, "alpha"))
        assertTrue(Version(1, 0, 0, "zzz") < Version(1, 0, 1))
        assertTrue(Version(1, 0, 0, "zzz") < Version(1, 0, 1, "0"))
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0-1, 1.0.0-2",
        "1.0.0-2, 1.0.0-10",
        "1.0.0-9, 1.0.0-10",
        "1.0.0-1, 1.0.0-alpha",
        "1.0.0-99999, 1.0.0-a",
        "1.0.0-alpha, 1.0.0-beta",
        "1.0.0-Alpha, 1.0.0-alpha",
        "1.0.0-alpha, 1.0.0-alpha.1",
        "1.0.0-alpha.1, 1.0.0-alpha.2",
        "1.0.0-alpha.2, 1.0.0-alpha.10",
        "1.0.0-alpha.1, 1.0.0-alpha.beta",
        "1.0.0-alpha.beta, 1.0.0-alpha.gamma",
        "1.0.0-alpha.1.1, 1.0.0-alpha.1.2",
        "1.0.0-1.0, 1.0.0-1.0.0",
        "1.0.0-a-b, 1.0.0-a-c",
        "1.0.0-0A, 1.0.0-0B",
        "1.0.0-rc.1, 1.0.0-rc.1.0",
        "1.0.0-alpha1, 1.0.0-alpha2",
        "1.0.0-alpha10, 1.0.0-alpha2",
    )
    fun preReleasePrecedence(lower: String, higher: String) {
        // note: the last row intentionally lists alpha10 < alpha2 (ASCII ordering of alphanumeric identifiers)
        val a = lower.toVersion()
        val b = higher.toVersion()
        assertTrue(a < b, "$a should be < $b")
        assertTrue(b > a, "$b should be > $a")
        assertEquals(-1, a.compareTo(b).sign())
        assertEquals(1, b.compareTo(a).sign())
        assertNotEquals(a, b)
    }

    @Test
    fun buildMetadataIsIgnoredInPrecedence() {
        val a = "1.0.0+build.1".toVersion()
        val b = "1.0.0+build.2".toVersion()
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a, "1.0.0".toVersion())
        assertEquals("1.0.0-rc.1+a".toVersion(), "1.0.0-rc.1+b".toVersion())
        assertEquals(0, "1.0.0-rc.1+a".toVersion().compareTo("1.0.0-rc.1".toVersion()))
    }

    @Test
    fun equalVersionsHaveEqualHashCodes() {
        val pairs = listOf(
            Version(1, 2, 3) to Version(1, 2, 3, buildMetadata = "x"),
            Version(1, 2, 3, "rc.1") to Version(1, 2, 3, "rc.1", "y"),
            Version(0, 0, 0) to Version.min,
            Version(0, 5, 0, "a") to "0.5.0-a+z".toVersion(),
        )
        for ((a, b) in pairs) {
            assertEquals(a, b)
            assertEquals(a.hashCode(), b.hashCode())
        }
    }

    @Test
    fun hashCodeIsStable() {
        val v = Version(3, 4, 5, "rc.2")
        assertEquals(v.hashCode(), v.hashCode())
        assertEquals(v.hashCode(), Version(3, 4, 5, "rc.2").hashCode())
    }

    @Test
    fun usableInHashSetAndMap() {
        val set = hashSetOf(Version(1, 0, 0), Version(1, 0, 0, buildMetadata = "b"), Version(1, 0, 1))
        assertEquals(2, set.size)
        val map = hashMapOf(Version(1, 2, 3, "rc") to "x")
        assertEquals("x", map["1.2.3-rc+meta".toVersion()])
    }

    @Test
    fun equalsHandlesOtherTypes() {
        val v = Version(1, 0, 0)
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.0.0"))
        assertFalse(v.equals(1))
        assertTrue(v == v)
    }

    @Test
    fun equalsDiffersOnEachComponent() {
        val base = Version(1, 2, 3, "rc.1")
        assertNotEquals(base, Version(2, 2, 3, "rc.1"))
        assertNotEquals(base, Version(1, 3, 3, "rc.1"))
        assertNotEquals(base, Version(1, 2, 4, "rc.1"))
        assertNotEquals(base, Version(1, 2, 3, "rc.2"))
        assertNotEquals(base, Version(1, 2, 3))
    }

    @Test
    fun compareToIsAntisymmetricAndTransitiveOnSample() {
        val versions = listOf(
            "0.0.0", "0.0.1", "0.1.0", "1.0.0-0", "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-1", "1.0.0",
            "1.0.1-rc.1", "1.0.1", "1.1.0", "2.0.0-x", "2.0.0", "10.0.0",
        ).map { it.toVersion() }
        for (a in versions) for (b in versions) {
            assertEquals(a.compareTo(b).sign(), -b.compareTo(a).sign())
            for (c in versions) {
                if (a <= b && b <= c) assertTrue(a <= c)
            }
        }
    }

    @Test
    fun sortingMixedList() {
        val sorted = listOf("2.0.0", "1.0.0-rc.1", "1.0.0", "1.10.0", "1.2.0", "0.9.0", "1.0.0-alpha")
            .map { it.toVersion() }.sorted().map { it.toString() }
        assertEquals(listOf("0.9.0", "1.0.0-alpha", "1.0.0-rc.1", "1.0.0", "1.2.0", "1.10.0", "2.0.0"), sorted)
    }

    @Test
    fun maxAndMinOfCollection() {
        val versions = listOf("1.0.0", "2.0.0-rc.1", "1.5.0").map { it.toVersion() }
        assertEquals("2.0.0-rc.1", versions.max().toString())
        assertEquals("1.0.0", versions.min().toString())
    }

    private fun Int.sign(): Int = if (this > 0) 1 else if (this < 0) -1 else 0
}
