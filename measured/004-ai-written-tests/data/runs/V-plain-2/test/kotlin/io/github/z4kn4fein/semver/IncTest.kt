package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class IncTest {
    @Test
    fun `enum has four values in order`() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.values().toList())
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
    }

    // ---------- nextMajor ----------

    @ParameterizedTest
    @CsvSource(
        "0.0.0,1.0.0",
        "1.2.3,2.0.0",
        "1.2.3-alpha.1,2.0.0",
        "1.2.3+build,2.0.0",
        "1.2.3-alpha+build,2.0.0",
        "9.9.9,10.0.0",
    )
    fun nextMajor(input: String, expected: String) {
        assertEquals(expected, input.toVersion().nextMajor().toString())
    }

    @Test
    fun `nextMajor with pre-release`() {
        assertEquals("2.0.0-alpha", Version(1, 2, 3).nextMajor("alpha").toString())
        assertEquals("2.0.0-alpha.1", Version(1, 2, 3, "beta", "b").nextMajor("alpha.1").toString())
        assertEquals("2.0.0-0", Version(1, 2, 3).nextMajor("").toString())
    }

    @Test
    fun `nextMajor with invalid pre-release throws`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).nextMajor("a..b") }
    }

    // ---------- nextMinor ----------

    @ParameterizedTest
    @CsvSource(
        "0.0.0,0.1.0",
        "1.2.3,1.3.0",
        "1.2.3-alpha.1,1.3.0",
        "1.2.3+build,1.3.0",
        "1.9.9,1.10.0",
    )
    fun nextMinor(input: String, expected: String) {
        assertEquals(expected, input.toVersion().nextMinor().toString())
    }

    @Test
    fun `nextMinor with pre-release`() {
        assertEquals("1.3.0-beta", Version(1, 2, 3).nextMinor("beta").toString())
        assertEquals("1.3.0-beta", Version(1, 2, 3, "beta").nextMinor("beta").toString())
    }

    // ---------- nextPatch ----------

    @ParameterizedTest
    @CsvSource(
        "0.0.0,0.0.1",
        "1.2.3,1.2.4",
        "1.2.3+build,1.2.4",
        "1.2.3-alpha,1.2.3",
        "1.2.3-alpha.1+build,1.2.3",
        "1.2.9,1.2.10",
    )
    fun nextPatch(input: String, expected: String) {
        assertEquals(expected, input.toVersion().nextPatch().toString())
    }

    @Test
    fun `nextPatch with pre-release always bumps the patch`() {
        assertEquals("1.2.4-beta", Version(1, 2, 3).nextPatch("beta").toString())
        assertEquals("1.2.4-beta", Version(1, 2, 3, "alpha").nextPatch("beta").toString())
        assertEquals("1.2.4-alpha", Version(1, 2, 3, "alpha").nextPatch("alpha").toString())
    }

    // ---------- nextPreRelease ----------

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4-0",
        "1.2.3+build,1.2.4-0",
        "1.2.3-0,1.2.3-1",
        "1.2.3-1,1.2.3-2",
        "1.2.3-9,1.2.3-10",
        "1.2.3-alpha,1.2.3-alpha.0",
        "1.2.3-alpha.0,1.2.3-alpha.1",
        "1.2.3-alpha.1,1.2.3-alpha.2",
        "1.2.3-alpha.9,1.2.3-alpha.10",
        "1.2.3-alpha.1.beta,1.2.3-alpha.2.beta",
        "1.2.3-alpha.beta,1.2.3-alpha.beta.0",
        "1.2.3-alpha.1+build,1.2.3-alpha.2",
        "0.0.0,0.0.1-0",
    )
    fun `nextPreRelease without identifier`(input: String, expected: String) {
        assertEquals(expected, input.toVersion().nextPreRelease().toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,alpha,1.2.4-alpha",
        "1.2.3,alpha.1,1.2.4-alpha.1",
        "1.2.3-alpha,alpha,1.2.3-alpha.0",
        "1.2.3-alpha.1,alpha,1.2.3-alpha.2",
        "1.2.3-alpha.1,beta,1.2.3-beta",
        "1.2.3-beta.5,alpha,1.2.3-alpha",
        "1.2.3-0,alpha,1.2.3-alpha",
        "1.2.3-1,1,1.2.3-2",
    )
    fun `nextPreRelease with identifier`(input: String, id: String, expected: String) {
        assertEquals(expected, input.toVersion().nextPreRelease(id).toString())
    }

    @Test
    fun `nextPreRelease identity is the first part only`() {
        // identity of 1.0.0-alpha.1 is "alpha", so "alpha.1" is not a match and replaces the pre-release
        assertEquals("1.0.0-alpha.1", Version(1, 0, 0, "alpha.1").nextPreRelease("alpha.1").toString())
    }

    @Test
    fun `nextPreRelease with blank identifier starts at 0`() {
        assertEquals("1.2.4-0", Version(1, 2, 3).nextPreRelease("").toString())
    }

    @Test
    fun `nextPreRelease with invalid identifier throws`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0).nextPreRelease("bad_one") }
    }

    @Test
    fun `repeated nextPreRelease counts up`() {
        var v = Version(1, 0, 0)
        val seen = mutableListOf<String>()
        repeat(4) {
            v = v.nextPreRelease("rc")
            seen += v.toString()
        }
        assertEquals(listOf("1.0.1-rc", "1.0.1-rc.0", "1.0.1-rc.1", "1.0.1-rc.2"), seen)
    }

    // ---------- inc ----------

    @Test
    fun `inc dispatches to the matching function`() {
        val v = Version(1, 2, 3, "alpha.1", "b")
        assertEquals(v.nextMajor(), v.inc(Inc.MAJOR))
        assertEquals(v.nextMinor(), v.inc(Inc.MINOR))
        assertEquals(v.nextPatch(), v.inc(Inc.PATCH))
        assertEquals(v.nextPreRelease(), v.inc(Inc.PRE_RELEASE))
    }

    @Test
    fun `inc passes the pre-release argument along`() {
        val v = Version(1, 2, 3)
        assertEquals("2.0.0-x", v.inc(Inc.MAJOR, "x").toString())
        assertEquals("1.3.0-x", v.inc(Inc.MINOR, "x").toString())
        assertEquals("1.2.4-x", v.inc(Inc.PATCH, "x").toString())
        assertEquals("1.2.4-x", v.inc(Inc.PRE_RELEASE, "x").toString())
    }

    @Test
    fun `inc returns a new version and leaves the original alone`() {
        val v = Version(1, 2, 3, "alpha")
        for (by in Inc.values()) v.inc(by)
        assertEquals("1.2.3-alpha", v.toString())
    }

    // ---------- withoutSuffixes ----------

    @Test
    fun `withoutSuffixes strips pre-release and build metadata`() {
        assertEquals("1.2.3", Version(1, 2, 3, "alpha.1", "b").withoutSuffixes().toString())
        assertEquals("1.2.3", Version(1, 2, 3, "alpha").withoutSuffixes().toString())
        assertEquals("1.2.3", Version(1, 2, 3, buildMetadata = "b").withoutSuffixes().toString())
        val plain = Version(1, 2, 3).withoutSuffixes()
        assertNull(plain.preRelease)
        assertNull(plain.buildMetadata)
    }
}
