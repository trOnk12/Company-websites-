package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionParseTest {
    @Test
    fun `parses a plain version`() {
        val v = Version.parse("1.2.3")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertFalse(v.isPreRelease)
    }

    @Test
    fun `parses all components`() {
        val v = "1.2.3-alpha.1+build.5".toVersion()
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertTrue(v.isPreRelease)
    }

    @Test
    fun `parses build metadata without pre-release`() {
        val v = "1.0.0+exp.sha.5114f85".toVersion()
        assertNull(v.preRelease)
        assertEquals("exp.sha.5114f85", v.buildMetadata)
    }

    @Test
    fun `parses zero version`() {
        assertEquals(Version(0, 0, 0), "0.0.0".toVersion())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            // examples taken from the semver 2.0.0 specification
            "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-0.3.7", "1.0.0-x.7.z.92", "1.0.0-x-y-z.--",
            "1.0.0-alpha+001", "1.0.0+20130313144700", "1.0.0-beta+exp.sha.5114f85",
            "1.0.0+21AF26D3----117B344092BD", "1.0.0-0A.is.legal", "10.20.30", "1.1.2-prerelease+meta",
            "1.0.0-rc.1", "1.0.0-a.b.c", "1.0.0-0", "1.0.0-0.0", "1.0.0-alpha-beta",
            "1.0.0+0.build.1-rc.10000aaa-kk-0.1", "1.0.0-DEV-SNAPSHOT", "1.0.0+001", "1.0.0+-",
        ],
    )
    fun `accepts valid versions`(s: String) {
        val v = s.toVersion()
        assertEquals(s, v.toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.-2.3", "a.b.c", "1.2.x",
            "v1.2.3", " 1.2.3", "1.2.3 ", "1.2.3\n", "1.2.3-", "1.2.3+", "1.2.3-+build", "1.2.3-01",
            "1.2.3-alpha.01", "1.2.3-alpha..1", "1.2.3-.alpha", "1.2.3-alpha.", "1.2.3-al_pha", "1.2.3-alpha!",
            "1.2.3+build..1", "1.2.3+.build", "1.2.3+build.", "1.2.3+bu_ild", "1.2.3-alpha+", "1.2.3+a+b",
            "1.2.3.-alpha", "1,2,3", "1.2.3-é", "1.0.0-alpha beta",
        ],
    )
    fun `rejects invalid versions in strict mode`(s: String) {
        assertFailsWith<VersionFormatException> { Version.parse(s) }
        assertFailsWith<VersionFormatException> { s.toVersion() }
        assertNull(s.toVersionOrNull())
    }

    @Test
    fun `error message mentions the input`() {
        val ex = assertFailsWith<VersionFormatException> { "nope".toVersion() }
        assertTrue(ex.message!!.contains("nope"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "v1.2.3", "v1", "v1.2", "1.2-alpha", "v1-alpha+b", "1+build"])
    fun `strict mode rejects partial and prefixed versions`(s: String) {
        assertFailsWith<VersionFormatException> { s.toVersion(strict = true) }
        assertNull(s.toVersionOrNull(strict = true))
    }

    @Test
    fun `loose mode fills in missing parts with zero`() {
        assertEquals(Version(1, 0, 0), "1".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "1.2".toVersion(strict = false))
        assertEquals(Version(1, 2, 3), "1.2.3".toVersion(strict = false))
    }

    @Test
    fun `loose mode accepts v prefix`() {
        assertEquals(Version(1, 2, 3), "v1.2.3".toVersion(strict = false))
        assertEquals(Version(1, 0, 0), "v1".toVersion(strict = false))
        assertEquals(Version(1, 2, 0), "v1.2".toVersion(strict = false))
    }

    @Test
    fun `loose mode keeps pre-release and build`() {
        val v = "v1.2-alpha.1+b.2".toVersion(strict = false)
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(0, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("b.2", v.buildMetadata)
        val w = "1-rc+x".toVersion(strict = false)
        assertEquals("1.0.0-rc+x", w.toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "x", "1.x", "1.2.3.4", "01", "1.02", "V1.2.3", "vv1", "1.2.3-", "1.2.3-01", "1.2.3+", "1..2", ".1", "1."])
    fun `loose mode still rejects garbage`(s: String) {
        assertFailsWith<VersionFormatException> { s.toVersion(strict = false) }
        assertNull(s.toVersionOrNull(strict = false))
    }

    @Test
    fun `toVersionOrNull returns a version when valid`() {
        assertNotNull("1.2.3".toVersionOrNull())
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
        assertEquals(Version(1, 0, 0), "1".toVersionOrNull(strict = false))
    }

    @Test
    fun `parse round trips toString`() {
        for (s in listOf("0.0.0", "1.2.3", "1.2.3-alpha.1", "1.2.3+b", "1.2.3-rc.1+build.7", "10.20.30-x-y.z")) {
            assertEquals(s, s.toVersion().toString())
        }
    }

    @Test
    fun `parses the largest int major minor and patch`() {
        val v = "2147483647.2147483647.2147483647".toVersion()
        assertEquals(Int.MAX_VALUE, v.major)
        assertEquals(Int.MAX_VALUE, v.minor)
        assertEquals(Int.MAX_VALUE, v.patch)
    }
}
