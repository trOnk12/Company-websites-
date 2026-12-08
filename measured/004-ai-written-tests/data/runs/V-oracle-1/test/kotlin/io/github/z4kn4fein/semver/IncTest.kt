package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class IncTest {
    private fun v(s: String) = s.toVersion()

    @Test
    fun enumHasFourEntries() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.values().toList())
    }

    // ---------- nextMajor ----------

    @Test
    fun nextMajorResetsMinorAndPatch() {
        assertEquals("2.0.0", v("1.2.3").nextMajor().toString())
        assertEquals("1.0.0", v("0.9.9").nextMajor().toString())
    }

    @Test
    fun nextMajorDropsPreReleaseAndBuild() {
        assertEquals("2.0.0", v("1.2.3-alpha.1+b").nextMajor().toString())
        assertEquals(null, v("1.2.3-alpha+b").nextMajor().buildMetadata)
    }

    @Test
    fun nextMajorWithPreRelease() {
        assertEquals("2.0.0-beta", v("1.2.3").nextMajor("beta").toString())
        assertEquals("2.0.0-beta.1", v("1.2.3-rc.1").nextMajor("beta.1").toString())
    }

    @Test
    fun nextMajorValidatesPreRelease() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("01") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("a..b") }
    }

    @Test
    fun nextMajorOverflowFails() {
        assertFailsWith<VersionFormatException> { Version(Int.MAX_VALUE).nextMajor() }
    }

    // ---------- nextMinor ----------

    @Test
    fun nextMinorResetsPatch() {
        assertEquals("1.3.0", v("1.2.3").nextMinor().toString())
        assertEquals("0.1.0", v("0.0.9").nextMinor().toString())
    }

    @Test
    fun nextMinorDropsPreReleaseAndBuild() {
        assertEquals("1.3.0", v("1.2.3-alpha.1+b").nextMinor().toString())
    }

    @Test
    fun nextMinorWithPreRelease() {
        assertEquals("1.3.0-beta", v("1.2.3").nextMinor("beta").toString())
        assertEquals("1.3.0-rc.0", v("1.2.3-alpha").nextMinor("rc.0").toString())
    }

    @Test
    fun nextMinorValidatesPreRelease() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMinor("x_y") }
    }

    // ---------- nextPatch ----------

    @Test
    fun nextPatchOnStable() {
        assertEquals("1.2.4", v("1.2.3").nextPatch().toString())
        assertEquals("1.2.4", v("1.2.3+build").nextPatch().toString())
    }

    @Test
    fun nextPatchOnPreReleaseOnlyDropsPreRelease() {
        assertEquals("1.2.3", v("1.2.3-alpha.1").nextPatch().toString())
        assertEquals("1.2.3", v("1.2.3-alpha.1+b").nextPatch().toString())
        assertEquals("1.0.0", v("1.0.0-0").nextPatch().toString())
    }

    @Test
    fun nextPatchWithPreReleaseProducesPreReleaseOfNextPatch() {
        assertEquals("1.2.4-beta", v("1.2.3").nextPatch("beta").toString())
        assertEquals("1.2.4-beta", v("1.2.3-alpha").nextPatch("beta").toString())
        assertEquals("1.2.4-beta.1", v("1.2.3-beta.1").nextPatch("beta.1").toString())
    }

    @Test
    fun nextPatchValidatesPreRelease() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPatch("00") }
    }

    // ---------- nextPreRelease ----------

    @Test
    fun nextPreReleaseOnStableStartsAtNextPatchWithZero() {
        assertEquals("1.2.4-0", v("1.2.3").nextPreRelease().toString())
        assertEquals("1.2.4-0", v("1.2.3+b").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseOnStableWithIdentity() {
        assertEquals("1.2.4-alpha", v("1.2.3").nextPreRelease("alpha").toString())
        assertEquals("1.2.4-alpha.1", v("1.2.3").nextPreRelease("alpha.1").toString())
    }

    @Test
    fun nextPreReleaseIncrementsLastNumericPart() {
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease().toString())
        assertEquals("1.2.3-1", v("1.2.3-0").nextPreRelease().toString())
        assertEquals("1.2.3-11", v("1.2.3-10").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.10", v("1.2.3-alpha.9").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseAppendsZeroWhenNoNumericPart() {
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.beta.0", v("1.2.3-alpha.beta").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseKeepsPatchOfPreReleaseVersion() {
        assertEquals(3, v("1.2.3-alpha.1").nextPreRelease().patch)
    }

    @Test
    fun nextPreReleaseWithSameIdentityIncrements() {
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease("alpha").toString())
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease("alpha").toString())
    }

    @Test
    fun nextPreReleaseWithDifferentIdentityReplaces() {
        assertEquals("1.2.3-beta", v("1.2.3-alpha.5").nextPreRelease("beta").toString())
        assertEquals("1.2.3-beta.1", v("1.2.3-alpha.5").nextPreRelease("beta.1").toString())
    }

    @Test
    fun nextPreReleaseDropsBuildMetadata() {
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1+b").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseValidates() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPreRelease("01") }
    }

    @Test
    fun nextPreReleaseIsGreaterThanOriginal() {
        listOf("1.0.0", "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-0", "1.0.0-rc.9").forEach {
            val a = v(it)
            assertTrue(a.nextPreRelease() > a, it)
        }
    }

    // ---------- inc ----------

    @Test
    fun incDelegatesToNextFunctions() {
        val base = listOf("1.2.3", "1.2.3-alpha.1", "0.0.0", "1.2.3+b")
        for (s in base) {
            for (pre in listOf(null, "beta", "x.1")) {
                assertEquals(v(s).nextMajor(pre).toString(), v(s).inc(Inc.MAJOR, pre).toString())
                assertEquals(v(s).nextMinor(pre).toString(), v(s).inc(Inc.MINOR, pre).toString())
                assertEquals(v(s).nextPatch(pre).toString(), v(s).inc(Inc.PATCH, pre).toString())
                assertEquals(v(s).nextPreRelease(pre).toString(), v(s).inc(Inc.PRE_RELEASE, pre).toString())
            }
        }
    }

    @Test
    fun incExamples() {
        val v = v("1.2.3")
        assertEquals("2.0.0", v.inc(Inc.MAJOR).toString())
        assertEquals("1.3.0", v.inc(Inc.MINOR).toString())
        assertEquals("1.2.4", v.inc(Inc.PATCH).toString())
        assertEquals("1.2.4-0", v.inc(Inc.PRE_RELEASE).toString())
        assertEquals("1.2.4-rc", v.inc(Inc.PRE_RELEASE, "rc").toString())
    }

    @Test
    fun incDoesNotModifyOriginal() {
        val v = v("1.2.3-alpha.1+b")
        Inc.values().forEach { v.inc(it, "x") }
        assertEquals("1.2.3-alpha.1+b", v.toString())
    }

    @Test
    fun incResultsAreGreaterThanOriginalForStableVersions() {
        val v = v("1.2.3")
        Inc.values().forEach { assertTrue(v.inc(it) > v, it.name) }
    }

    // ---------- withoutSuffixes ----------

    @Test
    fun withoutSuffixesRemovesPreReleaseAndBuild() {
        assertEquals("1.2.3", v("1.2.3-alpha.1+b").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3-alpha.1").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3+b").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3").withoutSuffixes().toString())
        assertEquals(null, v("1.2.3-a+b").withoutSuffixes().preRelease)
        assertEquals(null, v("1.2.3-a+b").withoutSuffixes().buildMetadata)
    }
}
