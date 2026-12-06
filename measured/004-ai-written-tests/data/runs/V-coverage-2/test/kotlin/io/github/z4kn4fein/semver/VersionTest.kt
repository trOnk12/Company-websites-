package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    @Test
    fun constructorDefaults() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals(Version.min, v)
        assertEquals("0.0.0", v.toString())
    }

    @Test
    fun constructorWithAllParts() {
        val v = Version(1, 2, 3, "alpha.1", "build.5")
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertTrue(v.isPreRelease)
    }

    @Test
    fun constructorRejectsNegativeNumbers() {
        assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }
        assertFailsWith<VersionFormatException> { Version(0, -1, 0) }
        assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
    }

    @Test
    fun constructorRejectsInvalidPreRelease() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
    }

    @Test
    fun stableAndPreReleaseFlags() {
        assertTrue(Version(1, 0, 0).isStable)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(1, 0, 0, "rc").isStable)
        assertTrue(Version(1, 0, 0, "rc").isPreRelease)
    }

    @Test
    fun copyKeepsAndOverrides() {
        val v = Version(1, 2, 3, "beta", "b1")
        assertEquals("1.2.3-beta+b1", v.copy().toString())
        assertEquals("2.2.3-beta+b1", v.copy(major = 2).toString())
        assertEquals("1.5.3-beta+b1", v.copy(minor = 5).toString())
        assertEquals("1.2.9-beta+b1", v.copy(patch = 9).toString())
        assertEquals("1.2.3-gamma+b1", v.copy(preRelease = "gamma").toString())
        assertEquals("1.2.3-beta+b2", v.copy(buildMetadata = "b2").toString())
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
    }

    @Test
    fun destructuring() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc.1", "meta")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc.1", pre)
        assertEquals("meta", build)
    }

    @Test
    fun parseStrictValid() {
        val v = Version.parse("1.2.3-alpha.1+build.2")
        assertEquals(Version(1, 2, 3, "alpha.1", "build.2"), v)
        assertEquals("build.2", v.buildMetadata)
        assertEquals("1.0.0", "1.0.0".toVersion().toString())
        assertEquals("1.0.0+meta", "1.0.0+meta".toVersion().toString())
        assertEquals("1.0.0-x-y-z.--", "1.0.0-x-y-z.--".toVersion().toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "v1.2.3", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "1.2.3-", "1.2.3-01",
            "1.2.3-a..b", "1.2.3+", "1.2.3-a_b", "a.b.c", "1.2.3 ", " 1.2.3", "99999999999.0.0",
            "1.99999999999.0", "1.0.99999999999",
        ],
    )
    fun parseStrictInvalid(input: String) {
        assertFailsWith<VersionFormatException> { Version.parse(input) }
        assertNull(input.toVersionOrNull())
        assertFailsWith<VersionFormatException> { input.toVersion() }
    }

    @ParameterizedTest
    @CsvSource(
        "1,1.0.0",
        "1.2,1.2.0",
        "v1,1.0.0",
        "v1.2,1.2.0",
        "v1.2.3,1.2.3",
        "1.2.3-alpha+b,1.2.3-alpha+b",
        "1-alpha,1.0.0-alpha",
        "1.2+meta,1.2.0+meta",
    )
    fun parseLoose(
        input: String,
        expected: String,
    ) {
        assertEquals(expected, Version.parse(input, strict = false).toString())
        assertEquals(expected, input.toVersion(strict = false).toString())
        assertEquals(expected, input.toVersionOrNull(strict = false).toString())
        if (input != expected) assertFailsWith<VersionFormatException> { Version.parse(input) }
    }

    @Test
    fun parseLooseInvalid() {
        assertFailsWith<VersionFormatException> { Version.parse("abc", strict = false) }
        assertFailsWith<VersionFormatException> { Version.parse("99999999999", strict = false) }
        assertNull("".toVersionOrNull(strict = false))
    }

    @Test
    fun toVersionOrNullValid() {
        assertNotNull("1.2.3".toVersionOrNull())
    }

    @Test
    fun compareNumbers() {
        assertTrue(Version(2, 0, 0) > Version(1, 9, 9))
        assertTrue(Version(1, 0, 0) < Version(2, 0, 0))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 9))
        assertTrue(Version(1, 1, 0) < Version(1, 2, 0))
        assertTrue(Version(1, 1, 2) > Version(1, 1, 1))
        assertTrue(Version(1, 1, 1) < Version(1, 1, 2))
        assertEquals(0, Version(1, 1, 1).compareTo(Version(1, 1, 1)))
    }

    @Test
    fun comparePreRelease() {
        assertTrue("1.0.0-alpha".toVersion() < "1.0.0".toVersion())
        assertTrue("1.0.0".toVersion() > "1.0.0-alpha".toVersion())
        assertTrue("1.0.0-alpha".toVersion() < "1.0.0-alpha.1".toVersion())
        assertTrue("1.0.0-alpha.1".toVersion() < "1.0.0-alpha.beta".toVersion())
        assertTrue("1.0.0-alpha.beta".toVersion() < "1.0.0-beta".toVersion())
        assertTrue("1.0.0-beta".toVersion() < "1.0.0-beta.2".toVersion())
        assertTrue("1.0.0-beta.2".toVersion() < "1.0.0-beta.11".toVersion())
        assertTrue("1.0.0-beta.11".toVersion() < "1.0.0-rc.1".toVersion())
        assertTrue("1.0.0-rc.1".toVersion() < "1.0.0".toVersion())
        assertTrue("1.0.0-2".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-a".toVersion() > "1.0.0-2".toVersion())
        assertTrue("1.0.0-b".toVersion() > "1.0.0-a".toVersion())
    }

    @Test
    fun equalsAndHashCode() {
        val a = Version(1, 2, 3, "alpha", "x")
        val b = Version(1, 2, 3, "alpha", "y")
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(Version(1, 2, 3).hashCode(), Version(1, 2, 3).hashCode())
        assertNotEquals(a, Version(1, 2, 3))
        assertNotEquals<Any?>(a, null)
        assertNotEquals<Any?>(a, "1.2.3-alpha")
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 4))
        assertEquals(setOf(Version(1, 0, 0)), setOf(Version(1, 0, 0), Version(1, 0, 0, null, "m")))
    }

    @Test
    fun toStringVariants() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-pre", Version(1, 2, 3, "pre").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, null, "b").toString())
        assertEquals("1.2.3-pre+b", Version(1, 2, 3, "pre", "b").toString())
    }

    @Test
    fun preReleaseBlankBecomesZero() {
        assertEquals("0", Version(1, 0, 0, " ").preRelease)
        assertEquals("a.b", Version(1, 0, 0, " a.b ").preRelease)
    }

    @Test
    fun satisfiesExtensions() {
        val v = "1.5.0".toVersion()
        val c1 = ">=1.0.0".toConstraint()
        val c2 = "<1.2.0".toConstraint()
        assertTrue(v satisfies c1)
        assertFalse(v satisfies c2)
        assertFalse(v satisfiesAll listOf(c1, c2))
        assertTrue(v satisfiesAll listOf(c1, c1))
        assertTrue(v satisfiesAny listOf(c1, c2))
        assertFalse(v satisfiesAny listOf(c2))
        assertTrue(v satisfiesAll emptyList())
        assertFalse(v satisfiesAny emptyList())
    }

    @Test
    fun withoutSuffixes() {
        assertEquals("1.2.3", Version(1, 2, 3, "a", "b").withoutSuffixes().toString())
    }

    @Test
    fun versionFormatExceptionMessage() {
        val e = VersionFormatException("boom")
        assertEquals("boom", e.message)
        assertEquals("Invalid version: x", assertFailsWith<VersionFormatException> { "x".toVersion() }.message)
    }
}
