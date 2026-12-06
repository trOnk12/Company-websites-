package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IncTest {
    private fun v(s: String) = s.toVersion()

    @Test
    fun nextMajor() {
        assertEquals("2.0.0", v("1.2.3").nextMajor().toString())
        assertEquals("2.0.0", v("1.2.3-alpha+b").nextMajor().toString())
        assertEquals("2.0.0-rc", v("1.2.3").nextMajor("rc").toString())
        assertEquals("1.2.3", v("1.2.3").also { it.nextMajor() }.toString())
    }

    @Test
    fun nextMinor() {
        assertEquals("1.3.0", v("1.2.3").nextMinor().toString())
        assertEquals("1.3.0", v("1.2.3-alpha+b").nextMinor().toString())
        assertEquals("1.3.0-rc.1", v("1.2.3").nextMinor("rc.1").toString())
    }

    @Test
    fun nextPatch() {
        assertEquals("1.2.4", v("1.2.3").nextPatch().toString())
        assertEquals("1.2.3", v("1.2.3-alpha").nextPatch().toString())
        assertEquals("1.2.4-beta", v("1.2.3").nextPatch("beta").toString())
        assertEquals("1.2.4-beta", v("1.2.3-alpha").nextPatch("beta").toString())
    }

    @Test
    fun nextPreRelease() {
        assertEquals("1.2.4-0", v("1.2.3").nextPreRelease().toString())
        assertEquals("1.2.4-beta", v("1.2.3").nextPreRelease("beta").toString())
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease("alpha").toString())
        assertEquals("1.2.3-beta", v("1.2.3-alpha.1").nextPreRelease("beta").toString())
        assertEquals("1.2.3-1", v("1.2.3-0").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2.beta", v("1.2.3-alpha.1.beta").nextPreRelease().toString())
        assertEquals("1.2.3-1.3.a", v("1.2.3-1.2.a").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.2.beta", v("1.2.3-alpha.1.beta").nextPreRelease("alpha").toString())
    }

    @Test
    fun incDispatch() {
        val v = v("1.2.3")
        assertEquals(v.nextMajor(), v.inc(Inc.MAJOR))
        assertEquals(v.nextMinor(), v.inc(Inc.MINOR))
        assertEquals(v.nextPatch(), v.inc(Inc.PATCH))
        assertEquals(v.nextPreRelease(), v.inc(Inc.PRE_RELEASE))
        assertEquals("2.0.0-x", v.inc(Inc.MAJOR, "x").toString())
        assertEquals("1.3.0-x", v.inc(Inc.MINOR, "x").toString())
        assertEquals("1.2.4-x", v.inc(Inc.PATCH, "x").toString())
        assertEquals("1.2.4-x", v.inc(Inc.PRE_RELEASE, "x").toString())
    }

    @Test
    fun invalidPreReleaseArgument() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("a..b") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPreRelease("01") }
    }

    @Test
    fun enumValues() {
        assertEquals(4, Inc.values().size)
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
    }
}
