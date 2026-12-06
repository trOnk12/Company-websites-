package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IncTest {
    private fun inc(
        v: String,
        by: Inc,
        pre: String? = null,
    ) = v.toVersion().inc(by, pre).toString()

    @Test
    fun nextMajor() {
        assertEquals("2.0.0", "1.2.3".toVersion().nextMajor().toString())
        assertEquals("2.0.0", "1.2.3-beta+b".toVersion().nextMajor().toString())
        assertEquals("2.0.0-rc", "1.2.3".toVersion().nextMajor("rc").toString())
        assertEquals("1.0.0", "0.2.3".toVersion().nextMajor().toString())
        assertEquals("1.0.0-0", "0.2.3".toVersion().nextMajor("").toString())
        assertFailsWith<VersionFormatException> { "1.0.0".toVersion().nextMajor("01") }
    }

    @Test
    fun nextMinor() {
        assertEquals("1.3.0", "1.2.3".toVersion().nextMinor().toString())
        assertEquals("1.3.0", "1.2.3-beta+b".toVersion().nextMinor().toString())
        assertEquals("1.3.0-rc.1", "1.2.3".toVersion().nextMinor("rc.1").toString())
        assertEquals("0.1.0", "0.0.5".toVersion().nextMinor().toString())
        assertFailsWith<VersionFormatException> { "1.0.0".toVersion().nextMinor("a..b") }
    }

    @Test
    fun nextPatch() {
        assertEquals("1.2.4", "1.2.3".toVersion().nextPatch().toString())
        assertEquals("1.2.3", "1.2.3-beta".toVersion().nextPatch().toString())
        assertEquals("1.2.3", "1.2.3-beta+b".toVersion().nextPatch().toString())
        assertEquals("1.2.4-rc", "1.2.3".toVersion().nextPatch("rc").toString())
        assertEquals("1.2.4-rc", "1.2.3-beta".toVersion().nextPatch("rc").toString())
        assertEquals("1.2.4-beta", "1.2.3-beta".toVersion().nextPatch("beta").toString())
        assertFailsWith<VersionFormatException> { "1.0.0".toVersion().nextPatch("x_y") }
    }

    @Test
    fun nextPreRelease() {
        assertEquals("1.2.4-0", "1.2.3".toVersion().nextPreRelease().toString())
        assertEquals("1.2.4-beta", "1.2.3".toVersion().nextPreRelease("beta").toString())
        assertEquals("1.2.4-beta.1", "1.2.3".toVersion().nextPreRelease("beta.1").toString())
        assertEquals("1.2.3-1", "1.2.3-0".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-beta.0", "1.2.3-beta".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-beta.2", "1.2.3-beta.1".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-beta.2", "1.2.3-beta.1+x".toVersion().nextPreRelease("beta").toString())
        assertEquals("1.2.3-beta.0", "1.2.3-beta".toVersion().nextPreRelease("beta").toString())
        assertEquals("1.2.3-rc", "1.2.3-beta.1".toVersion().nextPreRelease("rc").toString())
        assertEquals("1.2.3-alpha.1.1", "1.2.3-alpha.1.0".toVersion().nextPreRelease("alpha").toString())
        assertEquals("1.2.3-alpha.2.1.b", "1.2.3-alpha.1.1.b".toVersion().nextPreRelease().toString())
    }

    @Test
    fun incDispatch() {
        assertEquals("2.0.0", inc("1.2.3", Inc.MAJOR))
        assertEquals("2.0.0-x", inc("1.2.3", Inc.MAJOR, "x"))
        assertEquals("1.3.0", inc("1.2.3", Inc.MINOR))
        assertEquals("1.3.0-x", inc("1.2.3", Inc.MINOR, "x"))
        assertEquals("1.2.4", inc("1.2.3", Inc.PATCH))
        assertEquals("1.2.3", inc("1.2.3-a", Inc.PATCH))
        assertEquals("1.2.4-x", inc("1.2.3", Inc.PATCH, "x"))
        assertEquals("1.2.4-0", inc("1.2.3", Inc.PRE_RELEASE))
        assertEquals("1.2.3-a.0", inc("1.2.3-a", Inc.PRE_RELEASE))
        assertEquals("1.2.4-x", inc("1.2.3", Inc.PRE_RELEASE, "x"))
    }

    @Test
    fun originalUnchanged() {
        val v = "1.2.3-a.1+b".toVersion()
        v.nextMajor()
        v.nextMinor()
        v.nextPatch()
        v.nextPreRelease()
        assertEquals("1.2.3-a.1+b", v.toString())
    }

    @Test
    fun enumValues() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.values().toList())
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
    }
}
