package io.github.z4kn4fein.semver

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.take
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    @Test
    fun `defaults are zero`() {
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
    fun `constructor stores every part`() {
        val v = Version(1, 2, 3, "alpha.1", "build.9")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.9", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.9", v.toString())
    }

    @Test
    fun `constructor rejects negative numbers`() {
        assertEquals(
            "The major number must be >= 0.",
            assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }.message,
        )
        assertEquals(
            "The minor number must be >= 0.",
            assertFailsWith<VersionFormatException> { Version(0, -1, 0) }.message,
        )
        assertEquals(
            "The patch number must be >= 0.",
            assertFailsWith<VersionFormatException> { Version(0, 0, -1) }.message,
        )
    }

    @Test
    fun `constructor validates pre-release`() {
        shouldThrow<VersionFormatException> { Version(1, 0, 0, "a..b") }
        shouldThrow<VersionFormatException> { Version(1, 0, 0, "01") }
        shouldThrow<VersionFormatException> { Version(1, 0, 0, "a b") }
        shouldThrow<VersionFormatException> { Version(1, 0, 0, "a_b") }
        shouldThrow<VersionFormatException> { Version(1, 0, 0, "a.") }
    }

    @Test
    fun `blank pre-release becomes 0`() {
        assertEquals("0", Version(1, 0, 0, "").preRelease)
        assertEquals("0", Version(1, 0, 0, "   ").preRelease)
        assertEquals("1.0.0-0", Version(1, 0, 0, "").toString())
    }

    @Test
    fun `pre-release is trimmed`() {
        assertEquals("alpha.1", Version(1, 0, 0, " alpha.1 ").preRelease)
    }

    @Test
    fun `isPreRelease and isStable`() {
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertTrue(Version(1, 0, 0, "a").isPreRelease)
        assertTrue(Version(1, 0, 0).isStable)
        assertTrue(Version(5, 1, 1, null, "b").isStable)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(0, 0, 0).isStable)
        assertFalse(Version(1, 0, 0, "rc.1").isStable)
        assertFalse(Version(0, 9, 9, "rc.1").isStable)
    }

    @Test
    fun `toString omits missing parts`() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, null, "b").toString())
        assertEquals("1.2.3-a+b", Version(1, 2, 3, "a", "b").toString())
    }

    @Test
    fun `destructuring gives all five parts`() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc", "meta")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc", pre)
        assertEquals("meta", build)
        val (_, _, _, p2, b2) = Version(1, 2, 3)
        assertNull(p2)
        assertNull(b2)
    }

    @Test
    fun `copy without arguments gives an equal version`() {
        val v = Version(1, 2, 3, "rc.1", "b")
        val c = v.copy()
        assertEquals(v, c)
        assertEquals("b", c.buildMetadata)
        assertEquals("rc.1", c.preRelease)
    }

    @Test
    fun `copy changes only the given parts`() {
        val v = Version(1, 2, 3, "rc.1", "b")
        assertEquals("9.2.3-rc.1+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-rc.1+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-rc.1+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-beta+b", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3-rc.1+x", v.copy(buildMetadata = "x").toString())
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-rc.1", v.copy(buildMetadata = null).toString())
    }

    @Test
    fun `copy validates its arguments`() {
        shouldThrow<VersionFormatException> { Version(1).copy(major = -1) }
        shouldThrow<VersionFormatException> { Version(1).copy(preRelease = "01") }
    }

    @Test
    fun `copy leaves the original alone`() {
        val v = Version(1, 2, 3)
        v.copy(major = 5)
        assertEquals("1.2.3", v.toString())
    }

    // ---- ordering ----

    @Test
    fun `numbers are compared numerically and in order`() {
        assertTrue(Version(1, 0, 0) < Version(2, 0, 0))
        assertTrue(Version(2, 0, 0) < Version(10, 0, 0))
        assertTrue(Version(1, 1, 0) < Version(1, 2, 0))
        assertTrue(Version(1, 2, 0) < Version(1, 10, 0))
        assertTrue(Version(1, 2, 3) < Version(1, 2, 4))
        assertTrue(Version(1, 2, 9) < Version(1, 2, 10))
        assertTrue(Version(1, 9, 9) < Version(2, 0, 0))
        assertTrue(Version(2, 0, 0) > Version(1, 99, 99))
        assertTrue(Version(1, 3, 0) > Version(1, 2, 99))
    }

    @Test
    fun `pre-release is lower than the release`() {
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 0))
        assertTrue(Version(1, 0, 0) > Version(1, 0, 0, "alpha"))
        assertTrue(Version(1, 0, 0, "zzz") < Version(1, 0, 0))
    }

    @Test
    fun `pre-release does not outrank a higher core`() {
        assertTrue(Version(1, 0, 0, "alpha") > Version(0, 9, 9))
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 1))
    }

    @Test
    fun `semver spec precedence chain`() {
        val chain =
            listOf(
                "1.0.0-alpha",
                "1.0.0-alpha.1",
                "1.0.0-alpha.beta",
                "1.0.0-beta",
                "1.0.0-beta.2",
                "1.0.0-beta.11",
                "1.0.0-rc.1",
                "1.0.0",
            ).map { it.toVersion() }
        for (i in chain.indices) {
            for (j in chain.indices) {
                assertEquals(i.compareTo(j).coerceIn(-1, 1), chain[i].compareTo(chain[j]).coerceIn(-1, 1), "${chain[i]} vs ${chain[j]}")
            }
        }
        assertEquals(chain, chain.shuffled().sorted())
    }

    @Test
    fun `compareTo returns exactly -1 0 or 1 for the core parts`() {
        assertEquals(1, Version(2).compareTo(Version(1)))
        assertEquals(-1, Version(1).compareTo(Version(2)))
        assertEquals(1, Version(1, 2).compareTo(Version(1, 1)))
        assertEquals(-1, Version(1, 1).compareTo(Version(1, 2)))
        assertEquals(1, Version(1, 1, 2).compareTo(Version(1, 1, 1)))
        assertEquals(-1, Version(1, 1, 1).compareTo(Version(1, 1, 2)))
        assertEquals(0, Version(1, 1, 1).compareTo(Version(1, 1, 1)))
        assertEquals(-1, Version(1, 0, 0, "a").compareTo(Version(1)))
        assertEquals(1, Version(1).compareTo(Version(1, 0, 0, "a")))
    }

    @Test
    fun `build metadata is ignored by comparison and equality`() {
        val a = Version(1, 0, 0, null, "a")
        val b = Version(1, 0, 0, null, "b")
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a, Version(1, 0, 0))
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(Version(1, 0, 0, "rc", "x"), Version(1, 0, 0, "rc", "y"))
    }

    @Test
    fun `equals`() {
        val v = Version(1, 2, 3, "rc.1")
        assertEquals(v, v)
        assertEquals(v, Version(1, 2, 3, "rc.1"))
        assertNotEquals(v, Version(1, 2, 3))
        assertNotEquals(v, Version(1, 2, 3, "rc.2"))
        assertNotEquals(v, Version(2, 2, 3, "rc.1"))
        assertNotEquals(v, Version(1, 3, 3, "rc.1"))
        assertNotEquals(v, Version(1, 2, 4, "rc.1"))
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.2.3-rc.1"))
        assertFalse(v.equals(1))
    }

    @Test
    fun `equal versions have equal hash codes`() {
        assertEquals(Version(1, 2, 3).hashCode(), "1.2.3".toVersion().hashCode())
        assertEquals(Version(1, 2, 3, "a.1").hashCode(), "1.2.3-a.1+z".toVersion().hashCode())
        val set = hashSetOf(Version(1, 2, 3), Version(1, 2, 3, null, "x"), Version(1, 2, 3, "a"))
        assertEquals(2, set.size)
    }

    @Test
    fun `different versions usually differ in hash code`() {
        val hashes = listOf(Version(1, 2, 3), Version(3, 2, 1), Version(1, 2, 3, "a"), Version(2, 5, 7)).map { it.hashCode() }
        assertTrue(hashes.toSet().size >= 3)
    }

    @Test
    fun `sorting a mixed list`() {
        val sorted = listOf("2.0.0", "1.10.0", "1.2.0", "1.2.0-rc.1", "0.1.0", "1.2.10").map { it.toVersion() }.sorted()
        assertEquals(
            listOf("0.1.0", "1.2.0-rc.1", "1.2.0", "1.2.10", "1.10.0", "2.0.0"),
            sorted.map { it.toString() },
        )
        assertEquals("2.0.0", sorted.max().toString())
        assertEquals("0.1.0", sorted.min().toString())
    }

    // ---- properties ----

    @Test
    fun `property - comparison matches tuple comparison of the core`() {
        val ints = Arb.int(0..50)
        val rs = ints.take(300).toList()
        for (i in 0 until 100) {
            val a = Version(rs[i], rs[i + 1], rs[i + 2])
            val b = Version(rs[(i * 3) % 298], rs[(i * 7 + 1) % 298], rs[(i * 5 + 2) % 298])
            val expected =
                compareValuesBy(
                    Triple(a.major, a.minor, a.patch),
                    Triple(b.major, b.minor, b.patch),
                    { it.first },
                    { it.second },
                    { it.third },
                )
            assertEquals(expected.coerceIn(-1, 1), a.compareTo(b).coerceIn(-1, 1))
            assertEquals(-a.compareTo(b).coerceIn(-1, 1), b.compareTo(a).coerceIn(-1, 1))
        }
    }

    @Test
    fun `property - toString and parse round trip`() {
        val nums = Arb.int(0..100000).take(150).toList()
        for (i in 0 until 50) {
            val v = Version(nums[i * 3], nums[i * 3 + 1], nums[i * 3 + 2], if (i % 2 == 0) "rc.${nums[i]}" else null, if (i % 3 == 0) "b${nums[i]}" else null)
            val parsed = Version.parse(v.toString())
            parsed shouldBe v
            parsed.toString() shouldBe v.toString()
            parsed.buildMetadata shouldBe v.buildMetadata
        }
    }

    @Test
    fun `property - hash code is consistent with equals`() {
        val nums = Arb.int(0..20).take(120).toList()
        for (i in 0 until 40) {
            val a = Version(nums[i * 3], nums[i * 3 + 1], nums[i * 3 + 2])
            val b = Version(a.major, a.minor, a.patch, null, "meta$i")
            a shouldBe b
            a.hashCode() shouldBe b.hashCode()
        }
    }
}
