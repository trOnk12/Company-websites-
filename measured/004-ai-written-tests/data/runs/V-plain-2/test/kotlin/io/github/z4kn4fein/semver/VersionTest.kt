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
    // ---------- construction ----------

    @Test
    fun `default constructor gives 0 0 0`() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals("0.0.0", v.toString())
    }

    @Test
    fun `constructor keeps every part`() {
        val v = Version(1, 2, 3, "alpha.1", "build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
    }

    @Test
    fun `named arguments can be skipped`() {
        assertEquals("0.5.0", Version(minor = 5).toString())
        assertEquals("0.0.0-x", Version(preRelease = "x").toString())
        assertEquals("0.0.0+m", Version(buildMetadata = "m").toString())
    }

    @Test
    fun `min is 0 0 0`() {
        assertEquals(Version(0, 0, 0), Version.min)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun `negative numbers are rejected`() {
        val major = assertFailsWith<VersionFormatException> { Version(major = -1) }
        assertEquals("The major number must be >= 0.", major.message)
        val minor = assertFailsWith<VersionFormatException> { Version(minor = -1) }
        assertEquals("The minor number must be >= 0.", minor.message)
        val patch = assertFailsWith<VersionFormatException> { Version(patch = -1) }
        assertEquals("The patch number must be >= 0.", patch.message)
    }

    @Test
    fun `blank pre-release becomes 0`() {
        assertEquals("0", Version(1, 0, 0, "").preRelease)
        assertEquals("0", Version(1, 0, 0, "   ").preRelease)
        assertTrue(Version(1, 0, 0, "").isPreRelease)
    }

    @Test
    fun `pre-release is trimmed`() {
        assertEquals("alpha.1", Version(1, 0, 0, "  alpha.1 ").preRelease)
    }

    @ParameterizedTest
    @ValueSource(strings = ["a..b", ".a", "a.", "01", "a.01", "a_b", "a b", "é", "a+b"])
    fun `invalid pre-release in constructor throws`(pre: String) {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, pre) }
    }

    @Test
    fun `pre-release error messages name the problem`() {
        val empty = assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertEquals("Pre-release identity contains an empty part. (a..b)", empty.message)
        val zero = assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a.01") }
        assertEquals("Pre-release part '01' is numeric but contains a leading zero. (a.01)", zero.message)
        val bad = assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
        assertEquals("Pre-release part 'a_b' contains an invalid character. (a_b)", bad.message)
    }

    @Test
    fun `zero and hyphen pre-release parts are valid`() {
        assertEquals("0", Version(1, 0, 0, "0").preRelease)
        assertEquals("-", Version(1, 0, 0, "-").preRelease)
        assertEquals("0a.a-b.10", Version(1, 0, 0, "0a.a-b.10").preRelease)
    }

    // ---------- flags ----------

    @Test
    fun `isPreRelease reflects the pre-release part`() {
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(1, 0, 0, buildMetadata = "b").isPreRelease)
    }

    @Test
    fun `isStable needs major above zero and no pre-release`() {
        assertTrue(Version(1, 0, 0).isStable)
        assertTrue(Version(2, 3, 4, buildMetadata = "b").isStable)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(1, 0, 0, "alpha").isStable)
        assertFalse(Version.min.isStable)
    }

    // ---------- parsing, strict ----------

    @Test
    fun `parse strict reads all parts`() {
        val v = Version.parse("1.2.3-alpha.1+build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
    }

    @Test
    fun `parse strict plain version`() {
        val v = Version.parse("10.20.30")
        assertEquals("10.20.30", v.toString())
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
    }

    @Test
    fun `parse strict build only and pre-release only`() {
        assertEquals("1.0.0+b-1.x", Version.parse("1.0.0+b-1.x").toString())
        assertEquals("1.0.0-rc.1", Version.parse("1.0.0-rc.1").toString())
        assertNull(Version.parse("1.0.0-rc.1").buildMetadata)
    }

    @Test
    fun `parse accepts hyphens inside pre-release and build`() {
        val v = Version.parse("1.0.0-alpha-beta.x-y+a-b.c-d")
        assertEquals("alpha-beta.x-y", v.preRelease)
        assertEquals("a-b.c-d", v.buildMetadata)
    }

    @Test
    fun `build metadata may have leading zeros`() {
        assertEquals("001", Version.parse("1.0.0+001").buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", " ", "1", "1.2", "1.2.3.4", "v1.2.3", "V1.2.3", "01.2.3", "1.02.3", "1.2.03",
            "1.2.3-", "1.2.3+", "1.2.3-+b", "1.2.3-01", "1.2.3-a..b", "1.2.3-a_b", "1.2.3+a_b",
            "1.2.3+a..b", " 1.2.3", "1.2.3 ", "1.2.3\n", "-1.2.3", "1.-2.3", "a.b.c", "1.2.x",
            "2147483648.0.0", "0.2147483648.0", "0.0.2147483648", "1.2.3-alpha.", "1.2.3+build.",
        ],
    )
    fun `parse strict rejects invalid input`(input: String) {
        val e = assertFailsWith<VersionFormatException> { Version.parse(input) }
        assertEquals("Invalid version: $input", e.message)
        assertNull(input.toVersionOrNull())
    }

    @Test
    fun `parse strict handles the largest int`() {
        assertEquals(Int.MAX_VALUE, Version.parse("2147483647.0.0").major)
    }

    // ---------- parsing, loose ----------

    @ParameterizedTest
    @CsvSource(
        "1,1.0.0",
        "1.2,1.2.0",
        "1.2.3,1.2.3",
        "v1,1.0.0",
        "v1.2,1.2.0",
        "v1.2.3,1.2.3",
        "v1.2-alpha,1.2.0-alpha",
        "1-alpha.1,1.0.0-alpha.1",
        "v1.2.3-alpha+build,1.2.3-alpha+build",
        "1+build,1.0.0+build",
        "0,0.0.0",
    )
    fun `parse loose fills missing parts`(input: String, expected: String) {
        assertEquals(expected, Version.parse(input, strict = false).toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "v", "vv1", "V1", "1.", "1..2", ".1", "01", "1.02", "1.2.3.4", "v-1", "1.x", "1.2.3-",
            "2147483648", " 1", "1 ", "1.2.3-01",
        ],
    )
    fun `parse loose rejects invalid input`(input: String) {
        assertFailsWith<VersionFormatException> { Version.parse(input, strict = false) }
        assertNull(input.toVersionOrNull(strict = false))
    }

    // ---------- string extensions ----------

    @Test
    fun `toVersion works like parse`() {
        assertEquals(Version(1, 2, 3, "a", "b"), "1.2.3-a+b".toVersion())
        assertEquals(Version(1, 2, 0), "v1.2".toVersion(strict = false))
        assertFailsWith<VersionFormatException> { "1.2".toVersion() }
        assertFailsWith<VersionFormatException> { "1.2".toVersion(strict = true) }
    }

    @Test
    fun `toVersionOrNull returns null instead of throwing`() {
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
        assertNull("1.2".toVersionOrNull())
        assertNull("nope".toVersionOrNull(strict = false))
        assertEquals(Version(1, 2, 0), "1.2".toVersionOrNull(strict = false))
    }

    @Test
    fun `VersionFormatException is a plain Exception with message`() {
        val e = VersionFormatException("boom")
        assertEquals("boom", e.message)
        assertTrue(e is Exception)
    }

    // ---------- toString ----------

    @ParameterizedTest
    @ValueSource(
        strings = [
            "0.0.0", "1.2.3", "1.2.3-alpha", "1.2.3-alpha.1.x-y", "1.2.3+build", "1.2.3-rc.1+build.7",
            "1.0.0-0", "1.0.0-0A", "10.200.3000",
        ],
    )
    fun `toString round trips`(s: String) {
        assertEquals(s, Version.parse(s).toString())
    }

    // ---------- copy ----------

    @Test
    fun `copy without arguments is equal and keeps build metadata`() {
        val v = Version(1, 2, 3, "alpha", "b")
        val c = v.copy()
        assertEquals(v, c)
        assertEquals("1.2.3-alpha+b", c.toString())
    }

    @Test
    fun `copy changes only given parts`() {
        val v = Version(1, 2, 3, "alpha", "b")
        assertEquals("9.2.3-alpha+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-alpha+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-alpha+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-beta+b", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3-alpha+z", v.copy(buildMetadata = "z").toString())
    }

    @Test
    fun `copy can remove pre-release and build metadata`() {
        val v = Version(1, 2, 3, "alpha", "b")
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-alpha", v.copy(buildMetadata = null).toString())
    }

    @Test
    fun `copy validates`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(major = -1) }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).copy(preRelease = "a..b") }
    }

    @Test
    fun `copy does not change the original`() {
        val v = Version(1, 2, 3)
        v.copy(major = 5)
        assertEquals("1.2.3", v.toString())
    }

    // ---------- destructuring ----------

    @Test
    fun `destructuring gives all five parts`() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc.1", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc.1", pre)
        assertEquals("b", build)
    }

    @Test
    fun `destructuring gives nulls when absent`() {
        val (_, _, _, pre, build) = Version(1, 2, 3)
        assertNull(pre)
        assertNull(build)
    }

    // ---------- comparison ----------

    @Test
    fun `spec precedence chain is strictly ascending`() {
        val chain =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta", "1.0.0-beta.2",
                "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        for (i in chain.indices) {
            for (j in chain.indices) {
                val expected = i.compareTo(j)
                assertEquals(expected, chain[i].compareTo(chain[j]).coerceIn(-1, 1), "${chain[i]} vs ${chain[j]}")
            }
        }
        assertEquals(chain, chain.shuffled().sorted())
    }

    @Test
    fun `numbers are compared numerically not as text`() {
        assertTrue(Version(2, 0, 0) < Version(10, 0, 0))
        assertTrue(Version(1, 2, 0) < Version(1, 10, 0))
        assertTrue(Version(1, 0, 2) < Version(1, 0, 10))
    }

    @Test
    fun `major beats minor beats patch`() {
        assertTrue(Version(2, 0, 0) > Version(1, 99, 99))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 99))
        assertTrue(Version(1, 1, 2) > Version(1, 1, 1))
        assertTrue(Version(1, 1, 1) < Version(1, 1, 2))
        assertTrue(Version(1, 1, 99) < Version(1, 2, 0))
        assertTrue(Version(1, 99, 99) < Version(2, 0, 0))
    }

    @Test
    fun `pre-release is lower than release of same numbers`() {
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 0))
        assertTrue(Version(1, 0, 0) > Version(1, 0, 0, "alpha"))
        assertTrue(Version(1, 0, 0, "zzz") < Version(1, 0, 1))
    }

    @Test
    fun `compareTo returns exactly one of 0 1 -1 for number differences`() {
        assertEquals(1, Version(2, 0, 0).compareTo(Version(1, 0, 0)))
        assertEquals(-1, Version(1, 0, 0).compareTo(Version(2, 0, 0)))
        assertEquals(1, Version(1, 2, 0).compareTo(Version(1, 1, 0)))
        assertEquals(-1, Version(1, 1, 0).compareTo(Version(1, 2, 0)))
        assertEquals(1, Version(1, 1, 2).compareTo(Version(1, 1, 1)))
        assertEquals(-1, Version(1, 1, 1).compareTo(Version(1, 1, 2)))
        assertEquals(-1, Version(1, 0, 0, "a").compareTo(Version(1, 0, 0)))
        assertEquals(1, Version(1, 0, 0).compareTo(Version(1, 0, 0, "a")))
        assertEquals(0, Version(1, 0, 0).compareTo(Version(1, 0, 0)))
    }

    @Test
    fun `build metadata is ignored in comparison`() {
        assertEquals(0, Version(1, 0, 0, buildMetadata = "a").compareTo(Version(1, 0, 0, buildMetadata = "b")))
        assertEquals(0, Version(1, 0, 0, "x", "a").compareTo(Version(1, 0, 0, "x")))
    }

    // ---------- equality ----------

    @Test
    fun `equal versions are equal and have the same hash code`() {
        val a = Version(1, 2, 3, "alpha.1")
        val b = Version(1, 2, 3, "alpha.1")
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun `build metadata does not affect equals or hashCode`() {
        val a = Version(1, 2, 3, "alpha", "one")
        val b = Version(1, 2, 3, "alpha", "two")
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(Version(1, 2, 3), Version(1, 2, 3, buildMetadata = "x"))
    }

    @Test
    fun `different versions are not equal`() {
        assertNotEquals(Version(1, 2, 3), Version(2, 2, 3))
        assertNotEquals(Version(1, 2, 3), Version(1, 3, 3))
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 4))
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 3, "a"))
        assertNotEquals(Version(1, 2, 3, "a"), Version(1, 2, 3, "b"))
    }

    @Test
    fun `equals handles other types and null`() {
        val v = Version(1, 2, 3)
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.2.3"))
        assertFalse(v.equals(123))
        assertTrue(v.equals(v))
    }

    @Test
    fun `versions work as set and map keys`() {
        val set = setOf(Version(1, 2, 3, buildMetadata = "a"), Version(1, 2, 3, buildMetadata = "b"), Version(1, 2, 4))
        assertEquals(2, set.size)
        val map = mapOf(Version(1, 2, 3) to "x")
        assertEquals("x", map[Version(1, 2, 3, buildMetadata = "z")])
    }

    @Test
    fun `hash codes differ for clearly different versions`() {
        val hashes = setOf(Version(1, 0, 0), Version(2, 0, 0), Version(1, 1, 0), Version(1, 0, 1), Version(1, 0, 0, "a"))
        assertTrue(hashes.map { it.hashCode() }.toSet().size > 1)
    }
}
