package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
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
    // ---- construction ----

    @Test
    fun `default constructor gives 0 0 0`() {
        val v = Version()
        assertEquals(Triple(0, 0, 0), Triple(v.major, v.minor, v.patch))
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals(Version.min, v)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun `constructor keeps all parts`() {
        val v = Version(1, 2, 3, "alpha.1", "build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
    }

    @Test
    fun `negative numbers are rejected with specific messages`() {
        assertEquals("The major number must be >= 0.", assertFailsWith<VersionFormatException> { Version(-1) }.message)
        assertEquals("The minor number must be >= 0.", assertFailsWith<VersionFormatException> { Version(0, -1) }.message)
        assertEquals("The patch number must be >= 0.", assertFailsWith<VersionFormatException> { Version(0, 0, -1) }.message)
    }

    @Test
    fun `invalid pre-release in constructor is rejected`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
    }

    @Test
    fun `blank pre-release becomes 0`() {
        assertEquals("0", Version(1, 0, 0, "").preRelease)
        assertEquals("0", Version(1, 0, 0, "   ").preRelease)
        assertTrue(Version(1, 0, 0, "").isPreRelease)
    }

    @Test
    fun `pre-release is trimmed`() {
        assertEquals("alpha.1", Version(1, 0, 0, "  alpha.1  ").preRelease)
    }

    // ---- flags ----

    @Test
    fun `isPreRelease and isStable`() {
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertTrue(Version(1, 0, 0).isStable)
        assertTrue(Version(1, 0, 0, "rc").isPreRelease)
        assertFalse(Version(1, 0, 0, "rc").isStable)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(0, 0, 0, "x").isStable)
        assertTrue(Version(5, 0, 0, null, "meta").isStable)
    }

    // ---- parse strict ----

    @ParameterizedTest
    @CsvSource(
        "0.0.0,0,0,0,,",
        "1.2.3,1,2,3,,",
        "10.20.30,10,20,30,,",
        "1.2.3-alpha,1,2,3,alpha,",
        "1.2.3-alpha.1,1,2,3,alpha.1,",
        "1.2.3-0.3.7,1,2,3,0.3.7,",
        "1.2.3-x.7.z.92,1,2,3,x.7.z.92,",
        "1.2.3-x-y-z.--,1,2,3,x-y-z.--,",
        "1.2.3+build,1,2,3,,build",
        "1.2.3+001,1,2,3,,001",
        "1.2.3+20130313144700,1,2,3,,20130313144700",
        "1.2.3-beta+exp.sha.5114f85,1,2,3,beta,exp.sha.5114f85",
        "1.2.3-alpha-1+build-1,1,2,3,alpha-1,build-1",
        "1.2.3-1a,1,2,3,1a,",
        "1.2.3-0A,1,2,3,0A,",
    )
    fun `parse valid strict versions`(
        text: String,
        major: Int,
        minor: Int,
        patch: Int,
        pre: String?,
        build: String?,
    ) {
        val v = Version.parse(text)
        assertEquals(major, v.major)
        assertEquals(minor, v.minor)
        assertEquals(patch, v.patch)
        assertEquals(pre, v.preRelease)
        assertEquals(build, v.buildMetadata)
        assertEquals(text, v.toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", " ", "1", "1.2", "1.2.3.4", "v1.2.3", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.-2.3", "a.b.c",
            "1.2.3-", "1.2.3+", "1.2.3-+", "1.2.3-alpha..1", "1.2.3-01", "1.2.3-alpha.01", "1.2.3-a_b", "1.2.3+a..b",
            "1.2.3+a_b", " 1.2.3", "1.2.3 ", "1.2.3-alpha beta", "1.2.3-.a", "1.2.3-a.", "1.2.3+.a", "1.2.3+a.",
            "1,2,3", "1.2.3\n", "99999999999.0.0.0", "1.2.3-alpha+build+more",
        ],
    )
    fun `parse rejects invalid strict versions`(text: String) {
        val e = assertFailsWith<VersionFormatException> { Version.parse(text) }
        assertEquals("Invalid version: $text", e.message)
        assertNull(text.toVersionOrNull())
        assertFailsWith<VersionFormatException> { text.toVersion() }
    }

    @Test
    fun `numbers that overflow Int are rejected`() {
        assertFailsWith<VersionFormatException> { Version.parse("99999999999.0.0") }
        assertFailsWith<VersionFormatException> { Version.parse("0.99999999999.0") }
        assertFailsWith<VersionFormatException> { Version.parse("0.0.99999999999") }
        assertFailsWith<VersionFormatException> { Version.parse("99999999999", strict = false) }
        assertEquals(Int.MAX_VALUE, Version.parse("2147483647.0.0").major)
    }

    // ---- parse loose ----

    @ParameterizedTest
    @CsvSource(
        "1,1,0,0,,",
        "1.2,1,2,0,,",
        "1.2.3,1,2,3,,",
        "v1,1,0,0,,",
        "v1.2,1,2,0,,",
        "v1.2.3,1,2,3,,",
        "1-alpha,1,0,0,alpha,",
        "1.2-alpha.1,1,2,0,alpha.1,",
        "v1.2.3-rc.1+b5,1,2,3,rc.1,b5",
        "1+build,1,0,0,,build",
        "v0,0,0,0,,",
    )
    fun `parse loose versions`(
        text: String,
        major: Int,
        minor: Int,
        patch: Int,
        pre: String?,
        build: String?,
    ) {
        val v = Version.parse(text, strict = false)
        assertEquals(Triple(major, minor, patch), Triple(v.major, v.minor, v.patch))
        assertEquals(pre, v.preRelease)
        assertEquals(build, v.buildMetadata)
        assertEquals(v, text.toVersion(strict = false))
        assertEquals(v, text.toVersionOrNull(strict = false))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "vv1", "1.2.3.4", "01", "1.02", "x", "1.x", "1.2.3-", "V1.2.3", "1..2", "v 1"])
    fun `parse rejects invalid loose versions`(text: String) {
        assertFailsWith<VersionFormatException> { Version.parse(text, strict = false) }
        assertNull(text.toVersionOrNull(strict = false))
    }

    @Test
    fun `strict mode is the default and loose forms fail there`() {
        assertFailsWith<VersionFormatException> { "1.2".toVersion() }
        assertFailsWith<VersionFormatException> { "v1.2.3".toVersion() }
        assertNull("1.2".toVersionOrNull())
        assertNull("v1.2.3".toVersionOrNull())
        assertFailsWith<VersionFormatException> { "1.2".toVersion(strict = true) }
    }

    @Test
    fun `toVersion and toVersionOrNull agree with parse`() {
        assertEquals(Version(1, 2, 3, "a", "b"), "1.2.3-a+b".toVersion())
        assertEquals(Version(1, 2, 3, "a", "b"), "1.2.3-a+b".toVersionOrNull())
        assertEquals("1.2.3-a+b", "1.2.3-a+b".toVersion().toString())
    }

    // ---- copy / destructuring ----

    @Test
    fun `copy without arguments is equal and keeps all parts`() {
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
        assertEquals("1.2.3-rc.1+z", v.copy(buildMetadata = "z").toString())
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-rc.1", v.copy(buildMetadata = null).toString())
        assertEquals("1.2.3-rc.1+b", v.toString())
    }

    @Test
    fun `copy validates`() {
        assertFailsWith<VersionFormatException> { Version(1).copy(major = -1) }
        assertFailsWith<VersionFormatException> { Version(1).copy(preRelease = "01") }
    }

    @Test
    fun `destructuring`() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc", pre)
        assertEquals("b", build)
        val (_, _, _, pre2, build2) = Version(1, 2, 3)
        assertNull(pre2)
        assertNull(build2)
    }

    // ---- toString ----

    @Test
    fun `toString forms`() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, null, "b").toString())
        assertEquals("1.2.3-a+b", Version(1, 2, 3, "a", "b").toString())
    }

    // ---- comparison and equality ----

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
        assertEquals(chain, chain.shuffled().sorted())
    }

    @Test
    fun `numeric parts compare numerically and not lexically`() {
        assertTrue(Version(2) > Version(1))
        assertTrue(Version(10) > Version(9))
        assertTrue(Version(1, 10) > Version(1, 9))
        assertTrue(Version(1, 0, 10) > Version(1, 0, 9))
        assertTrue(Version(1, 0, 0, "a.10") > Version(1, 0, 0, "a.9"))
    }

    @Test
    fun `major dominates minor dominates patch`() {
        assertTrue(Version(2, 0, 0) > Version(1, 99, 99))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 99))
        assertTrue(Version(1, 1, 2) > Version(1, 1, 1))
        assertTrue(Version(1, 99, 99) < Version(2))
        assertTrue(Version(1, 1, 99) < Version(1, 2))
        assertTrue(Version(1, 1, 1) < Version(1, 1, 2))
    }

    @Test
    fun `pre-release is lower than release`() {
        assertTrue(Version(1, 0, 0, "rc") < Version(1, 0, 0))
        assertTrue(Version(1, 0, 0) > Version(1, 0, 0, "rc"))
        assertTrue(Version(1, 0, 1, "rc") > Version(1, 0, 0))
    }

    @Test
    fun `numeric pre-release parts are lower than alphanumeric`() {
        assertTrue("1.0.0-1".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-a".toVersion() > "1.0.0-1".toVersion())
        assertTrue("1.0.0-a.1".toVersion() > "1.0.0-a".toVersion())
        assertTrue("1.0.0-a".toVersion() < "1.0.0-a.1".toVersion())
    }

    @Test
    fun `alphanumeric pre-release parts compare in ASCII order`() {
        assertTrue("1.0.0-B".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-alpha".toVersion() < "1.0.0-alpha-1".toVersion())
        assertTrue("1.0.0-1a".toVersion() < "1.0.0-2a".toVersion())
        assertTrue("1.0.0-10a".toVersion() < "1.0.0-2a".toVersion()) // lexical, as both are non-numeric
    }

    @Test
    fun `build metadata is ignored in comparison and equality`() {
        val a = "1.2.3+a".toVersion()
        val b = "1.2.3+b".toVersion()
        val c = "1.2.3".toVersion()
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a, c)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(a.hashCode(), c.hashCode())
        assertNotEquals(a.toString(), b.toString())
    }

    @Test
    fun `equals edge cases`() {
        val v = Version(1, 2, 3)
        assertEquals(v, v)
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.2.3"))
        assertFalse(v.equals(1))
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 4))
        assertNotEquals(Version(1, 2, 3), Version(1, 3, 3))
        assertNotEquals(Version(1, 2, 3), Version(2, 2, 3))
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 3, "a"))
        assertNotEquals(Version(1, 2, 3, "a"), Version(1, 2, 3, "b"))
        assertEquals(Version(1, 2, 3, "a.1"), Version(1, 2, 3, "a.1"))
    }

    @Test
    fun `equal versions have equal hash codes`() {
        assertEquals("1.2.3-a.b".toVersion().hashCode(), "1.2.3-a.b".toVersion().hashCode())
        assertEquals(Version(1, 2, 3, "a").hashCode(), Version(1, 2, 3, "a", "x").hashCode())
        val set = hashSetOf(Version(1, 2, 3), Version(1, 2, 3, null, "x"), Version(1, 2, 4))
        assertEquals(2, set.size)
    }

    @Test
    fun `hash codes differ for typical different versions`() {
        val versions =
            listOf(
                Version(1, 2, 3), Version(1, 2, 4), Version(1, 3, 3), Version(2, 2, 3),
                Version(1, 2, 3, "a"), Version(1, 2, 3, "b"),
            )
        assertEquals(versions.size, versions.map { it.hashCode() }.toSet().size)
    }

    @Test
    fun `compareTo is antisymmetric and consistent with equals for random versions`() =
        runBlocking {
            checkAll(
                Arb.int(0..5), Arb.int(0..5), Arb.int(0..5),
                Arb.int(0..5), Arb.int(0..5), Arb.int(0..5),
            ) { a, b, c, d, e, f ->
                val v1 = Version(a, b, c)
                val v2 = Version(d, e, f)
                v1.compareTo(v2).coerceIn(-1, 1) shouldBe -v2.compareTo(v1).coerceIn(-1, 1)
                (v1 == v2) shouldBe (v1.compareTo(v2) == 0)
                if (v1 == v2) v1.hashCode() shouldBe v2.hashCode()
            }
        }

    @Test
    fun `parse round trips toString for random versions`() =
        runBlocking {
            checkAll(Arb.int(0..Int.MAX_VALUE), Arb.int(0..1000), Arb.int(0..1000)) { a, b, c ->
                val v = Version(a, b, c, "rc.$b", "m$c")
                v.toString().toVersion() shouldBe v
                v.toString().toVersion().toString() shouldBe v.toString()
            }
        }

    // ---- extension functions ----

    @Test
    fun `nextMajor`() {
        assertEquals("2.0.0", "1.2.3".toVersion().nextMajor().toString())
        assertEquals("2.0.0", "1.2.3-rc.1+b".toVersion().nextMajor().toString())
        assertEquals("2.0.0-alpha", "1.2.3".toVersion().nextMajor("alpha").toString())
        assertEquals("1.0.0", "0.9.9".toVersion().nextMajor().toString())
        assertFailsWith<VersionFormatException> { Version(1).nextMajor("01") }
    }

    @Test
    fun `nextMinor`() {
        assertEquals("1.3.0", "1.2.3".toVersion().nextMinor().toString())
        assertEquals("1.3.0", "1.2.3-rc.1+b".toVersion().nextMinor().toString())
        assertEquals("1.3.0-alpha", "1.2.3".toVersion().nextMinor("alpha").toString())
        assertFailsWith<VersionFormatException> { Version(1).nextMinor("a..b") }
    }

    @Test
    fun `nextPatch on stable version`() {
        assertEquals("1.2.4", "1.2.3".toVersion().nextPatch().toString())
        assertEquals("1.2.4-alpha", "1.2.3".toVersion().nextPatch("alpha").toString())
        assertEquals("1.2.4", "1.2.3+b".toVersion().nextPatch().toString())
    }

    @Test
    fun `nextPatch on pre-release version drops the pre-release but keeps the number`() {
        assertEquals("1.2.3", "1.2.3-rc.1".toVersion().nextPatch().toString())
        assertEquals("1.2.3", "1.2.3-rc.1+b".toVersion().nextPatch().toString())
    }

    @Test
    fun `nextPatch on pre-release version with new pre-release increments the number`() {
        assertEquals("1.2.4-beta", "1.2.3-rc.1".toVersion().nextPatch("beta").toString())
    }

    @Test
    fun `nextPreRelease on stable version`() {
        assertEquals("1.2.4-0", "1.2.3".toVersion().nextPreRelease().toString())
        assertEquals("1.2.4-alpha", "1.2.3".toVersion().nextPreRelease("alpha").toString())
        assertEquals("1.2.4-0", "1.2.3+b".toVersion().nextPreRelease().toString())
    }

    @Test
    fun `nextPreRelease on pre-release version without identity increments the last numeric part`() {
        assertEquals("1.2.3-1", "1.2.3-0".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2", "1.2.3-alpha.1".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-alpha.0", "1.2.3-alpha".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-1.b", "1.2.3-0.b".toVersion().nextPreRelease().toString())
    }

    @Test
    fun `nextPreRelease increments last numeric part`() {
        assertEquals("1.2.3-a.1.b.3", "1.2.3-a.1.b.2".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-8.10", "1.2.3-8.9".toVersion().nextPreRelease().toString())
    }

    @Test
    fun `nextPreRelease with same identity increments`() {
        assertEquals("1.2.3-alpha.2", "1.2.3-alpha.1".toVersion().nextPreRelease("alpha").toString())
        assertEquals("1.2.3-alpha.0", "1.2.3-alpha".toVersion().nextPreRelease("alpha").toString())
    }

    @Test
    fun `nextPreRelease with different identity resets`() {
        assertEquals("1.2.3-beta", "1.2.3-alpha.5".toVersion().nextPreRelease("beta").toString())
    }

    @Test
    fun `nextPreRelease with dotted identity argument never matches the first part`() {
        assertEquals("1.2.3-alpha.5", "1.2.3-alpha.5".toVersion().nextPreRelease("alpha.5").toString())
    }

    @Test
    fun `nextPreRelease keeps the version numbers when already pre-release`() {
        val v = "3.4.5-rc.1".toVersion()
        val n = v.nextPreRelease()
        assertEquals(Triple(3, 4, 5), Triple(n.major, n.minor, n.patch))
    }

    @Test
    fun `inc dispatches to the right function`() {
        val v = "1.2.3-rc.1".toVersion()
        assertEquals(v.nextMajor(), v.inc(Inc.MAJOR))
        assertEquals(v.nextMinor(), v.inc(Inc.MINOR))
        assertEquals(v.nextPatch(), v.inc(Inc.PATCH))
        assertEquals(v.nextPreRelease(), v.inc(Inc.PRE_RELEASE))
        assertEquals("2.0.0-x", v.inc(Inc.MAJOR, "x").toString())
        assertEquals("1.3.0-x", v.inc(Inc.MINOR, "x").toString())
        assertEquals("1.2.4-x", v.inc(Inc.PATCH, "x").toString())
        assertEquals("1.2.3-x", v.inc(Inc.PRE_RELEASE, "x").toString())
    }

    @Test
    fun `inc leaves the original untouched`() {
        val v = "1.2.3-rc.1+b".toVersion()
        Inc.entries.forEach { v.inc(it, "x") }
        assertEquals("1.2.3-rc.1+b", v.toString())
    }

    @Test
    fun `Inc enum has four values in order`() {
        assertEquals(listOf("MAJOR", "MINOR", "PATCH", "PRE_RELEASE"), Inc.entries.map { it.name })
    }

    @Test
    fun `withoutSuffixes removes pre-release and build`() {
        assertEquals("1.2.3", "1.2.3-rc.1+b".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
        val w = "1.2.3-rc+b".toVersion().withoutSuffixes()
        assertNull(w.preRelease)
        assertNull(w.buildMetadata)
        assertFalse(w.isPreRelease)
    }

    @Test
    fun `satisfies helpers delegate to constraints`() {
        val v = "1.5.0".toVersion()
        assertTrue(v satisfies ">=1.0.0".toConstraint())
        assertFalse(v satisfies ">=2.0.0".toConstraint())
        assertTrue(v satisfiesAll listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint()))
        assertFalse(v satisfiesAll listOf(">=1.0.0".toConstraint(), "<1.5.0".toConstraint()))
        assertTrue(v satisfiesAll emptyList())
        assertTrue(v satisfiesAny listOf(">=2.0.0".toConstraint(), "<2.0.0".toConstraint()))
        assertFalse(v satisfiesAny listOf(">=2.0.0".toConstraint(), "<1.0.0".toConstraint()))
        assertFalse(v satisfiesAny emptyList())
    }

    // ---- exception ----

    @Test
    fun `VersionFormatException carries the message`() {
        assertEquals("boom", VersionFormatException("boom").message)
    }
}
