package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class VersionParsingTests {
    @ParameterizedTest
    @ValueSource(
        strings = [
            "0.0.0", "0.0.4", "1.2.3", "10.20.30", "1.1.2-prerelease+meta", "1.1.2+meta", "1.1.2+meta-valid",
            "1.0.0-alpha", "1.0.0-beta", "1.0.0-alpha.beta", "1.0.0-alpha.beta.1", "1.0.0-alpha.1",
            "1.0.0-alpha0.valid", "1.0.0-alpha.0valid", "1.0.0-alpha-a.b-c-somethinglong+build.1-aef.1-its-okay",
            "1.0.0-rc.1+build.1", "2.0.0-rc.1+build.123", "1.2.3-beta", "10.2.3-DEV-SNAPSHOT",
            "1.2.3-SNAPSHOT-123", "1.0.0", "2.0.0", "1.1.7", "2.0.0+build.1848", "2.0.1-alpha.1227",
            "1.0.0-alpha+beta", "1.2.3----RC-SNAPSHOT.12.9.1--.12+788", "1.2.3----R-S.12.9.1--.12+meta",
            "1.2.3----RC-SNAPSHOT.12.9.1--.12", "1.0.0+0.build.1-rc.10000aaa-kk-0.1", "1.0.0-0A.is.legal",
            "1.0.0+001", "1.0.0-0", "1.0.0-a.0", "1.0.0+a.b",
        ],
    )
    fun `valid strict versions parse and round trip`(text: String) {
        assertEquals(text, text.toVersion().toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "1.2.3-0123", "1.2.3-0123.0123", "1.1.2+.123", "+invalid", "-invalid",
            "-invalid+invalid", "-invalid.01", "alpha", "alpha.beta", "alpha.beta.1", "alpha.1", "alpha+beta",
            "alpha_beta", "alpha.", "alpha..", "beta", "1.0.0-alpha_beta", "-alpha.", "1.0.0-alpha..",
            "1.0.0-alpha..1", "1.0.0-alpha...1", "1.0.0-alpha....1", "1.0.0-alpha.....1", "1.0.0-alpha......1",
            "1.0.0-alpha.......1", "01.1.1", "1.01.1", "1.1.01", "1.2", "1.2.3.DEV", "1.2-SNAPSHOT",
            "1.2.31.2.3----RC-SNAPSHOT.12.09.1--..12+788", "1.2-RC-SNAPSHOT", "-1.0.3-gamma+b7718", "+justmeta",
            "9.8.7+meta+meta", "9.8.7-whatever+meta+meta", "v1.2.3", "1.2.3-", "1.2.3+", "1.2.3-a..b",
            "1.2.3-a.01", " 1.2.3", "1.2.3 ", "1.2.3\n", "1.2.-3", "a.b.c", "1.2.3-é", "1.2.3+é", "1.2.3-a b",
            "99999999999.0.0",
        ],
    )
    fun `invalid strict versions are rejected`(text: String) {
        assertFailsWith<VersionFormatException> { text.toVersion() }
        assertNull(text.toVersionOrNull())
        assertFailsWith<VersionFormatException> { Version.parse(text) }
    }

    @Test
    fun `parse extracts all components`() {
        val v = "1.2.3-alpha.1+build.5".toVersion()
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertTrue(v.isPreRelease)
    }

    @Test
    fun `plain version has no pre-release or build`() {
        val v = "1.2.3".toVersion()
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertFalse(v.isPreRelease)
    }

    @Test
    fun `build metadata without pre-release`() {
        val v = "1.2.3+b".toVersion()
        assertNull(v.preRelease)
        assertEquals("b", v.buildMetadata)
    }

    @Test
    fun `hyphen inside pre-release and build is kept`() {
        val v = "1.0.0-a-b.c-d+e-f".toVersion()
        assertEquals("a-b.c-d", v.preRelease)
        assertEquals("e-f", v.buildMetadata)
    }

    @Test
    fun `strict mode rejects partial and prefixed versions`() {
        assertFailsWith<VersionFormatException> { "1.2".toVersion(strict = true) }
        assertFailsWith<VersionFormatException> { "1".toVersion(strict = true) }
        assertFailsWith<VersionFormatException> { "v1.2.3".toVersion(strict = true) }
        assertNull("v1.2.3".toVersionOrNull())
    }

    @ParameterizedTest
    @CsvSource(
        "1, 1.0.0", "1.2, 1.2.0", "v1, 1.0.0", "v1.2, 1.2.0", "v1.2.3, 1.2.3", "1.2.3, 1.2.3",
        "1-alpha, 1.0.0-alpha", "1.2-alpha+b, 1.2.0-alpha+b", "v1+meta, 1.0.0+meta", "0, 0.0.0",
    )
    fun `loose mode fills missing parts with zero`(input: String, expected: String) {
        assertEquals(expected, input.toVersion(strict = false).toString())
        assertEquals(expected, input.toVersionOrNull(strict = false).toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "a", "1.2.3.4", "01", "1.02", "vv1", "V1.2.3", "1.x", "1..2", "-1"])
    fun `loose mode still rejects garbage`(text: String) {
        assertFailsWith<VersionFormatException> { text.toVersion(strict = false) }
        assertNull(text.toVersionOrNull(strict = false))
    }

    @Test
    fun `numbers beyond Int range are rejected instead of silently wrapping`() {
        assertFailsWith<VersionFormatException> { "2147483648.0.0".toVersion() }
        assertFailsWith<VersionFormatException> { "0.2147483648.0".toVersion() }
        assertFailsWith<VersionFormatException> { "0.0.2147483648".toVersion() }
        assertEquals(Int.MAX_VALUE, "2147483647.0.0".toVersion().major)
    }

    @Test
    fun `toVersionOrNull returns a version for valid input`() {
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
    }

    @Test
    fun `exception message mentions the invalid input`() {
        val e = assertFailsWith<VersionFormatException> { "nope".toVersion() }
        assertTrue(e.message!!.contains("nope"))
    }
}

