package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionExtensionsTest {
    // ---- nextMajor ----

    @Test
    fun `nextMajor resets minor and patch`() {
        assertEquals("2.0.0", "1.2.3".toVersion().nextMajor().toString())
        assertEquals("1.0.0", "0.9.9".toVersion().nextMajor().toString())
    }

    @Test
    fun `nextMajor drops pre-release and build`() {
        assertEquals("2.0.0", "1.2.3-rc.1+b".toVersion().nextMajor().toString())
        val v = "1.2.3+b".toVersion().nextMajor()
        assertNull(v.buildMetadata)
    }

    @Test
    fun `nextMajor with pre-release`() {
        assertEquals("2.0.0-alpha", "1.2.3".toVersion().nextMajor("alpha").toString())
        assertEquals("2.0.0-alpha.1", "1.2.3-beta".toVersion().nextMajor("alpha.1").toString())
        assertEquals("2.0.0-0", "1.2.3".toVersion().nextMajor("").toString())
    }

    @Test
    fun `nextMajor validates the pre-release`() {
        shouldThrow<VersionFormatException> { Version(1).nextMajor("a..b") }
    }

    // ---- nextMinor ----

    @Test
    fun `nextMinor resets patch`() {
        assertEquals("1.3.0", "1.2.3".toVersion().nextMinor().toString())
        assertEquals("1.1.0", "1.0.5-rc.1+b".toVersion().nextMinor().toString())
    }

    @Test
    fun `nextMinor with pre-release`() {
        assertEquals("1.3.0-beta", "1.2.3".toVersion().nextMinor("beta").toString())
        assertEquals("1.3.0-beta", "1.2.3-alpha".toVersion().nextMinor("beta").toString())
        shouldThrow<VersionFormatException> { Version(1).nextMinor("01") }
    }

    // ---- nextPatch ----

    @Test
    fun `nextPatch of a stable version adds one`() {
        assertEquals("1.2.4", "1.2.3".toVersion().nextPatch().toString())
        assertEquals("1.2.4", "1.2.3+build".toVersion().nextPatch().toString())
    }

    @Test
    fun `nextPatch of a pre-release only removes the pre-release`() {
        assertEquals("1.2.3", "1.2.3-rc.1".toVersion().nextPatch().toString())
        assertEquals("1.2.3", "1.2.3-rc.1+b".toVersion().nextPatch().toString())
    }

    @Test
    fun `nextPatch with pre-release always adds one`() {
        assertEquals("1.2.4-alpha", "1.2.3".toVersion().nextPatch("alpha").toString())
        assertEquals("1.2.4-alpha", "1.2.3-rc.1".toVersion().nextPatch("alpha").toString())
        shouldThrow<VersionFormatException> { Version(1).nextPatch("a b") }
    }

    // ---- nextPreRelease ----

    @Test
    fun `nextPreRelease of a stable version`() {
        assertEquals("1.2.4-0", "1.2.3".toVersion().nextPreRelease().toString())
        assertEquals("1.2.4-beta", "1.2.3".toVersion().nextPreRelease("beta").toString())
        assertEquals("1.2.4-0", "1.2.3+b".toVersion().nextPreRelease().toString())
    }

    @Test
    fun `nextPreRelease increments the same identity`() {
        assertEquals("1.2.4-beta.0", "1.2.4-beta".toVersion().nextPreRelease("beta").toString())
        assertEquals("1.2.4-beta.2", "1.2.4-beta.1".toVersion().nextPreRelease("beta").toString())
        assertEquals("1.2.4-beta.2", "1.2.4-beta.1+b".toVersion().nextPreRelease("beta").toString())
    }

    @Test
    fun `nextPreRelease with another identity switches to it`() {
        assertEquals("1.2.4-rc", "1.2.4-beta.3".toVersion().nextPreRelease("rc").toString())
    }

    @Test
    fun `nextPreRelease without an argument increments the current one`() {
        assertEquals("1.2.4-beta.2", "1.2.4-beta.1".toVersion().nextPreRelease().toString())
        assertEquals("1.2.4-beta.0", "1.2.4-beta".toVersion().nextPreRelease().toString())
        assertEquals("1.2.4-1", "1.2.4-0".toVersion().nextPreRelease().toString())
    }

    @Test
    fun `nextPreRelease keeps major and minor`() {
        val v = "3.4.5".toVersion().nextPreRelease("a")
        assertEquals(Triple(3, 4, 6), Triple(v.major, v.minor, v.patch))
        val w = "3.4.6-a".toVersion().nextPreRelease("a")
        assertEquals(Triple(3, 4, 6), Triple(w.major, w.minor, w.patch))
    }

    @Test
    fun `repeated nextPreRelease makes a growing sequence`() {
        var v = "1.0.0".toVersion()
        val seen = mutableListOf<String>()
        repeat(4) {
            v = v.nextPreRelease("rc")
            seen += v.toString()
        }
        assertEquals(listOf("1.0.1-rc", "1.0.1-rc.0", "1.0.1-rc.1", "1.0.1-rc.2"), seen)
        assertEquals(seen.map { it.toVersion() }, seen.map { it.toVersion() }.sorted())
    }

    // ---- inc ----

    @ParameterizedTest
    @CsvSource(
        "1.2.3, MAJOR, 2.0.0",
        "1.2.3, MINOR, 1.3.0",
        "1.2.3, PATCH, 1.2.4",
        "1.2.3, PRE_RELEASE, 1.2.4-0",
        "1.2.3-rc.1, PATCH, 1.2.3",
        "1.2.3-rc.1, PRE_RELEASE, 1.2.3-rc.2",
        "1.2.3-rc.1, MINOR, 1.3.0",
        "1.2.3-rc.1, MAJOR, 2.0.0",
    )
    fun `inc without pre-release`(
        from: String,
        by: Inc,
        expected: String,
    ) {
        assertEquals(expected, from.toVersion().inc(by).toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3, MAJOR, 2.0.0-x",
        "1.2.3, MINOR, 1.3.0-x",
        "1.2.3, PATCH, 1.2.4-x",
        "1.2.3, PRE_RELEASE, 1.2.4-x",
        "1.2.4-x, PRE_RELEASE, 1.2.4-x.0",
        "1.2.4-x.4, PRE_RELEASE, 1.2.4-x.5",
    )
    fun `inc with pre-release`(
        from: String,
        by: Inc,
        expected: String,
    ) {
        assertEquals(expected, from.toVersion().inc(by, "x").toString())
    }

    @Test
    fun `inc matches the dedicated functions`() {
        val v = "4.5.6-rc.1".toVersion()
        v.inc(Inc.MAJOR, "a") shouldBe v.nextMajor("a")
        v.inc(Inc.MINOR, "a") shouldBe v.nextMinor("a")
        v.inc(Inc.PATCH, "a") shouldBe v.nextPatch("a")
        v.inc(Inc.PRE_RELEASE, "a") shouldBe v.nextPreRelease("a")
    }

    @Test
    fun `results are new and the original is unchanged`() {
        val v = "1.2.3-rc.1+b".toVersion()
        Inc.values().forEach { v.inc(it, "x") }
        assertEquals("1.2.3-rc.1+b", v.toString())
    }

    // ---- Inc enum ----

    @Test
    fun `Inc has four entries in order`() {
        assertEquals(listOf("MAJOR", "MINOR", "PATCH", "PRE_RELEASE"), Inc.entries.map { it.name })
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
        assertEquals(0, Inc.MAJOR.ordinal)
        assertEquals(3, Inc.PRE_RELEASE.ordinal)
    }

    // ---- withoutSuffixes ----

    @Test
    fun `withoutSuffixes removes pre-release and build`() {
        assertEquals("1.2.3", "1.2.3-rc.1+b".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3-rc.1".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3+b".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
        val v = "1.2.3-rc.1+b".toVersion().withoutSuffixes()
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertFalse(v.isPreRelease)
        assertTrue(v.isStable)
    }

    // ---- satisfies ----

    @Test
    fun `satisfies a constraint`() {
        val v = "1.5.0".toVersion()
        assertTrue(v satisfies ">=1.0.0".toConstraint())
        assertTrue(v satisfies "^1.2.0".toConstraint())
        assertFalse(v satisfies ">=2.0.0".toConstraint())
        assertFalse(v satisfies "<1.5.0".toConstraint())
        assertTrue(v satisfies "1.5.0".toConstraint())
    }

    @Test
    fun `satisfiesAll needs every constraint`() {
        val v = "1.5.0".toVersion()
        assertTrue(v satisfiesAll listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint()))
        assertFalse(v satisfiesAll listOf(">=1.0.0".toConstraint(), "<1.5.0".toConstraint()))
        assertTrue(v satisfiesAll emptyList())
    }

    @Test
    fun `satisfiesAny needs one constraint`() {
        val v = "1.5.0".toVersion()
        assertTrue(v satisfiesAny listOf(">=3.0.0".toConstraint(), "<2.0.0".toConstraint()))
        assertFalse(v satisfiesAny listOf(">=3.0.0".toConstraint(), "<1.0.0".toConstraint()))
        assertFalse(v satisfiesAny emptyList())
    }

    // ---- string extensions ----

    @Test
    fun `toPreRelease builds a PreRelease`() {
        assertEquals("a.1", "a.1".toPreRelease().toString())
        assertEquals("0", "".toPreRelease().toString())
        shouldThrow<VersionFormatException> { "a..b".toPreRelease() }
    }
}
