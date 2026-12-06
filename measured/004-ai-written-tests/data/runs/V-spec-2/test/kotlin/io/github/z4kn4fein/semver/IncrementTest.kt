package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class IncrementTest {
    private fun v(s: String) = s.toVersion()

    @Test
    fun nextMajor() {
        assertEquals("2.0.0", v("1.2.3").nextMajor().toString())
        assertEquals("1.0.0", v("0.9.9").nextMajor().toString())
    }

    @Test
    fun nextMajorDropsBuildMetadata() {
        assertNull(v("1.2.3+b").nextMajor().buildMetadata)
    }

    @Test
    fun nextMajorWithPreRelease() {
        assertEquals("2.0.0-alpha", v("1.2.3").nextMajor("alpha").toString())
        assertEquals("2.0.0-alpha.1", v("1.2.3-rc.1+b").nextMajor("alpha.1").toString())
    }

    @Test
    fun nextMinor() {
        assertEquals("1.3.0", v("1.2.3").nextMinor().toString())
        assertEquals("1.3.0-beta", v("1.2.3").nextMinor("beta").toString())
        assertNull(v("1.2.3+b").nextMinor().buildMetadata)
    }

    @Test
    fun nextPatch() {
        assertEquals("1.2.4", v("1.2.3").nextPatch().toString())
        assertEquals("1.2.4-beta", v("1.2.3").nextPatch("beta").toString())
        assertNull(v("1.2.3+b").nextPatch().buildMetadata)
    }

    @Test
    fun nextPatchOfPreReleaseOnlyRemovesPreRelease() {
        assertEquals("1.2.3", v("1.2.3-rc.1").nextPatch().toString())
        assertEquals("1.2.3", v("1.2.3-rc.1+b").nextPatch().toString())
    }

    @Test
    fun nextPatchOfPreReleaseWithNewPreReleaseBumpsPatch() {
        assertEquals("1.2.4-beta", v("1.2.3-rc.1").nextPatch("beta").toString())
    }

    @Test
    fun nextPreReleaseOfStableBumpsPatchAndStartsAtZero() {
        assertEquals("1.2.4-0", v("1.2.3").nextPreRelease().toString())
        assertEquals("1.2.4-beta", v("1.2.3").nextPreRelease("beta").toString())
    }

    @Test
    fun nextPreReleaseIncrementsExisting() {
        assertEquals("1.2.3-1", v("1.2.3-0").nextPreRelease().toString())
        assertEquals("1.2.3-rc.2", v("1.2.3-rc.1").nextPreRelease().toString())
        assertEquals("1.2.3-rc.0", v("1.2.3-rc").nextPreRelease().toString())
        assertEquals("1.2.3-rc.10", v("1.2.3-rc.9").nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseSameIdentityIncrements() {
        assertEquals("1.2.3-rc.2", v("1.2.3-rc.1").nextPreRelease("rc").toString())
        assertEquals("1.2.3-rc.0", v("1.2.3-rc").nextPreRelease("rc").toString())
    }

    @Test
    fun nextPreReleaseDifferentIdentityReplaces() {
        assertEquals("1.2.3-beta", v("1.2.3-alpha.4").nextPreRelease("beta").toString())
    }

    @Test
    fun nextPreReleaseDropsBuildMetadata() {
        assertNull(v("1.2.3-a.1+b").nextPreRelease().buildMetadata)
    }

    @Test
    fun invalidPreReleaseArgumentRejected() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("01") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMinor("a..b") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPatch("a_b") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPreRelease("a b") }
    }

    @Test
    fun incDispatches() {
        val base = v("1.2.3-rc.1")
        assertEquals(base.nextMajor("x"), base.inc(Inc.MAJOR, "x"))
        assertEquals(base.nextMinor("x"), base.inc(Inc.MINOR, "x"))
        assertEquals(base.nextPatch("x"), base.inc(Inc.PATCH, "x"))
        assertEquals(base.nextPreRelease("x"), base.inc(Inc.PRE_RELEASE, "x"))
        assertEquals(base.nextMajor(), base.inc(Inc.MAJOR))
        assertEquals(base.nextMinor(), base.inc(Inc.MINOR))
        assertEquals(base.nextPatch(), base.inc(Inc.PATCH))
        assertEquals(base.nextPreRelease(), base.inc(Inc.PRE_RELEASE))
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3, MAJOR, 2.0.0",
        "1.2.3, MINOR, 1.3.0",
        "1.2.3, PATCH, 1.2.4",
        "1.2.3, PRE_RELEASE, 1.2.4-0",
        "1.2.3-0, PRE_RELEASE, 1.2.3-1",
        "1.2.3-a.1, PATCH, 1.2.3",
        "0.0.0, MINOR, 0.1.0",
    )
    fun incTable(
        from: String,
        by: Inc,
        expected: String,
    ) {
        assertEquals(expected, v(from).inc(by).toString())
    }

    @Test
    fun enumHasFourValues() {
        assertEquals(listOf("MAJOR", "MINOR", "PATCH", "PRE_RELEASE"), Inc.values().map { it.name })
    }

    @Test
    fun incrementedVersionsAreGreaterThanOriginal() {
        listOf("1.2.3", "1.2.3-rc.1", "0.0.0", "1.0.0-a.9").forEach {
            val base = v(it)
            assertEquals(true, base.nextMajor() > base, "major $it")
            assertEquals(true, base.nextMinor() > base, "minor $it")
            assertEquals(true, base.nextPatch() > base, "patch $it")
            assertEquals(true, base.nextPreRelease() > base, "pre $it")
        }
    }
}
