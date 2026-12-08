package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    @Test
    fun `parse full version`() {
        val v = Version.parse("1.2.3-alpha.1+build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertTrue(v.isPreRelease)
    }

    @Test
    fun `parse plain version has no suffixes`() {
        val v = "10.20.30".toVersion()
        assertEquals(Triple(10, 20, 30), Triple(v.major, v.minor, v.patch))
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertFalse(v.isPreRelease)
    }

    @Test
    fun `parse build metadata only`() {
        val v = "1.0.0+exp.sha.5114f85".toVersion()
        assertNull(v.preRelease)
        assertEquals("exp.sha.5114f85", v.buildMetadata)
    }

    @Test
    fun `parse hyphens inside identifiers`() {
        val v = "1.0.0-alpha-1.x-y+b-1".toVersion()
        assertEquals("alpha-1.x-y", v.preRelease)
        assertEquals("b-1", v.buildMetadata)
    }

    @Test
    fun `build metadata may have leading zeros and numeric parts`() {
        assertEquals("001.02", "1.0.0+001.02".toVersion().buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "v1.2.3", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.2.3-", "1.2.3+",
            "1.2.3-01", "1.2.3-a..b", "1.2.3-a.", "1.2.3-.a", "1.2.3+a..b", "1.2.3-a_b", "1.2.3+a_b",
            " 1.2.3", "1.2.3 ", "a.b.c", "1.2.x", "99999999999.0.0", "1.2.3-alpha beta",
        ],
    )
    fun `strict parse rejects invalid strings`(input: String) {
        assertFailsWith<VersionFormatException> { Version.parse(input) }
        assertNull(input.toVersionOrNull())
    }

    @Test
    fun `exception message names the input`() {
        val e = assertFailsWith<VersionFormatException> { "nope".toVersion() }
        assertTrue(e.message!!.contains("nope"))
    }

    @ParameterizedTest
    @CsvSource("1,1.0.0", "1.2,1.2.0", "v1,1.0.0", "v1.2,1.2.0", "v1.2.3,1.2.3", "1.2.3,1.2.3", "1-alpha,1.0.0-alpha", "v1.2+b,1.2.0+b")
    fun `loose parse fills missing parts`(input: String, expected: String) {
        assertEquals(expected, input.toVersion(strict = false).toString())
        assertEquals(expected, Version.parse(input, false).toString())
        assertEquals(expected, input.toVersionOrNull(false)?.toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "1.2.3.4", "vv1", "1.", ".1", "01", "x", "1.2.3-", "V1.0.0"])
    fun `loose parse rejects invalid strings`(input: String) {
        assertFailsWith<VersionFormatException> { input.toVersion(strict = false) }
        assertNull(input.toVersionOrNull(strict = false))
    }

    @Test
    fun `strict parse rejects v prefix but loose accepts it`() {
        assertNull("v1.2.3".toVersionOrNull())
        assertEquals(Version(1, 2, 3), "v1.2.3".toVersionOrNull(false))
    }

    @Test
    fun `constructor defaults to zero`() {
        assertEquals("0.0.0", Version().toString())
        assertEquals(Version.min, Version())
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun `constructor with all args`() {
        val v = Version(1, 2, 3, "rc.1", "b7")
        assertEquals("1.2.3-rc.1+b7", v.toString())
    }

    @Test
    fun `constructor rejects negative numbers`() {
        assertFailsWith<VersionFormatException> { Version(-1) }
        assertFailsWith<VersionFormatException> { Version(0, -1) }
        assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
    }

    @Test
    fun `constructor rejects invalid pre-release`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a b") }
    }

    @Test
    fun `isStable`() {
        assertTrue(Version(1).isStable)
        assertTrue(Version(1, buildMetadata = "x").isStable)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(1, preRelease = "alpha").isStable)
        assertFalse(Version.min.isStable)
    }

    @Test
    fun `copy keeps and overrides fields`() {
        val v = Version(1, 2, 3, "a", "b")
        val same = v.copy()
        assertEquals("1.2.3-a+b", same.toString())
        assertEquals("2.2.3-a+b", v.copy(major = 2).toString())
        assertEquals("1.5.3-a+b", v.copy(minor = 5).toString())
        assertEquals("1.2.9-a+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-z+b", v.copy(preRelease = "z").toString())
        assertEquals("1.2.3-a+q", v.copy(buildMetadata = "q").toString())
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
        assertEquals("1.2.3-a+b", v.toString())
    }

    @Test
    fun `copy validates`() {
        assertFailsWith<VersionFormatException> { Version(1).copy(minor = -2) }
        assertFailsWith<VersionFormatException> { Version(1).copy(preRelease = "a..b") }
    }

    @Test
    fun `destructuring`() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "a", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("a", pre)
        assertEquals("b", build)
        val (_, _, _, p2, b2) = Version(1)
        assertNull(p2)
        assertNull(b2)
    }

    @Test
    fun `toString round trips`() {
        listOf("0.0.0", "1.2.3", "1.2.3-alpha.1", "1.2.3+b", "1.2.3-a-b.2+x.y-z", "2147483647.2147483647.2147483647")
            .forEach { assertEquals(it, it.toVersion().toString()) }
    }

    @Test
    fun `compare by major minor patch`() {
        assertTrue(Version(2) > Version(1, 9, 9))
        assertTrue(Version(1, 2) > Version(1, 1, 9))
        assertTrue(Version(1, 1, 2) > Version(1, 1, 1))
        assertTrue(Version(1, 0, 0) < Version(2, 0, 0))
        assertTrue(Version(1, 1, 0) < Version(1, 2, 0))
        assertTrue(Version(1, 1, 1) < Version(1, 1, 2))
        assertEquals(0, Version(1, 2, 3).compareTo(Version(1, 2, 3)))
    }

    @Test
    fun `numeric components compare numerically not textually`() {
        assertTrue("1.10.0".toVersion() > "1.9.0".toVersion())
        assertTrue("1.0.10".toVersion() > "1.0.9".toVersion())
        assertTrue("10.0.0".toVersion() > "9.0.0".toVersion())
    }

    @Test
    fun `semver spec precedence chain`() {
        val chain =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
                "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        for (i in chain.indices) {
            for (j in chain.indices) {
                assertEquals(i.compareTo(j).coerceIn(-1, 1), chain[i].compareTo(chain[j]).coerceIn(-1, 1), "${chain[i]} vs ${chain[j]}")
            }
        }
    }

    @Test
    fun `pre-release is lower than release of same core`() {
        assertTrue("1.0.0-alpha".toVersion() < "1.0.0".toVersion())
        assertTrue("1.0.0".toVersion() > "1.0.0-zzz".toVersion())
        assertTrue("1.0.1-alpha".toVersion() > "1.0.0".toVersion())
    }

    @Test
    fun `build metadata is ignored in comparison and equality`() {
        val a = "1.0.0+a".toVersion()
        val b = "1.0.0+b".toVersion()
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a, "1.0.0".toVersion())
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun `equals`() {
        val v = Version(1, 2, 3, "a")
        assertEquals(v, Version(1, 2, 3, "a"))
        assertEquals(v, v)
        assertNotEquals(v, Version(1, 2, 3))
        assertNotEquals(v, Version(1, 2, 4, "a"))
        assertNotEquals<Any?>(v, "1.2.3-a")
        assertNotEquals<Any?>(v, null)
    }

    @Test
    fun `equal versions have equal hash codes`() {
        val pairs =
            listOf(
                Version(1, 2, 3) to Version(1, 2, 3, buildMetadata = "x"),
                Version(1, 2, 3, "a.1") to Version(1, 2, 3, "a.1", "m"),
                Version(0, 0, 0) to Version.min,
            )
        pairs.forEach { (x, y) ->
            assertEquals(x, y)
            assertEquals(x.hashCode(), y.hashCode())
        }
    }

    @Test
    fun `works in sets and sorting`() {
        assertEquals(1, setOf(Version(1, 0, 0), Version(1, 0, 0, buildMetadata = "z")).size)
        val sorted = listOf("2.0.0", "1.0.0-rc.1", "1.0.0", "0.9.0").map { it.toVersion() }.sorted()
        assertEquals(listOf("0.9.0", "1.0.0-rc.1", "1.0.0", "2.0.0"), sorted.map { it.toString() })
    }
}