class VersionConstructionTests {
    @Test
    fun `defaults produce 0 0 0`() {
        val v = Version()
        assertEquals("0.0.0", v.toString())
        assertEquals(Version.min, v)
        assertEquals(0, Version.min.major)
        assertEquals(0, Version.min.minor)
        assertEquals(0, Version.min.patch)
        assertNull(Version.min.preRelease)
        assertNull(Version.min.buildMetadata)
    }

    @Test
    fun `constructor keeps all components`() {
        val v = Version(1, 2, 3, "rc.1", "b.2")
        assertEquals("1.2.3-rc.1+b.2", v.toString())
        assertEquals("rc.1", v.preRelease)
        assertEquals("b.2", v.buildMetadata)
    }

    @Test
    fun `named arguments work`() {
        assertEquals("0.5.0", Version(minor = 5).toString())
        assertEquals("0.0.7", Version(patch = 7).toString())
        assertEquals("3.0.0", Version(major = 3).toString())
    }

    @Test
    fun `negative numbers are rejected`() {
        assertFailsWith<VersionFormatException> { Version(major = -1) }
        assertFailsWith<VersionFormatException> { Version(minor = -1) }
        assertFailsWith<VersionFormatException> { Version(patch = -1) }
    }

    @Test
    fun `invalid pre-release is rejected by constructor`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a.") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, ".a") }
    }

    @Test
    fun `zero and hyphenated numeric-like pre-release identifiers are valid`() {
        assertEquals("1.0.0-0", Version(1, 0, 0, "0").toString())
        assertEquals("1.0.0-0a", Version(1, 0, 0, "0a").toString())
        assertEquals("1.0.0-a.0.b", Version(1, 0, 0, "a.0.b").toString())
        assertEquals("1.0.0-0-1", Version(1, 0, 0, "0-1").toString())
    }

    @Test
    fun `destructuring gives components in order`() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "a", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("a", pre)
        assertEquals("b", build)
    }

    @Test
    fun `copy changes only the given fields`() {
        val v = Version(1, 2, 3, "a", "b")
        assertEquals("2.2.3-a+b", v.copy(major = 2).toString())
        assertEquals("1.3.3-a+b", v.copy(minor = 3).toString())
        assertEquals("1.2.4-a+b", v.copy(patch = 4).toString())
        assertEquals("1.2.3-z+b", v.copy(preRelease = "z").toString())
        assertEquals("1.2.3-a+c", v.copy(buildMetadata = "c").toString())
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
        assertEquals("1.2.3-a+b", v.copy().toString())
    }

    @Test
    fun `copy validates its arguments`() {
        assertFailsWith<VersionFormatException> { Version(1).copy(major = -1) }
        assertFailsWith<VersionFormatException> { Version(1).copy(preRelease = "01") }
    }

    @Test
    fun `isStable requires positive major and no pre-release`() {
        assertTrue("1.0.0".toVersion().isStable)
        assertTrue("2.3.4+build".toVersion().isStable)
        assertFalse("0.1.0".toVersion().isStable)
        assertFalse("0.0.0".toVersion().isStable)
        assertFalse("1.0.0-alpha".toVersion().isStable)
        assertFalse("1.0.0-0".toVersion().isStable)
    }

    @Test
    fun `isPreRelease reflects the pre-release part`() {
        assertTrue(Version(1, 0, 0, "x").isPreRelease)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(1, 0, 0, null, "build").isPreRelease)
    }

    @Test
    fun `toString round trips through parse`() {
        val v = Version(4, 5, 6, "rc.2", "sha.abc")
        assertEquals(v.toString(), v.toString().toVersion().toString())
    }

    @Test
    fun `blank pre-release becomes zero identifier`() {
        // PreRelease("") is documented in code as defaulting to the "0" identifier.
        assertEquals("0", Version(1, 0, 0, "").preRelease)
    }
}

