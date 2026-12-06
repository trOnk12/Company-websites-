package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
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
        assertEquals("0.0.0", v.toString())
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun constructorValues() {
        val v = Version(1, 2, 3, "alpha.1", "build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, null, "b").toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
    }

    @Test
    fun negativeNumbersRejected() {
        val e1 = assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }
        assertEquals("The major number must be >= 0.", e1.message)
        val e2 = assertFailsWith<VersionFormatException> { Version(0, -1, 0) }
        assertEquals("The minor number must be >= 0.", e2.message)
        val e3 = assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
        assertEquals("The patch number must be >= 0.", e3.message)
        Version(0, 0, 0)
    }

    @Test
    fun isPreReleaseAndIsStable() {
        assertTrue(Version(1, 0, 0, "a").isPreRelease)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertTrue(Version(1, 0, 0).isStable)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(0, 0, 0).isStable)
        assertFalse(Version(1, 0, 0, "a").isStable)
        assertTrue(Version(2, 3, 4, null, "x").isStable)
    }

    @Test
    fun copyKeepsAndOverrides() {
        val v = Version(1, 2, 3, "rc.1", "b1")
        val same = v.copy()
        assertEquals("1.2.3-rc.1+b1", same.toString())
        assertEquals("9.2.3-rc.1+b1", v.copy(major = 9).toString())
        assertEquals("1.9.3-rc.1+b1", v.copy(minor = 9).toString())
        assertEquals("1.2.9-rc.1+b1", v.copy(patch = 9).toString())
        assertEquals("1.2.3-beta+b1", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3+b1", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-rc.1+b2", v.copy(buildMetadata = "b2").toString())
        assertEquals("1.2.3-rc.1", v.copy(buildMetadata = null).toString())
    }

    @Test
    fun destructuring() {
        val (a, b, c, d, e) = Version(1, 2, 3, "pre", "bld")
        assertEquals(1, a)
        assertEquals(2, b)
        assertEquals(3, c)
        assertEquals("pre", d)
        assertEquals("bld", e)
        val (_, _, _, d2, e2) = Version(1, 2, 3)
        assertNull(d2)
        assertNull(e2)
    }

    @Test
    fun parseStrictValid() {
        val v = Version.parse("1.2.3-alpha.1+build.2")
        assertEquals(Version(1, 2, 3, "alpha.1", "build.2").toString(), v.toString())
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.2", v.buildMetadata)
        assertEquals("0.0.0", Version.parse("0.0.0").toString())
        assertEquals("10.20.30", "10.20.30".toVersion().toString())
        assertEquals("1.0.0+0.build", "1.0.0+0.build".toVersion().toString())
        assertEquals("1.0.0-x-y-z.--", "1.0.0-x-y-z.--".toVersion().toString())
        assertEquals("1.0.0-0A.is.legal", "1.0.0-0A.is.legal".toVersion().toString())
        assertEquals("1.0.0-alpha-a.b-c-somethinglong+build.1-aef.1-its-okay",
            "1.0.0-alpha-a.b-c-somethinglong+build.1-aef.1-its-okay".toVersion().toString())
        assertEquals("1.2.3-1.2", "1.2.3-1.2".toVersion().toString())
        assertEquals("1.2.3-1a", "1.2.3-1a".toVersion().toString())
    }

    @Test
    fun parseStrictInvalid() {
        val invalid =
            listOf(
                "", "1", "1.2", "v1.2.3", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.-2.3",
                "1.2.3-", "1.2.3+", "1.2.3-01", "1.2.3-a..b", "1.2.3-a.", "1.2.3+a..b", "1.2.3+a.",
                "1.2.3-a_b", "1.2.3+a_b", " 1.2.3", "1.2.3 ", "1.2.3-alpha+", "a.b.c", "1.2.3\n",
                "\n1.2.3", "1.2.3-a b", "1.x.3", "99999999999.0.0", "1.99999999999.0", "1.0.99999999999",
            )
        for (s in invalid) {
            val e = assertFailsWith<VersionFormatException>("should fail: '$s'") { Version.parse(s) }
            assertEquals("Invalid version: $s", e.message)
            assertNull(s.toVersionOrNull())
        }
    }

    @Test
    fun parseLoose() {
        assertEquals("1.0.0", Version.parse("1", strict = false).toString())
        assertEquals("1.2.0", Version.parse("1.2", strict = false).toString())
        assertEquals("1.2.3", Version.parse("1.2.3", strict = false).toString())
        assertEquals("1.2.3", Version.parse("v1.2.3", strict = false).toString())
        assertEquals("3.0.0", Version.parse("v3", strict = false).toString())
        assertEquals("1.2.0-beta+b", Version.parse("v1.2-beta+b", strict = false).toString())
        assertEquals("1.0.0-rc.1", Version.parse("1-rc.1", strict = false).toString())
        assertEquals("1.0.0+meta", Version.parse("1+meta", strict = false).toString())
        assertEquals("1.2.3-a+b", "1.2.3-a+b".toVersion(strict = false).toString())
        assertEquals("1.2.0", "1.2".toVersionOrNull(strict = false)?.toString())
        assertNull("1.2".toVersionOrNull())
        assertNull("v1.2.3".toVersionOrNull())
        for (s in listOf("", "x", "vv1", "1.2.3.4", "01", "1.02", "1.2.3-", "V1.2.3", "99999999999", "1 .2")) {
            assertFailsWith<VersionFormatException>(s) { Version.parse(s, strict = false) }
            assertNull(s.toVersionOrNull(strict = false))
        }
        val e = assertFailsWith<VersionFormatException> { "nope".toVersion(strict = false) }
        assertEquals("Invalid version: nope", e.message)
    }

    @Test
    fun parseInvalidPreReleaseViaParse() {
        assertFailsWith<VersionFormatException> { "1.2.3-01".toVersion() }
        assertNull("1.2.3-01".toVersionOrNull())
        assertNotEquals(null, "1.2.3-0".toVersionOrNull())
    }

    @Test
    fun compareMajorMinorPatch() {
        assertTrue(Version(2, 0, 0) > Version(1, 9, 9))
        assertTrue(Version(1, 0, 0) < Version(2, 0, 0))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 9))
        assertTrue(Version(1, 1, 9) < Version(1, 2, 0))
        assertTrue(Version(1, 1, 2) > Version(1, 1, 1))
        assertTrue(Version(1, 1, 1) < Version(1, 1, 2))
        assertEquals(1, Version(2, 0, 0).compareTo(Version(1, 0, 0)))
        assertEquals(-1, Version(1, 0, 0).compareTo(Version(2, 0, 0)))
        assertEquals(1, Version(1, 2, 0).compareTo(Version(1, 1, 0)))
        assertEquals(-1, Version(1, 1, 0).compareTo(Version(1, 2, 0)))
        assertEquals(1, Version(1, 1, 2).compareTo(Version(1, 1, 1)))
        assertEquals(-1, Version(1, 1, 1).compareTo(Version(1, 1, 2)))
        assertEquals(0, Version(1, 1, 1).compareTo(Version(1, 1, 1)))
        // major dominates lower fields
        assertEquals(1, Version(2, 0, 0).compareTo(Version(1, 5, 5)))
        assertEquals(-1, Version(1, 5, 5).compareTo(Version(2, 0, 0)))
        assertEquals(1, Version(1, 2, 0).compareTo(Version(1, 1, 5)))
        assertEquals(-1, Version(1, 1, 5).compareTo(Version(1, 2, 0)))
    }

    @Test
    fun comparePreRelease() {
        assertEquals(-1, Version(1, 0, 0, "a").compareTo(Version(1, 0, 0)))
        assertEquals(1, Version(1, 0, 0).compareTo(Version(1, 0, 0, "a")))
        assertEquals(0, Version(1, 0, 0, "a").compareTo(Version(1, 0, 0, "a")))
        assertEquals(-1, Version(1, 0, 0, "a").compareTo(Version(1, 0, 0, "b")))
        assertEquals(1, Version(1, 0, 0, "b").compareTo(Version(1, 0, 0, "a")))
        assertEquals(0, Version(1, 0, 0).compareTo(Version(1, 0, 0)))
        // spec ordering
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
        assertEquals(ordered, ordered.shuffled(java.util.Random(7)).sorted())
    }

    @Test
    fun buildMetadataIgnoredInComparison() {
        assertEquals(0, Version(1, 0, 0, null, "a").compareTo(Version(1, 0, 0, null, "b")))
        assertEquals(Version(1, 0, 0, null, "a"), Version(1, 0, 0, null, "b"))
        assertEquals(Version(1, 0, 0, "x", "a"), Version(1, 0, 0, "x"))
    }

    @Test
    fun equalsBehavior() {
        val v = Version(1, 2, 3, "a")
        assertTrue(v.equals(v))
        assertEquals(Version(1, 2, 3, "a"), v)
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.2.3-a"))
        assertFalse(v.equals(Version(1, 2, 3)))
        assertFalse(v.equals(Version(1, 2, 4, "a")))
        assertNotEquals<Any?>(v, 5)
    }

    @Test
    fun hashCodeValues() {
        assertEquals(1122, Version(1, 2, 3).hashCode())
        assertEquals(Version(1, 2, 3).hashCode(), Version(1, 2, 3, null, "meta").hashCode())
        assertEquals(Version(1, 2, 3, "a.1").hashCode(), Version(1, 2, 3, "a.1", "x").hashCode())
        val pre = Version(1, 2, 3, "a")
        assertEquals(1122 * (31 + "a".hashCode()), pre.hashCode())
        assertNotEquals(Version(1, 2, 3).hashCode(), pre.hashCode())
        assertNotEquals(Version(1, 2, 3).hashCode(), Version(1, 2, 4).hashCode())
        assertNotEquals(Version(1, 2, 3).hashCode(), Version(1, 3, 3).hashCode())
        assertNotEquals(Version(1, 2, 3).hashCode(), Version(2, 2, 3).hashCode())
        assertEquals(0, Version(0, 0, 0).hashCode())
        assertEquals(2 * 33 * 34, Version(2, 2, 3).hashCode())
        assertEquals(1 * 33 * 35, Version(1, 2, 4).hashCode())
        assertEquals(1 * 34 * 34, Version(1, 3, 3).hashCode())
        assertEquals(setOf(Version(1, 0, 0)), setOf(Version(1, 0, 0), Version(1, 0, 0, null, "z")))
    }

    @Test
    fun toStringFormats() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a.b", Version(1, 2, 3, "a.b").toString())
        assertEquals("1.2.3+m", Version(1, 2, 3, null, "m").toString())
        assertEquals("1.2.3-a+m", Version(1, 2, 3, "a", "m").toString())
        assertEquals("1.2.3-0", Version(1, 2, 3, "").toString())
        assertEquals("1.2.3-0", Version(1, 2, 3, "   ").toString())
    }

    @Test
    fun invalidPreReleaseInConstructor() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
    }

    @Test
    fun withoutSuffixes() {
        assertEquals("1.2.3", Version(1, 2, 3, "a", "b").withoutSuffixes().toString())
        assertEquals("1.2.3", Version(1, 2, 3).withoutSuffixes().toString())
        assertNull(Version(1, 2, 3, "a", "b").withoutSuffixes().buildMetadata)
        assertNull(Version(1, 2, 3, "a", "b").withoutSuffixes().preRelease)
    }

    @Test
    fun satisfiesExtensions() {
        val v = Version(1, 5, 0)
        assertTrue(v satisfies ">=1.0.0".toConstraint())
        assertFalse(v satisfies ">=2.0.0".toConstraint())
        val ok = listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint())
        val mixed = listOf(">=1.0.0".toConstraint(), ">=2.0.0".toConstraint())
        val none = listOf(">=3.0.0".toConstraint(), ">=2.0.0".toConstraint())
        assertTrue(v satisfiesAll ok)
        assertFalse(v satisfiesAll mixed)
        assertFalse(v satisfiesAll none)
        assertTrue(v satisfiesAll emptyList())
        assertTrue(v satisfiesAny ok)
        assertTrue(v satisfiesAny mixed)
        assertFalse(v satisfiesAny none)
        assertFalse(v satisfiesAny emptyList())
    }
}
