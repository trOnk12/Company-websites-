package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IncTest {
    private fun v(s: String) = s.toVersion()

    @Test
    fun enumHasFourValuesInOrder() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.values().toList())
    }

    @Test
    fun nextMajor() {
        assertEquals("2.0.0", v("1.2.3").nextMajor().toString())
        assertEquals("1.0.0", v("0.9.9").nextMajor().toString())
    }

    @Test
    fun nextMajorDropsBuildMetadata() {
        assertEquals("2.0.0", v("1.2.3+build").nextMajor().toString())
    }

    @Test
    fun nextMajorWithPreRelease() {
        assertEquals("2.0.0-alpha", v("1.2.3").nextMajor("alpha").toString())
        assertEquals("2.0.0-beta.1", v("1.2.3-alpha").nextMajor("beta.1").toString())
    }

    @Test
    fun nextMinor() {
        assertEquals("1.3.0", v("1.2.3").nextMinor().toString())
        assertEquals("1.3.0", v("1.2.3+b").nextMinor().toString())
    }

    @Test
    fun nextMinorWithPreRelease() {
        assertEquals("1.3.0-rc", v("1.2.3").nextMinor("rc").toString())
    }

    @Test
    fun nextPatch() {
        assertEquals("1.2.4", v("1.2.3").nextPatch().toString())
        assertEquals("1.2.4", v("1.2.3+b").nextPatch().toString())
    }

    @Test
    fun nextPatchOfPreReleaseOnlyDropsSuffix() {
        assertEquals("1.2.3", v("1.2.3-alpha.1").nextPatch().toString())
    }

    @Test
    fun nextPatchWithPreRelease() {
        assertEquals("1.2.4-alpha", v("1.2.3").nextPatch("alpha").toString())
        assertEquals("1.2.4-beta", v("1.2.3-alpha").nextPatch("beta").toString())
    }

    @Test
    fun nextPreReleaseOnStableStartsAtZero() {
        assertEquals("1.2.4-0", v("1.2.3").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseWithNameOnStable() {
        assertEquals("1.2.4-alpha", v("1.2.3").nextPreRelease("alpha").toString())
    }

    @Test
    fun nextPreReleaseIncrementsExisting() {
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease().toString())
        assertEquals("1.2.3-1", v("1.2.3-0").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseSameIdentityIncrements() {
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease("alpha").toString())
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease("alpha").toString())
    }

    @Test
    fun nextPreReleaseDifferentIdentityReplaces() {
        assertEquals("1.2.3-beta", v("1.2.3-alpha.5").nextPreRelease("beta").toString())
    }

    @Test
    fun nextPreReleaseKeepsPatchOfPreRelease() {
        assertEquals("1.0.0-alpha.1", v("1.0.0-alpha.0").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseDropsBuild() {
        assertEquals("1.0.0-a.1", v("1.0.0-a.0+b").nextPreRelease().toString())
    }

    @Test
    fun invalidPreReleaseArgumentThrows() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("01") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMinor("a..b") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPatch("a_b") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPreRelease("a b") }
    }

    @Test
    fun incDispatches() {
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
    fun originalIsUnchanged() {
        val base = v("1.2.3-a.1+b")
        Inc.values().forEach { base.inc(it) }
        assertEquals("1.2.3-a.1+b", base.toString())
    }

    @Test
    fun withoutSuffixes() {
        assertEquals("1.2.3", v("1.2.3-a.1+b").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3+b").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3").withoutSuffixes().toString())
    }

    @Test
    fun incrementedVersionsAreGreater() {
        val base = v("1.2.3")
        Inc.values().forEach { assert(base.inc(it) > base) { "$it" } }
    }
}
