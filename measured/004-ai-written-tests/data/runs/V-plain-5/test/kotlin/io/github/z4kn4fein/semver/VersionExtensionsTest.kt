package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionExtensionsTest {
    // ---- nextMajor ----

    @ParameterizedTest
    @CsvSource(
        "1.2.3,2.0.0",
        "0.0.0,1.0.0",
        "1.2.3-alpha,2.0.0",
        "1.2.3+build,2.0.0",
        "1.2.3-alpha+build,2.0.0",
    )
    fun `nextMajor`(from: String, expected: String) {
        assertEquals(expected, from.toVersion().nextMajor().toString())
    }

    @Test
    fun `nextMajor with pre-release`() {
        assertEquals("2.0.0-alpha", "1.2.3".toVersion().nextMajor("alpha").toString())
        assertEquals("2.0.0-beta.1", "1.2.3-rc+b".toVersion().nextMajor("beta.1").toString())
        assertThrows<VersionFormatException> { "1.2.3".toVersion().nextMajor("a..b") }
    }

    // ---- nextMinor ----

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.3.0",
        "0.0.0,0.1.0",
        "1.2.3-alpha,1.3.0",
        "1.2.3+build,1.3.0",
    )
    fun `nextMinor`(from: String, expected: String) {
        assertEquals(expected, from.toVersion().nextMinor().toString())
    }

    @Test
    fun `nextMinor with pre-release`() {
        assertEquals("1.3.0-alpha", "1.2.3".toVersion().nextMinor("alpha").toString())
        assertEquals("1.3.0-alpha", "1.2.3-rc".toVersion().nextMinor("alpha").toString())
        assertThrows<VersionFormatException> { "1.2.3".toVersion().nextMinor("01") }
    }

    // ---- nextPatch ----

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4",
        "0.0.0,0.0.1",
        "1.2.3-alpha,1.2.3",
        "1.2.3-alpha.5+build,1.2.3",
        "1.2.3+build,1.2.4",
    )
    fun `nextPatch`(from: String, expected: String) {
        assertEquals(expected, from.toVersion().nextPatch().toString())
    }

    @Test
    fun `nextPatch with pre-release`() {
        assertEquals("1.2.4-alpha", "1.2.3".toVersion().nextPatch("alpha").toString())
        // a pre-release version with an explicit pre-release argument bumps the patch
        assertEquals("1.2.4-beta", "1.2.3-alpha".toVersion().nextPatch("beta").toString())
        assertThrows<VersionFormatException> { "1.2.3".toVersion().nextPatch("a b") }
    }

    // ---- nextPreRelease ----

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4-0",
        "1.2.3+build,1.2.4-0",
        "1.2.3-alpha,1.2.3-alpha.0",
        "1.2.3-alpha.0,1.2.3-alpha.1",
        "1.2.3-alpha.1,1.2.3-alpha.2",
        "1.2.3-alpha.9,1.2.3-alpha.10",
        "1.2.3-0,1.2.3-1",
        "1.2.3-alpha.1+build,1.2.3-alpha.2",
    )
    fun `nextPreRelease without argument`(from: String, expected: String) {
        assertEquals(expected, from.toVersion().nextPreRelease().toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,alpha,1.2.4-alpha",
        "1.2.3-alpha,alpha,1.2.3-alpha.0",
        "1.2.3-alpha.1,alpha,1.2.3-alpha.2",
        "1.2.3-alpha.1,beta,1.2.3-beta",
        "1.2.3-beta,alpha,1.2.3-alpha",
        "1.2.3-alpha.4,alpha.9,1.2.3-alpha.9",
    )
    fun `nextPreRelease with argument`(from: String, arg: String, expected: String) {
        assertEquals(expected, from.toVersion().nextPreRelease(arg).toString())
    }

    @Test
    fun `nextPreRelease with invalid argument throws`() {
        assertThrows<VersionFormatException> { "1.2.3".toVersion().nextPreRelease("a..b") }
    }

    @Test
    fun `next functions leave the original untouched`() {
        val v = "1.2.3-alpha.1+build".toVersion()
        v.nextMajor()
        v.nextMinor()
        v.nextPatch()
        v.nextPreRelease()
        assertEquals("1.2.3-alpha.1+build", v.toString())
    }

    // ---- inc ----

    @Test
    fun `inc delegates to the matching next function`() {
        val v = "1.2.3-alpha.1".toVersion()
        assertEquals(v.nextMajor(), v.inc(Inc.MAJOR))
        assertEquals(v.nextMinor(), v.inc(Inc.MINOR))
        assertEquals(v.nextPatch(), v.inc(Inc.PATCH))
        assertEquals(v.nextPreRelease(), v.inc(Inc.PRE_RELEASE))
    }

    @Test
    fun `inc passes the pre-release argument`() {
        val v = "1.2.3".toVersion()
        assertEquals("2.0.0-x", v.inc(Inc.MAJOR, "x").toString())
        assertEquals("1.3.0-x", v.inc(Inc.MINOR, "x").toString())
        assertEquals("1.2.4-x", v.inc(Inc.PATCH, "x").toString())
        assertEquals("1.2.4-x", v.inc(Inc.PRE_RELEASE, "x").toString())
    }

    @Test
    fun `Inc enum has four values in order`() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.values().toList())
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
    }

    // ---- withoutSuffixes ----

    @Test
    fun `withoutSuffixes removes pre-release and build`() {
        assertEquals("1.2.3", "1.2.3-alpha.1+build".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3+build".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3-rc".toVersion().withoutSuffixes().toString())
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
        val result = "1.2.3-rc+b".toVersion().withoutSuffixes()
        assertNull(result.preRelease)
        assertNull(result.buildMetadata)
        assertFalse(result.isPreRelease)
    }

    // ---- satisfies ----

    @Test
    fun `satisfies a constraint`() {
        val c = "^1.2.0".toConstraint()
        assertTrue("1.5.0".toVersion() satisfies c)
        assertFalse("2.0.0".toVersion() satisfies c)
        assertFalse("1.1.0".toVersion() satisfies c)
    }

    @Test
    fun `satisfiesAll requires every constraint`() {
        val constraints = listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint())
        assertTrue("1.5.0".toVersion() satisfiesAll constraints)
        assertFalse("2.5.0".toVersion() satisfiesAll constraints)
        assertFalse("0.5.0".toVersion() satisfiesAll constraints)
        assertTrue("1.5.0".toVersion() satisfiesAll emptyList())
    }

    @Test
    fun `satisfiesAny requires at least one constraint`() {
        val constraints = listOf("<1.0.0".toConstraint(), ">=2.0.0".toConstraint())
        assertTrue("0.5.0".toVersion() satisfiesAny constraints)
        assertTrue("2.5.0".toVersion() satisfiesAny constraints)
        assertFalse("1.5.0".toVersion() satisfiesAny constraints)
        assertFalse("1.5.0".toVersion() satisfiesAny emptyList())
    }

    // ---- String extensions ----

    @Test
    fun `toVersion strict and loose`() {
        assertEquals(Version(1, 2, 3), "1.2.3".toVersion())
        assertEquals(Version(1, 2, 0), "v1.2".toVersion(strict = false))
        assertThrows<VersionFormatException> { "1.2".toVersion() }
        assertThrows<VersionFormatException> { "v1.2.3".toVersion(true) }
        assertThrows<VersionFormatException> { "abc".toVersion(false) }
    }

    @Test
    fun `toVersionOrNull`() {
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
        assertNull("1.2".toVersionOrNull())
        assertNull("".toVersionOrNull())
        assertNull("nope".toVersionOrNull())
        assertEquals(Version(1, 0, 0), "1".toVersionOrNull(strict = false))
        assertNull("x".toVersionOrNull(strict = false))
    }

    @Test
    fun `VersionFormatException carries its message`() {
        val e = VersionFormatException("boom")
        assertEquals("boom", e.message)
        assertTrue(e is Exception)
    }
}