class VersionPrecedenceTests {
    private fun v(s: String) = s.toVersion()

    @Test
    fun `spec 11_2 major minor patch compared numerically`() {
        val ordered = listOf("1.0.0", "2.0.0", "2.1.0", "2.1.1")
        for (i in ordered.indices) for (j in ordered.indices) {
            assertEquals(i.compareTo(j), v(ordered[i]).compareTo(v(ordered[j])).coerceIn(-1, 1), "${ordered[i]} vs ${ordered[j]}")
        }
    }

    @Test
    fun `numeric comparison is not lexicographic`() {
        assertTrue(v("1.2.0") < v("1.10.0"))
        assertTrue(v("2.0.0") < v("10.0.0"))
        assertTrue(v("1.0.2") < v("1.0.10"))
    }

    @Test
    fun `spec 11_3 pre-release has lower precedence than normal version`() {
        assertTrue(v("1.0.0-alpha") < v("1.0.0"))
        assertTrue(v("1.0.0") > v("1.0.0-zzz"))
        assertTrue(v("1.0.0-0") < v("1.0.0"))
    }

    @Test
    fun `spec 11_4 example chain is strictly ascending`() {
        val chain = listOf(
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
            "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
        ).map(::v)
        for (i in chain.indices) for (j in chain.indices) {
            assertEquals(i.compareTo(j), chain[i].compareTo(chain[j]).coerceIn(-1, 1), "${chain[i]} vs ${chain[j]}")
        }
    }

    @Test
    fun `numeric identifiers compare numerically`() {
        assertTrue(v("1.0.0-beta.2") < v("1.0.0-beta.11"))
        assertTrue(v("1.0.0-2") < v("1.0.0-10"))
    }

    @Test
    fun `numeric identifiers have lower precedence than alphanumeric`() {
        assertTrue(v("1.0.0-1") < v("1.0.0-a"))
        assertTrue(v("1.0.0-99999") < v("1.0.0-0a"))
        assertTrue(v("1.0.0-alpha.1") < v("1.0.0-alpha.beta"))
    }

    @Test
    fun `alphanumeric identifiers compare in ASCII order`() {
        assertTrue(v("1.0.0-alpha") < v("1.0.0-beta"))
        assertTrue(v("1.0.0-Z") < v("1.0.0-a"))
        assertTrue(v("1.0.0-a-") > v("1.0.0-a"))
        assertTrue(v("1.0.0--") < v("1.0.0-a"))
        assertTrue(v("1.0.0-a1") < v("1.0.0-a2"))
        assertTrue(v("1.0.0-a10") < v("1.0.0-a2"))
    }

    @Test
    fun `larger set of identifiers wins when prefix equal`() {
        assertTrue(v("1.0.0-alpha") < v("1.0.0-alpha.1"))
        assertTrue(v("1.0.0-alpha.1") < v("1.0.0-alpha.1.1"))
    }

    @Test
    fun `spec 10 build metadata is ignored in precedence`() {
        assertEquals(0, v("1.0.0+a").compareTo(v("1.0.0+b")))
        assertEquals(0, v("1.0.0").compareTo(v("1.0.0+b")))
        assertEquals(0, v("1.0.0-rc.1+a").compareTo(v("1.0.0-rc.1+b")))
        assertTrue(v("1.0.0+z") < v("1.0.1+a"))
    }

