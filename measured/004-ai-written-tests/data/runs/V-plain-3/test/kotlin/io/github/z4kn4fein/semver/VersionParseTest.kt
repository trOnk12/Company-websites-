package io.github.z4kn4fein.semver

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class VersionParseTest {
    @ParameterizedTest
    @CsvSource(
        "0.0.0, 0, 0, 0",
        "1.2.3, 1, 2, 3",
        "10.20.30, 10, 20, 30",
        "2147483647.0.0, 2147483647, 0, 0",
    )
    fun `strict parse reads the numeric core`(
        text: String,
        major: Int,
        minor: Int,
        patch: Int,
    ) {
        val v = Version.parse(text)
        assertEquals(major, v.major)
        assertEquals(minor, v.minor)
        assertEquals(patch, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0-alpha, alpha",
        "1.0.0-alpha.1, alpha.1",
        "1.0.0-0.3.7, 0.3.7",
        "1.0.0-x.7.z.92, x.7.z.92",
        "1.0.0-x-y-z.--, x-y-z.--",
        "1.0.0-0A, 0A",
        "1.0.0-1a.2b, 1a.2b",
        "1.0.0-0, 0",
    )
    fun `strict parse reads pre-release`(
        text: String,
        pre: String,
    ) {
        val v = Version.parse(text)
        assertEquals(pre, v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals(true, v.isPreRelease)
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0+20130313144700, 20130313144700",
        "1.0.0+exp.sha.5114f85, exp.sha.5114f85",
        "1.0.0+001, 001",
        "1.0.0+build-1.x, build-1.x",
    )
    fun `strict parse reads build metadata`(
        text: String,
        build: String,
    ) {
        val v = Version.parse(text)
        assertNull(v.preRelease)
        assertEquals(build, v.buildMetadata)
    }

    @Test
    fun `parse reads pre-release and build together`() {
        val v = Version.parse("1.2.3-beta.2+build.5")
        assertEquals(Triple(1, 2, 3), Triple(v.major, v.minor, v.patch))
        assertEquals("beta.2", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-beta.2+build.5", v.toString())
    }

    @Test
    fun `build metadata may contain a hyphen after the pre-release`() {
        val v = Version.parse("1.0.0-a+b-c")
        assertEquals("a", v.preRelease)
        assertEquals("b-c", v.buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "",
            " ",
            "1",
            "1.0",
            "1.0.0.0",
            "v1.0.0",
            "V1.0.0",
            " 1.0.0",
            "1.0.0 ",
            "01.0.0",
            "1.01.0",
            "1.0.01",
            "-1.0.0",
            "1.-1.0",
            "1.0.0-",
            "1.0.0+",
            "1.0.0-+",
            "1.0.0-01",
            "1.0.0-alpha..1",
            "1.0.0-alpha.",
            "1.0.0-.alpha",
            "1.0.0-al_pha",
            "1.0.0-alpha+",
            "1.0.0+a..b",
            "1.0.0+a_b",
            "a.b.c",
            "1.2.x",
            "1.2.3-é",
            "99999999999.0.0",
            "1.99999999999.0",
            "1.0.99999999999",
        ],
    )
    fun `strict parse rejects invalid input`(text: String) {
        assertFailsWith<VersionFormatException> { Version.parse(text) }
        assertFailsWith<VersionFormatException> { text.toVersion() }
        assertNull(text.toVersionOrNull())
    }

    @Test
    fun `parse error message names the input`() {
        val e = assertFailsWith<VersionFormatException> { Version.parse("nope") }
        assertEquals("Invalid version: nope", e.message)
    }

    @ParameterizedTest
    @CsvSource(
        "1, 1, 0, 0",
        "1.2, 1, 2, 0",
        "1.2.3, 1, 2, 3",
        "v1, 1, 0, 0",
        "v1.2, 1, 2, 0",
        "v1.2.3, 1, 2, 3",
        "0, 0, 0, 0",
    )
    fun `loose parse accepts partial versions and v prefix`(
        text: String,
        major: Int,
        minor: Int,
        patch: Int,
    ) {
        val v = Version.parse(text, strict = false)
        assertEquals(Triple(major, minor, patch), Triple(v.major, v.minor, v.patch))
        assertEquals(v, text.toVersion(strict = false))
        assertEquals(v, text.toVersionOrNull(strict = false))
    }

    @Test
    fun `loose parse keeps pre-release and build`() {
        val v = Version.parse("v1.2-alpha.1+meta", strict = false)
        assertEquals(Version(1, 2, 0, "alpha.1", "meta"), v)
        assertEquals("meta", v.buildMetadata)
        assertEquals("alpha.1", v.preRelease)
        val w = Version.parse("2-rc", strict = false)
        assertEquals("2.0.0-rc", w.toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "V1", "1.2.3.4", "01", "1.", "1..2", "v-1", "1.0.0-01", "x"])
    fun `loose parse still rejects garbage`(text: String) {
        assertFailsWith<VersionFormatException> { Version.parse(text, strict = false) }
        assertNull(text.toVersionOrNull(strict = false))
    }

    @Test
    fun `strict is the default`() {
        assertNull("1.0".toVersionOrNull())
        assertEquals(Version(1), "1.0".toVersionOrNull(strict = false))
        shouldThrow<VersionFormatException> { "1".toVersion() }
    }

    @Test
    fun `extension functions agree with Version parse`() {
        "1.2.3-a+b".toVersion() shouldBe Version.parse("1.2.3-a+b")
        "1.2.3-a+b".toVersionOrNull() shouldBe Version.parse("1.2.3-a+b")
        "1.2.3-a+b".toVersion().toString() shouldBe "1.2.3-a+b"
    }

    @Test
    fun `parse then toString round trips`() {
        val inputs = listOf("0.0.0", "1.2.3", "1.0.0-alpha.1", "1.0.0+b", "1.0.0-rc.1+build.7", "3.0.0-0.3.7")
        for (s in inputs) assertEquals(s, Version.parse(s).toString())
    }
}
