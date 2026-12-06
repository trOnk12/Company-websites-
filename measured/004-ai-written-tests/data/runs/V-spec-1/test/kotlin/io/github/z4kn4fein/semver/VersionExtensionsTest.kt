package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VersionExtensionsTest {
    private fun v(s: String) = s.toVersion()

    // nextMajor

    @ParameterizedTest
    @CsvSource("1.2.3, 2.0.0", "0.0.0, 1.0.0", "0.9.9, 1.0.0", "1.2.3-alpha, 2.0.0", "1.2.3+build, 2.0.0", "1.2.3-rc.1+b, 2.0.0", "9.9.9, 10.0.0")
    fun `nextMajor`(
        from: String,
        to: String,
    ) {
        assertEquals(to, v(from).nextMajor().toString())
    }

    @Test
    fun `nextMajor with pre-release`() {
        assertEquals("2.0.0-alpha", v("1.2.3").nextMajor("alpha").toString())
        assertEquals("2.0.0-beta.1", v("1.2.3-alpha.4+b").nextMajor("beta.1").toString())
        assertEquals("2.0.0-0", v("1.2.3").nextMajor("0").toString())
    }

    @Test
    fun `nextMajor rejects invalid pre-release`() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("01") }
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("a..b") }
    }

    // nextMinor

    @ParameterizedTest
    @CsvSource("1.2.3, 1.3.0", "0.0.0, 0.1.0", "1.9.9, 1.10.0", "1.2.3-alpha, 1.3.0", "1.2.3+build, 1.3.0")
    fun `nextMinor`(
        from: String,
        to: String,
    ) {
        assertEquals(to, v(from).nextMinor().toString())
    }

    @Test
    fun `nextMinor with pre-release`() {
        assertEquals("1.3.0-alpha", v("1.2.3").nextMinor("alpha").toString())
        assertEquals("1.3.0-beta", v("1.2.3-alpha+x").nextMinor("beta").toString())
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMinor("x_y") }
    }

    // nextPatch

    @ParameterizedTest
    @CsvSource("1.2.3, 1.2.4", "0.0.0, 0.0.1", "1.2.9, 1.2.10", "1.2.3+build, 1.2.4")
    fun `nextPatch of a stable version`(
        from: String,
        to: String,
    ) {
        assertEquals(to, v(from).nextPatch().toString())
    }

    @ParameterizedTest
    @CsvSource("1.2.3-alpha, 1.2.3", "1.2.3-alpha.1+b, 1.2.3", "0.0.1-rc.2, 0.0.1")
    fun `nextPatch of a pre-release only drops the pre-release`(
        from: String,
        to: String,
    ) {
        assertEquals(to, v(from).nextPatch().toString())
    }

    @Test
    fun `nextPatch with pre-release produces a pre-release of the next patch`() {
        assertEquals("1.2.4-alpha", v("1.2.3").nextPatch("alpha").toString())
        assertEquals("1.2.4-beta", v("1.2.3-alpha").nextPatch("beta").toString())
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPatch("01") }
    }

    // nextPreRelease

    @Test
    fun `nextPreRelease of a stable version`() {
        assertEquals("1.2.4-0", v("1.2.3").nextPreRelease().toString())
        assertEquals("1.2.4-alpha", v("1.2.3").nextPreRelease("alpha").toString())
        assertEquals("1.2.4-0", v("1.2.3+build").nextPreRelease().toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3-alpha, 1.2.3-alpha.0",
        "1.2.3-alpha.0, 1.2.3-alpha.1",
        "1.2.3-alpha.1, 1.2.3-alpha.2",
        "1.2.3-alpha.9, 1.2.3-alpha.10",
        "1.2.3-0, 1.2.3-1",
        "1.2.3-5, 1.2.3-6",
        "1.2.3-rc.1+build, 1.2.3-rc.2",
        "1.2.3-alpha.beta, 1.2.3-alpha.beta.0",
        "1.2.3-alpha.1.beta, 1.2.3-alpha.2.beta",
    )
    fun `nextPreRelease of a pre-release without argument increments it`(
        from: String,
        to: String,
    ) {
        assertEquals(to, v(from).nextPreRelease().toString())
    }

    @Test
    fun `nextPreRelease keeps the version numbers of a pre-release`() {
        val r = v("1.2.3-alpha.1").nextPreRelease()
        assertEquals(1, r.major)
        assertEquals(2, r.minor)
        assertEquals(3, r.patch)
    }

    @Test
    fun `nextPreRelease with same identity increments`() {
        assertEquals("1.2.3-alpha.2", v("1.2.3-alpha.1").nextPreRelease("alpha").toString())
        assertEquals("1.2.3-alpha.0", v("1.2.3-alpha").nextPreRelease("alpha").toString())
    }

    @Test
    fun `nextPreRelease with different identity switches to it`() {
        assertEquals("1.2.3-beta", v("1.2.3-alpha.1").nextPreRelease("beta").toString())
        assertEquals("1.2.3-beta.1", v("1.2.3-alpha.1").nextPreRelease("beta.1").toString())
    }

    @Test
    fun `nextPreRelease rejects invalid pre-release`() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextPreRelease("a..b") }
        assertFailsWith<VersionFormatException> { v("1.0.0-alpha").nextPreRelease("01") }
    }

    @Test
    fun `next functions do not modify the original`() {
        val orig = v("1.2.3-alpha.1+b")
        orig.nextMajor("x")
        orig.nextMinor()
        orig.nextPatch()
        orig.nextPreRelease()
        orig.inc(Inc.PRE_RELEASE)
        assertEquals("1.2.3-alpha.1+b", orig.toString())
    }

    // inc

    @Test
    fun `inc delegates to the matching next function`() {
        for (s in listOf("1.2.3", "1.2.3-alpha.1", "0.0.0", "1.2.3+b")) {
            val x = v(s)
            assertEquals(x.nextMajor(), x.inc(Inc.MAJOR))
            assertEquals(x.nextMinor(), x.inc(Inc.MINOR))
            assertEquals(x.nextPatch(), x.inc(Inc.PATCH))
            assertEquals(x.nextPreRelease(), x.inc(Inc.PRE_RELEASE))
            assertEquals(x.nextMajor("p"), x.inc(Inc.MAJOR, "p"))
            assertEquals(x.nextMinor("p"), x.inc(Inc.MINOR, "p"))
            assertEquals(x.nextPatch("p"), x.inc(Inc.PATCH, "p"))
            assertEquals(x.nextPreRelease("p"), x.inc(Inc.PRE_RELEASE, "p"))
        }
    }

    @Test
    fun `inc concrete results`() {
        assertEquals("2.0.0", v("1.2.3").inc(Inc.MAJOR).toString())
        assertEquals("1.3.0", v("1.2.3").inc(Inc.MINOR).toString())
        assertEquals("1.2.4", v("1.2.3").inc(Inc.PATCH).toString())
        assertEquals("1.2.4-0", v("1.2.3").inc(Inc.PRE_RELEASE).toString())
        assertEquals("2.0.0-rc", v("1.2.3").inc(Inc.MAJOR, "rc").toString())
    }

    // withoutSuffixes

    @ParameterizedTest
    @CsvSource("1.2.3-alpha+b, 1.2.3", "1.2.3-alpha, 1.2.3", "1.2.3+b, 1.2.3", "1.2.3, 1.2.3")
    fun `withoutSuffixes strips pre-release and build`(
        from: String,
        to: String,
    ) {
        val r = v(from).withoutSuffixes()
        assertEquals(to, r.toString())
        assertFalse(r.isPreRelease)
        assertEquals(null, r.buildMetadata)
    }

    // satisfies (delegation to constraints)

    @Test
    fun `satisfies checks a constraint`() {
        assertTrue(v("1.2.3") satisfies ">=1.0.0".toConstraint())
        assertFalse(v("0.9.0") satisfies ">=1.0.0".toConstraint())
        assertTrue(v("1.5.0") satisfies "^1.2.0".toConstraint())
        assertFalse(v("2.0.0") satisfies "^1.2.0".toConstraint())
    }

    @Test
    fun `satisfiesAll and satisfiesAny`() {
        val cs = listOf(">=1.0.0", "<2.0.0").map { it.toConstraint() }
        assertTrue(v("1.5.0") satisfiesAll cs)
        assertFalse(v("2.5.0") satisfiesAll cs)
        assertTrue(v("2.5.0") satisfiesAny cs)
        assertFalse(v("0.5.0") satisfiesAny listOf(">=1.0.0".toConstraint(), ">=3.0.0".toConstraint()))
        assertTrue(v("1.0.0") satisfiesAll emptyList())
        assertFalse(v("1.0.0") satisfiesAny emptyList())
    }
}