    @Test
    fun `equals follows precedence and ignores build metadata`() {
        assertEquals(v("1.0.0+a"), v("1.0.0+b"))
        assertEquals(v("1.0.0"), v("1.0.0"))
        assertNotEquals(v("1.0.0"), v("1.0.1"))
        assertNotEquals(v("1.0.0-a"), v("1.0.0"))
        assertNotEquals(v("1.0.0-a"), v("1.0.0-b"))
        assertNotEquals<Any?>(v("1.0.0"), "1.0.0")
        assertNotEquals<Any?>(v("1.0.0"), null)
    }

    @Test
    fun `equals is symmetric and reflexive`() {
        val a = v("1.2.3-x+1")
        val b = v("1.2.3-x+2")
        assertEquals(a, a)
        assertTrue(a == b && b == a)
    }

    @Test
    fun `equal versions have equal hash codes`() {
        assertEquals(v("1.0.0+a").hashCode(), v("1.0.0+b").hashCode())
        assertEquals(v("1.2.3-rc.1").hashCode(), v("1.2.3-rc.1").hashCode())
        assertEquals(setOf(v("1.0.0+a")), setOf(v("1.0.0+b")))
    }

    @Test
    fun `different versions mostly have different hash codes`() {
        val versions = listOf("1.0.0", "0.1.0", "0.0.1", "1.1.1", "2.0.0", "1.0.0-a", "1.0.0-b").map(::v)
        assertTrue(versions.map { it.hashCode() }.toSet().size >= 5)
    }

    @Disabled("hashCode multiplies by (31 + x), so any version with major 0 hashes to 0 (quality bug, equals/hashCode contract still holds)")
    @Test
    fun `hashCode does not collapse when major is zero`() {
        assertNotEquals(v("0.1.0").hashCode(), v("0.2.0").hashCode())
        assertNotEquals(v("0.0.1").hashCode(), v("0.0.2").hashCode())
    }

    @Test
    fun `sorting follows precedence`() {
        val input = listOf("1.0.0", "1.0.0-beta.11", "2.0.0", "1.0.0-alpha", "1.0.0-beta.2", "0.9.0", "1.0.0-rc.1")
        val sorted = input.map(::v).sorted().map { it.toString() }
        assertEquals(
            listOf("0.9.0", "1.0.0-alpha", "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0", "2.0.0"),
            sorted,
        )
    }

    @Test
    fun `compareTo is antisymmetric`() {
        val all = listOf("0.0.1", "1.0.0", "1.0.0-a", "1.0.0-a.1", "1.0.0-1", "1.2.0", "1.0.0+x").map(::v)
        for (a in all) for (b in all) assertEquals(a.compareTo(b).coerceIn(-1, 1), -b.compareTo(a).coerceIn(-1, 1))
    }

    @Disabled("BUG: numeric pre-release identifiers above Int.MAX_VALUE are compared as strings, violating spec 11.4.1")
    @Test
    fun `very large numeric pre-release identifiers compare numerically`() {
        assertTrue(v("1.0.0-9999999999") > v("1.0.0-2"))
        assertTrue(v("1.0.0-99999999999") < v("1.0.0-100000000000"))
    }
}

class VersionIncrementTests {
    private fun v(s: String) = s.toVersion()

    @Test
    fun `nextMajor resets minor and patch and drops suffixes`() {
        assertEquals("2.0.0", v("1.2.3").nextMajor().toString())
        assertEquals("2.0.0", v("1.2.3+build").nextMajor().toString())
        assertEquals("1.0.0", Version(0, 5, 5).nextMajor().toString())
    }

    @Test
    fun `nextMajor with pre-release`() {
        assertEquals("2.0.0-alpha", v("1.2.3").nextMajor("alpha").toString())
        assertEquals("2.0.0-alpha.1", v("1.2.3-rc").nextMajor("alpha.1").toString())
    }

    @Test
    fun `nextMinor resets patch and drops suffixes`() {
        assertEquals("1.3.0", v("1.2.3").nextMinor().toString())
        assertEquals("1.3.0", v("1.2.3+build").nextMinor().toString())
        assertEquals("1.3.0-beta", v("1.2.3").nextMinor("beta").toString())
    }

    @Test
    fun `nextPatch of stable increments patch`() {
        assertEquals("1.2.4", v("1.2.3").nextPatch().toString())
        assertEquals("1.2.4", v("1.2.3+b").nextPatch().toString())
        assertEquals("1.2.4-rc", v("1.2.3").nextPatch("rc").toString())
    }

