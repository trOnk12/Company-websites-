package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class IncrementTests {
    private fun v(s: String) = s.toVersion()

    // ---- nextMajor ----

    @ParameterizedTest
    @CsvSource("1.2.3, 2.0.0", "0.9.9, 1.0.0", "9.0.0, 10.0.0", "1.0.0, 2.0.0", "0.0.0, 1.0.0")
    fun nextMajorResetsMinorAndPatch(input: String, expected: String) {
        assertEquals(expected, v(input).nextMajor().toString())
    }

    @Test
    fun nextMajorDropsBuildMetadata() {
        assertEquals("2.0.0", v("1.2.3+build").nextMajor().toString())
        assertNull(v("1.2.3+build").nextMajor().buildMetadata)
    }

    @Test
    fun nextMajorOfPreReleaseGivesNextMajor() {
        assertEquals("2.0.0", v("1.2.3-rc.1").nextMajor().toString())
    }

    @Test
    fun nextMajorWithPreRelease() {
        assertEquals("2.0.0-alpha", v("1.2.3").nextMajor("alpha").toString())
        assertEquals("2.0.0-beta.1", v("1.2.3-rc.1").nextMajor("beta.1").toString())
        assertEquals("2.0.0-0", v("1.2.3").nextMajor("0").toString())
    }

    @Test
    fun nextMajorRejectsInvalidPreRelease() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("01") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("a..b") }
    }

    // ---- nextMinor ----

    @ParameterizedTest
    @CsvSource("1.2.3, 1.3.0", "1.0.0, 1.1.0", "0.9.9, 0.10.0", "1.9.0, 1.10.0")
    fun nextMinorResetsPatch(input: String, expected: String) {
        assertEquals(expected, v(input).nextMinor().toString())
    }

    @Test
    fun nextMinorDropsSuffixes() {
        assertEquals("1.3.0", v("1.2.3+b").nextMinor().toString())
        assertEquals("1.3.0", v("1.2.3-rc.1").nextMinor().toString())
    }

    @Test
    fun nextMinorWithPreRelease() {
        assertEquals("1.3.0-alpha", v("1.2.3").nextMinor("alpha").toString())
        assertEquals("1.3.0-rc.1", v("1.2.3-beta").nextMinor("rc.1").toString())
    }

    // ---- nextPatch ----

    @ParameterizedTest
    @CsvSource("1.2.3, 1.2.4", "0.0.0, 0.0.1", "1.2.9, 1.2.10")
    fun nextPatchOfStable(input: String, expected: String) {
        assertEquals(expected, v(input).nextPatch().toString())
    }

    @Test
    fun nextPatchOfPreReleaseOnlyRemovesPreRelease() {
        assertEquals("1.2.3", v("1.2.3-rc.1").nextPatch().toString())
        assertEquals("1.0.0", v("1.0.0-alpha").nextPatch().toString())
    }

    @Test
    fun nextPatchDropsBuildMetadata() {
        assertEquals("1.2.4", v("1.2.3+b").nextPatch().toString())
        assertEquals("1.2.3", v("1.2.3-rc.1+b").nextPatch().toString())
    }

    @Test
    fun nextPatchWithPreReleaseProducesPreReleaseOfNextPatch() {
        assertEquals("1.2.4-alpha", v("1.2.3").nextPatch("alpha").toString())
        assertEquals("1.2.4-beta", v("1.2.3-alpha").nextPatch("beta").toString())
    }

    // ---- nextPreRelease ----

    @Test
    fun nextPreReleaseOfStableBumpsPatchAndStartsAtZero() {
        assertEquals("1.2.4-0", v("1.2.3").nextPreRelease().toString())
        assertEquals("1.2.4-0", v("1.2.3+b").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseOfStableWithIdentity() {
        assertEquals("1.2.4-alpha", v("1.2.3").nextPreRelease("alpha").toString())
        assertEquals("1.2.4-alpha.1", v("1.2.3").nextPreRelease("alpha.1").toString())
    }

    @Test
    fun nextPreReleaseIncrementsLastNumericPart() {
        assertEquals("1.2.3-1", v("1.2.3-0").nextPreRelease().toString())
        assertEquals("1.2.3-10", v("1.2.3-9").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.10", v("1.2.3-alpha.9").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseAppendsZeroWhenNothingNumeric() {
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.beta.0", v("1.2.3-alpha.beta").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseWithSameIdentityIncrements() {
        assertEquals("1.2.3-alpha.1", v("1.2.3-alpha.0").nextPreRelease("alpha").toString())
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease("alpha").toString())
        assertEquals("1.2.3-rc.6", v("1.2.3-rc.5").nextPreRelease("rc").toString())
    }

    @Test
    fun nextPreReleaseWithDifferentIdentityReplaces() {
        assertEquals("1.2.3-beta", v("1.2.3-alpha.5").nextPreRelease("beta").toString())
        assertEquals("1.2.3-beta.1", v("1.2.3-alpha.5").nextPreRelease("beta.1").toString())
    }

    @Test
    fun nextPreReleaseKeepsCoreOfPreRelease() {
        assertEquals("2.0.0-rc.2", v("2.0.0-rc.1").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseDropsBuildMetadata() {
        assertEquals("1.2.3-rc.2", v("1.2.3-rc.1+b").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseResultsOrderAfterOriginal() {
        var current = v("1.0.0-alpha")
        repeat(15) {
            val next = current.nextPreRelease()
            assertTrue(next > current, "$next should be > $current")
            current = next
        }
        assertEquals("1.0.0-alpha.14", current.toString())
    }

    @Test
    fun nextPreReleaseRejectsInvalidIdentity() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPreRelease("01") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPreRelease("a_b") }
    }

    // ---- inc ----

    @Test
    fun incDelegatesToNextFunctions() {
        val base = v("1.2.3-rc.1")
        assertEquals(base.nextMajor(), base.inc(Inc.MAJOR))
        assertEquals(base.nextMinor(), base.inc(Inc.MINOR))
        assertEquals(base.nextPatch(), base.inc(Inc.PATCH))
        assertEquals(base.nextPreRelease(), base.inc(Inc.PRE_RELEASE))
        assertEquals("2.0.0-x", base.inc(Inc.MAJOR, "x").toString())
        assertEquals("1.3.0-x", base.inc(Inc.MINOR, "x").toString())
        assertEquals("1.2.4-x", base.inc(Inc.PATCH, "x").toString())
        assertEquals("1.2.3-x", base.inc(Inc.PRE_RELEASE, "x").toString())
    }

    @Test
    fun incOnStable() {
        val base = v("1.2.3")
        assertEquals("2.0.0", base.inc(Inc.MAJOR).toString())
        assertEquals("1.3.0", base.inc(Inc.MINOR).toString())
        assertEquals("1.2.4", base.inc(Inc.PATCH).toString())
        assertEquals("1.2.4-0", base.inc(Inc.PRE_RELEASE).toString())
    }

    @Test
    fun incEnumHasFourValues() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.values().toList())
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
        assertEquals(4, Inc.entries.size)
    }

    @Test
    fun incrementsDoNotMutateOriginal() {
        val base = v("1.2.3-rc.1+b")
        base.nextMajor(); base.nextMinor(); base.nextPatch(); base.nextPreRelease()
        assertEquals("1.2.3-rc.1+b", base.toString())
    }

    @Test
    fun incrementedVersionsAreGreater() {
        val base = v("1.2.3")
        assertTrue(base.nextMajor() > base)
        assertTrue(base.nextMinor() > base)
        assertTrue(base.nextPatch() > base)
        assertTrue(base.nextPreRelease() > base)
        assertTrue(base.nextPreRelease() < base.nextPatch())
    }

    // ---- withoutSuffixes ----

    @Test
    fun withoutSuffixesRemovesPreReleaseAndBuild() {
        assertEquals("1.2.3", v("1.2.3-rc.1+b").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3-rc.1").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3+b").withoutSuffixes().toString())
        val plain = v("1.2.3").withoutSuffixes()
        assertEquals("1.2.3", plain.toString())
        assertNull(plain.preRelease)
        assertNull(plain.buildMetadata)
    }

    @Test
    fun withoutSuffixesMakesStableWhenMajorPositive() {
        assertTrue(v("1.0.0-rc.1").withoutSuffixes().isStable)
    }
}
