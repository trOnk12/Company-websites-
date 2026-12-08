package io.github.z4kn4fein.semver

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IncTest {
    @Test
    fun `enum values`() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.values().toList())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4",
        "1.2.3+b,1.2.4",
        "1.2.3-alpha,1.2.3",
        "1.2.3-alpha.1+b,1.2.3",
    )
    fun `nextPatch without pre-release`(from: String, to: String) {
        assertEquals(to, from.toVersion().nextPatch().toString())
        assertEquals(to, from.toVersion().inc(Inc.PATCH).toString())
    }

    @Test
    fun `nextPatch with pre-release argument`() {
        assertEquals("1.2.4-beta", "1.2.3".toVersion().nextPatch("beta").toString())
        assertEquals("1.2.4-beta", "1.2.3-alpha".toVersion().nextPatch("beta").toString())
        assertEquals("1.2.4-beta", "1.2.3".toVersion().inc(Inc.PATCH, "beta").toString())
    }

    @Test
    fun `nextMinor`() {
        assertEquals("1.3.0", "1.2.3".toVersion().nextMinor().toString())
        assertEquals("1.3.0", "1.2.3+b".toVersion().nextMinor().toString())
        assertEquals("1.3.0-rc.1", "1.2.3".toVersion().nextMinor("rc.1").toString())
        assertEquals("1.3.0", "1.2.3".toVersion().inc(Inc.MINOR).toString())
        assertEquals("1.3.0-x", "1.2.3".toVersion().inc(Inc.MINOR, "x").toString())
    }

    @Test
    fun `nextMajor`() {
        assertEquals("2.0.0", "1.2.3".toVersion().nextMajor().toString())
        assertEquals("2.0.0", "1.2.3+b".toVersion().nextMajor().toString())
        assertEquals("2.0.0-rc.1", "1.2.3".toVersion().nextMajor("rc.1").toString())
        assertEquals("1.0.0", "0.9.9".toVersion().inc(Inc.MAJOR).toString())
        assertEquals("1.0.0-x", "0.9.9".toVersion().inc(Inc.MAJOR, "x").toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,,1.2.4-0",
        "1.2.3,beta,1.2.4-beta",
        "1.2.3-alpha,,1.2.3-alpha.0",
        "1.2.3-alpha.1,,1.2.3-alpha.2",
        "1.2.3-alpha.1,alpha,1.2.3-alpha.2",
        "1.2.3-alpha.1,beta,1.2.3-beta",
        "1.2.3-alpha,alpha,1.2.3-alpha.0",
        "1.2.3-0,,1.2.3-1",
        "1.2.3-alpha.1+b,,1.2.3-alpha.2",
    )
    fun `nextPreRelease`(from: String, pre: String?, to: String) {
        assertEquals(to, from.toVersion().nextPreRelease(pre).toString())
        assertEquals(to, from.toVersion().inc(Inc.PRE_RELEASE, pre).toString())
    }

    @Test
    fun `increments do not change the original`() {
        val v = "1.2.3-alpha.1+b".toVersion()
        v.nextMajor()
        v.nextMinor()
        v.nextPatch()
        v.nextPreRelease()
        assertEquals("1.2.3-alpha.1+b", v.toString())
    }

    @Test
    fun `invalid pre-release argument throws`() {
        val v = Version(1)
        assertFailsWith<VersionFormatException> { v.nextMajor("a..b") }
        assertFailsWith<VersionFormatException> { v.nextMinor("01") }
        assertFailsWith<VersionFormatException> { v.nextPatch("a b") }
        assertFailsWith<VersionFormatException> { v.nextPreRelease("a!") }
    }

    @Test
    fun `incremented versions compare greater`() {
        val v = "1.2.3".toVersion()
        Inc.values().forEach { assert(v.inc(it) > v) }
    }

    @Test
    fun `repeated pre-release increments`() {
        var v = "1.0.0".toVersion().nextPreRelease("rc")
        assertEquals("1.0.1-rc", v.toString())
        v = v.nextPreRelease("rc")
        assertEquals("1.0.1-rc.0", v.toString())
        v = v.nextPreRelease("rc")
        assertEquals("1.0.1-rc.1", v.toString())
    }

    @Test
    fun `withoutSuffixes`() {
        assertEquals("1.2.3", "1.2.3-a.1+b".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
    }
}