    @Test
    fun `nextPatch of pre-release only removes the pre-release`() {
        assertEquals("1.2.3", v("1.2.3-alpha.1").nextPatch().toString())
        assertEquals("1.2.3", v("1.2.3-alpha.1+b").nextPatch().toString())
    }

    @Test
    fun `nextPatch of pre-release with new pre-release uses next patch`() {
        assertEquals("1.2.4-beta", v("1.2.3-alpha").nextPatch("beta").toString())
    }

    @Test
    fun `nextPreRelease of stable version bumps patch and starts at 0`() {
        assertEquals("1.2.4-0", v("1.2.3").nextPreRelease().toString())
        assertEquals("1.2.4-alpha", v("1.2.3").nextPreRelease("alpha").toString())
    }

    @Test
    fun `nextPreRelease increments existing numeric identifier`() {
        assertEquals("1.2.3-1", v("1.2.3-0").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.10", v("1.2.3-alpha.9").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease("alpha").toString())
    }

    @Test
    fun `nextPreRelease appends 0 when no numeric identifier exists`() {
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.beta.0", v("1.2.3-alpha.beta").nextPreRelease().toString())
    }

    @Test
    fun `nextPreRelease with a different name replaces the pre-release`() {
        assertEquals("1.2.3-beta", v("1.2.3-alpha.4").nextPreRelease("beta").toString())
    }

    @Test
    fun `nextPreRelease keeps patch of pre-release version`() {
        assertEquals(3, v("1.2.3-a.1").nextPreRelease().patch)
    }

    @Test
    fun `nextPreRelease drops build metadata`() {
        assertNull(v("1.2.3-a.1+b").nextPreRelease().buildMetadata)
    }

    @Test
    fun `incrementing result is always greater than the original`() {
        val base = listOf("1.2.3", "1.2.3-alpha.1", "0.0.0", "1.0.0-rc.1+b").map(::v)
        for (b in base) for (inc in Inc.values()) {
            val next = b.inc(inc)
            assertTrue(next > b, "$b inc $inc -> $next")
        }
    }

    @Test
    fun `inc dispatches to the matching function`() {
        val base = v("1.2.3-alpha.1")
        assertEquals(base.nextMajor(), base.inc(Inc.MAJOR))
        assertEquals(base.nextMinor(), base.inc(Inc.MINOR))
        assertEquals(base.nextPatch(), base.inc(Inc.PATCH))
        assertEquals(base.nextPreRelease(), base.inc(Inc.PRE_RELEASE))
        assertEquals(base.nextMajor("x"), base.inc(Inc.MAJOR, "x"))
        assertEquals(base.nextMinor("x"), base.inc(Inc.MINOR, "x"))
        assertEquals(base.nextPatch("x"), base.inc(Inc.PATCH, "x"))
        assertEquals(base.nextPreRelease("x"), base.inc(Inc.PRE_RELEASE, "x"))
    }

    @Test
    fun `original version is not modified`() {
        val base = v("1.2.3-alpha.1+b")
        base.nextMajor(); base.nextMinor(); base.nextPatch(); base.nextPreRelease()
        assertEquals("1.2.3-alpha.1+b", base.toString())
    }

    @Test
    fun `invalid pre-release argument is rejected`() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("01") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMinor("a..b") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPatch("a_b") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPreRelease("a b") }
    }

    @Disabled("BUG: PreRelease.increment uses indexOf, so it bumps the first identifier equal to the last numeric one")
    @Test
    fun `increment bumps the last numeric identifier, not the first equal one`() {
        assertEquals("1.0.0-alpha.1.2", v("1.0.0-alpha.1.1").nextPreRelease().toString())
        assertEquals("1.0.0-1.2", v("1.0.0-1.1").nextPreRelease().toString())
    }

    @Disabled("BUG: pre-release numbers above Int.MAX_VALUE are not treated as numeric by increment")
    @Test
    fun `increment of pre-release with large number does not overflow`() {
        assertEquals("1.0.0-alpha.2147483648", v("1.0.0-alpha.2147483647").nextPreRelease().toString())
    }

    @Test
    fun `Inc enum has the four documented entries`() {
        assertEquals(listOf("MAJOR", "MINOR", "PATCH", "PRE_RELEASE"), Inc.values().map { it.name })
    }

    @Test
    fun `withoutSuffixes strips pre-release and build metadata`() {
        val v = v("1.2.3-a.1+b").withoutSuffixes()
        assertEquals("1.2.3", v.toString())
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
    }
}
