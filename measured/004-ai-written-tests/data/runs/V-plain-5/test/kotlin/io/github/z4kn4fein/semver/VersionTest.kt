package io.github.z4kn4fein.semver

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    // ---- construction ----

    @Test
    fun `default constructor is 0_0_0`() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals("0.0.0", v.toString())
    }

    @Test
    fun `constructor sets all fields`() {
        val v = Version(1, 2, 3, "alpha.1", "build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
    }

    @Test
    fun `constructor accepts named arguments`() {
        assertEquals("0.5.0", Version(minor = 5).toString())
        assertEquals("0.0.7-rc", Version(patch = 7, preRelease = "rc").toString())
        assertEquals("0.0.0+b", Version(buildMetadata = "b").toString())
    }

    @Test
    fun `negative numbers are rejected`() {
        assertEquals("The major number must be >= 0.", assertThrows<VersionFormatException> { Version(-1) }.message)
        assertEquals("The minor number must be >= 0.", assertThrows<VersionFormatException> { Version(0, -1) }.message)
        assertEquals("The patch number must be >= 0.", assertThrows<VersionFormatException> { Version(0, 0, -1) }.message)
    }

    @Test
    fun `invalid pre-release in constructor is rejected`() {
        assertThrows<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertThrows<VersionFormatException> { Version(1, 0, 0, "01") }
    }

    @Test
    fun `blank pre-release in constructor becomes zero`() {
        assertEquals("1.0.0-0", Version(1, 0, 0, "").toString())
        assertTrue(Version(1, 0, 0, "").isPreRelease)
    }

    @Test
    fun `min is 0_0_0`() {
        assertEquals(Version(), Version.min)
        assertEquals("0.0.0", Version.min.toString())
    }

    // ---- properties ----

    @Test
    fun `isPreRelease`() {
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(1, 0, 0, buildMetadata = "b").isPreRelease)
    }

    @Test
    fun `isStable`() {
        assertTrue(Version(1, 0, 0).isStable)
        assertTrue(Version(5, 2, 1, buildMetadata = "b").isStable)
        assertFalse(Version(0, 9, 9).isStable)
        assertFalse(Version(1, 0, 0, "alpha").isStable)
        assertFalse(Version(0, 1, 0, "alpha").isStable)
    }

    @Test
    fun `destructuring`() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc.1", "b7")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc.1", pre)
        assertEquals("b7", build)
        val (_, _, _, pre2, build2) = Version(1, 2, 3)
        assertNull(pre2)
        assertNull(build2)
    }

    // ---- copy ----

    @Test
    fun `copy without arguments equals the original`() {
        val v = Version(1, 2, 3, "alpha", "b")
        val c = v.copy()
        assertEquals(v, c)
        assertEquals("b", c.buildMetadata)
        assertEquals("alpha", c.preRelease)
    }

    @Test
    fun `copy overrides each field`() {
        val v = Version(1, 2, 3, "alpha", "b")
        assertEquals("9.2.3-alpha+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-alpha+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-alpha+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-beta+b", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3-alpha+x", v.copy(buildMetadata = "x").toString())
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
    }

    @Test
    fun `copy validates its arguments`() {
        assertThrows<VersionFormatException> { Version(1, 0, 0).copy(major = -1) }
        assertThrows<VersionFormatException> { Version(1, 0, 0).copy(preRelease = "a..b") }
    }

    // ---- parse ----

    @ParameterizedTest
    @CsvSource(
        "0.0.0,0,0,0,,",
        "1.2.3,1,2,3,,",
        "10.20.30,10,20,30,,",
        "1.2.3-alpha,1,2,3,alpha,",
        "1.2.3-alpha.1,1,2,3,alpha.1,",
        "1.2.3-0.3.7,1,2,3,0.3.7,",
        "1.2.3-x.7.z.92,1,2,3,x.7.z.92,",
        "1.2.3-x-y-z.--,1,2,3,x-y-z.--,",
        "1.2.3+build,1,2,3,,build",
        "1.2.3+build.1-2,1,2,3,,build.1-2",
        "1.2.3-alpha+build,1,2,3,alpha,build",
        "1.2.3-alpha.1+001,1,2,3,alpha.1,001",
        "1.0.0-0A.is.legal,1,0,0,0A.is.legal,",
        "1.2.3+0.0.0,1,2,3,,0.0.0",
    )
    fun `strict parse of valid versions`(s: String, major: Int, minor: Int, patch: Int, pre: String?, build: String?) {
        val v = Version.parse(s)
        assertEquals(major, v.major)
        assertEquals(minor, v.minor)
        assertEquals(patch, v.patch)
        assertEquals(pre, v.preRelease)
        assertEquals(build, v.buildMetadata)
        assertEquals(s, v.toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "1.2.3.4", "v1.2.3", "a.b.c", "1.2.x", "01.2.3", "1.02.3", "1.2.03",
            "-1.2.3", "1.2.3-", "1.2.3+", "1.2.3-01", "1.2.3-alpha..1", "1.2.3-alpha_1", "1.2.3+build..1",
            "1.2.3 ", " 1.2.3", "1.2.3-alpha+", "1.2.3+a+b", "1.2.3-+", "99999999999.0.0", "1.99999999999.0",
            "1.0.99999999999",
        ],
    )
    fun `strict parse of invalid versions throws`(s: String) {
        val e = assertThrows<VersionFormatException> { Version.parse(s) }
        assertEquals("Invalid version: $s", e.message)
    }

    @ParameterizedTest
    @CsvSource(
        "1,1,0,0,,",
        "1.2,1,2,0,,",
        "1.2.3,1,2,3,,",
        "v1,1,0,0,,",
        "v1.2,1,2,0,,",
        "v1.2.3,1,2,3,,",
        "1-alpha,1,0,0,alpha,",
        "1.2-alpha,1,2,0,alpha,",
        "v1.2-alpha+build,1,2,0,alpha,build",
        "1+build,1,0,0,,build",
        "v1.2.3-rc.1+b.2,1,2,3,rc.1,b.2",
    )
    fun `loose parse`(s: String, major: Int, minor: Int, patch: Int, pre: String?, build: String?) {
        val v = Version.parse(s, strict = false)
        assertEquals(major, v.major)
        assertEquals(minor, v.minor)
        assertEquals(patch, v.patch)
        assertEquals(pre, v.preRelease)
        assertEquals(build, v.buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "x", "1.x", "1.2.3.4", "vv1", "V1.2.3", "01", "1.02", "99999999999", "1.2.3-", "v 1.2"])
    fun `loose parse of invalid versions throws`(s: String) {
        assertThrows<VersionFormatException> { Version.parse(s, strict = false) }
    }

    @Test
    fun `parse accepts int max value and rejects overflow`() {
        assertEquals(Int.MAX_VALUE, Version.parse("${Int.MAX_VALUE}.0.0").major)
        assertThrows<VersionFormatException> { Version.parse("${Int.MAX_VALUE.toLong() + 1}.0.0") }
    }

    // ---- comparison ----

    @Test
    fun `compare by major minor patch`() {
        assertTrue(Version(2, 0, 0) > Version(1, 9, 9))
        assertTrue(Version(1, 3, 0) > Version(1, 2, 9))
        assertTrue(Version(1, 2, 4) > Version(1, 2, 3))
        assertTrue(Version(1, 2, 3) < Version(1, 2, 4))
        assertTrue(Version(1, 2, 3) < Version(1, 3, 0))
        assertTrue(Version(1, 9, 9) < Version(2, 0, 0))
        assertTrue(Version(1, 10, 0) > Version(1, 9, 0))
    }

    @Test
    fun `pre-release is lower than the release`() {
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 0))
        assertTrue(Version(1, 0, 0) > Version(1, 0, 0, "alpha"))
        assertTrue(Version(1, 0, 0, "rc.1") < Version(1, 0, 0))
    }

    @Test
    fun `pre-release does not outrank a higher core version`() {
        assertTrue(Version(1, 0, 1, "alpha") > Version(1, 0, 0))
    }

    @Test
    fun `semver spec precedence example`() {
        val ordered =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
                "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        assertEquals(ordered, ordered.shuffled(java.util.Random(7)).sorted())
        for (i in 0 until ordered.size - 1) assertTrue(ordered[i] < ordered[i + 1])
    }

    @Test
    fun `build metadata is ignored in comparison and equality`() {
        val a = Version(1, 0, 0, buildMetadata = "a")
        val b = Version(1, 0, 0, buildMetadata = "b")
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a, Version(1, 0, 0))
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun `equals and hashCode`() {
        assertEquals(Version(1, 2, 3, "rc.1"), Version(1, 2, 3, "rc.1"))
        assertEquals(Version(1, 2, 3, "rc.1").hashCode(), Version(1, 2, 3, "rc.1").hashCode())
        assertEquals(Version(1, 2, 3).hashCode(), Version(1, 2, 3).hashCode())
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 4))
        assertNotEquals(Version(1, 2, 3), Version(1, 2, 3, "rc"))
        assertNotEquals(Version(1, 2, 3, "rc.1"), Version(1, 2, 3, "rc.2"))
        assertNotEquals<Any?>(Version(1, 2, 3), "1.2.3")
        assertNotEquals<Any?>(Version(1, 2, 3), null)
    }

    @Test
    fun `versions work as set and map keys`() {
        val set = setOf("1.0.0".toVersion(), "1.0.0+x".toVersion(), "2.0.0".toVersion())
        assertEquals(2, set.size)
        assertEquals("a", mapOf(Version(1, 0, 0) to "a")[Version(1, 0, 0, buildMetadata = "z")])
    }

    @Test
    fun `sorting a list of versions`() {
        val sorted = listOf("2.0.0", "1.0.0", "1.0.0-beta", "1.10.0", "1.2.0").map { it.toVersion() }.sorted()
        assertEquals(listOf("1.0.0-beta", "1.0.0", "1.2.0", "1.10.0", "2.0.0"), sorted.map { it.toString() })
    }

    @Test
    fun `toString round trips through parse`() {
        listOf("1.2.3", "1.2.3-alpha.1", "1.2.3+b", "0.0.0-0+0", "1.2.3-a-b.c+d-e").forEach {
            it.toVersion().toString() shouldBe it
        }
    }
}
