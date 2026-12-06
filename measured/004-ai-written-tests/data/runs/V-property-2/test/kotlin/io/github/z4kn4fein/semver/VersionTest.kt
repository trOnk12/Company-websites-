package io.github.z4kn4fein.semver

import io.kotest.matchers.shouldBe
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    // ---------- construction ----------

    @Test
    fun `default constructor gives 0 0 0`() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals(v, Version.min)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun `constructor keeps all parts`() {
        val v = Version(1, 2, 3, "alpha.1", "build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
    }

    @Test
    fun `negative numbers are rejected`() {
        assertThrows<VersionFormatException> { Version(-1, 0, 0) }
        assertThrows<VersionFormatException> { Version(0, -1, 0) }
        assertThrows<VersionFormatException> { Version(0, 0, -1) }
    }

    @Test
    fun `negative number messages name the field`() {
        assertEquals("The major number must be >= 0.", assertThrows<VersionFormatException> { Version(-1) }.message)
        assertEquals("The minor number must be >= 0.", assertThrows<VersionFormatException> { Version(0, -1) }.message)
        assertEquals("The patch number must be >= 0.", assertThrows<VersionFormatException> { Version(0, 0, -1) }.message)
    }

    @Test
    fun `property negative component always rejected`() =
        runBlocking {
            checkAll(Arb.int(Int.MIN_VALUE..-1), numberArb, numberArb) { neg, a, b ->
                assertThrows<VersionFormatException> { Version(neg, a, b) }
                assertThrows<VersionFormatException> { Version(a, neg, b) }
                assertThrows<VersionFormatException> { Version(a, b, neg) }
            }
        }

    @ParameterizedTest
    @ValueSource(strings = ["", "  ", "alpha.", ".alpha", "a..b", "01", "alpha.01", "a_b", "a b", "al#pha"])
    fun `invalid pre-release in constructor`(pre: String) {
        if (pre.isBlank()) {
            // blank pre-release is normalised to "0"
            assertEquals("0", Version(1, 0, 0, pre).preRelease)
        } else {
            assertThrows<VersionFormatException> { Version(1, 0, 0, pre) }
        }
    }

    @Test
    fun `pre-release part error messages`() {
        assertTrue(assertThrows<VersionFormatException> { Version(1, 0, 0, "a..b") }.message!!.contains("empty part"))
        assertTrue(assertThrows<VersionFormatException> { Version(1, 0, 0, "01") }.message!!.contains("leading zero"))
        assertTrue(assertThrows<VersionFormatException> { Version(1, 0, 0, "a_b") }.message!!.contains("invalid character"))
    }

    // ---------- derived flags ----------

    @Test
    fun `isPreRelease and isStable`() {
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(1, 0, 0, "alpha").isStable)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertTrue(Version(1, 0, 0).isStable)
        assertFalse(Version(0, 9, 0).isStable)
        assertFalse(Version(0, 0, 0, "x").isStable)
        assertTrue(Version(1, 0, 0, buildMetadata = "b").isStable)
    }

    @Test
    fun `property stability rule`() =
        runBlocking {
            checkAll(versionArb) { v ->
                assertEquals(v.preRelease != null, v.isPreRelease)
                assertEquals(v.major > 0 && v.preRelease == null, v.isStable)
            }
        }

    // ---------- parse: strict ----------

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1,2,3,,",
        "0.0.0,0,0,0,,",
        "10.20.30,10,20,30,,",
        "1.2.3-alpha,1,2,3,alpha,",
        "1.2.3-alpha.1,1,2,3,alpha.1,",
        "1.2.3-0.3.7,1,2,3,0.3.7,",
        "1.2.3-x.7.z.92,1,2,3,x.7.z.92,",
        "1.2.3-a-b,1,2,3,a-b,",
        "1.2.3+build,1,2,3,,build",
        "1.2.3+001,1,2,3,,001",
        "1.2.3-beta+exp.sha.5114f85,1,2,3,beta,exp.sha.5114f85",
        "1.2.3--,1,2,3,-,",
        "1.2.3-1a,1,2,3,1a,",
    )
    fun `strict parse valid`(
        text: String,
        major: Int,
        minor: Int,
        patch: Int,
        pre: String?,
        build: String?,
    ) {
        val v = Version.parse(text)
        assertEquals(major, v.major)
        assertEquals(minor, v.minor)
        assertEquals(patch, v.patch)
        assertEquals(pre, v.preRelease)
        assertEquals(build, v.buildMetadata)
        assertEquals(text, v.toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "v1.2.3", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "-1.2.3", "1.2.3-", "1.2.3+",
            "1.2.3-01", "1.2.3-a..b", "1.2.3-a.", "1.2.3+a..b", "1.2.3+a_b", " 1.2.3", "1.2.3 ", "a.b.c",
            "1.2.3-alpha_1", "99999999999.0.0", "1.2.3-+b",
        ],
    )
    fun `strict parse invalid`(text: String) {
        assertThrows<VersionFormatException> { Version.parse(text) }
        assertThrows<VersionFormatException> { text.toVersion() }
        assertNull(text.toVersionOrNull())
    }

    @Test
    fun `invalid parse message contains the input`() {
        assertEquals("Invalid version: nope", assertThrows<VersionFormatException> { "nope".toVersion() }.message)
    }

    @Test
    fun `strict is the default`() {
        assertThrows<VersionFormatException> { Version.parse("1.2") }
        assertThrows<VersionFormatException> { "v1.2.3".toVersion() }
    }

    // ---------- parse: loose ----------

    @ParameterizedTest
    @CsvSource(
        "1,1,0,0",
        "1.2,1,2,0",
        "1.2.3,1,2,3",
        "v1,1,0,0",
        "v1.2,1,2,0",
        "v1.2.3,1,2,3",
    )
    fun `loose parse accepts partial and v prefix`(
        text: String,
        major: Int,
        minor: Int,
        patch: Int,
    ) {
        val v = text.toVersion(strict = false)
        assertEquals(Version(major, minor, patch), v)
        assertEquals(v, text.toVersionOrNull(strict = false))
        assertEquals(v, Version.parse(text, strict = false))
    }

    @Test
    fun `loose parse keeps pre-release and build`() {
        val v = "v1.2-beta.1+b7".toVersion(strict = false)
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(0, v.patch)
        assertEquals("beta.1", v.preRelease)
        assertEquals("b7", v.buildMetadata)
        assertEquals("1.2.0-beta.1+b7", v.toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "vv1", "v", "1.2.3.4", "01", "1.x", "a", "v1.2.3-", "V1.2.3"])
    fun `loose parse invalid`(text: String) {
        assertThrows<VersionFormatException> { text.toVersion(strict = false) }
        assertNull(text.toVersionOrNull(strict = false))
    }

    @Test
    fun `property parse of toString round trips`() =
        runBlocking {
            checkAll(versionArb) { v ->
                val parsed = v.toString().toVersion()
                assertEquals(v.major, parsed.major)
                assertEquals(v.minor, parsed.minor)
                assertEquals(v.patch, parsed.patch)
                assertEquals(v.preRelease, parsed.preRelease)
                assertEquals(v.buildMetadata, parsed.buildMetadata)
                assertEquals(v.toString(), parsed.toString())
                assertEquals(v, parsed)
            }
        }

    @Test
    fun `property strict and loose agree on full versions`() =
        runBlocking {
            checkAll(versionArb) { v ->
                assertEquals(v.toString(), v.toString().toVersion(strict = false).toString())
                assertEquals(v.toString(), ("v" + v.toString()).toVersion(strict = false).toString())
            }
        }

    @Test
    fun `property toVersionOrNull agrees with toVersion`() =
        runBlocking {
            checkAll(versionArb) { v ->
                assertEquals(v.toString().toVersion(), v.toString().toVersionOrNull())
                // appending garbage makes it invalid in both
                val bad = v.toString() + "_"
                assertNull(bad.toVersionOrNull())
                assertThrows<VersionFormatException> { bad.toVersion() }
            }
        }

    // ---------- copy / destructuring / withoutSuffixes ----------

    @Test
    fun `copy with no arguments keeps everything`() {
        val v = Version(1, 2, 3, "rc.1", "b")
        val c = v.copy()
        assertEquals(v.toString(), c.toString())
    }

    @Test
    fun `copy overrides single fields`() {
        val v = Version(1, 2, 3, "rc.1", "b")
        assertEquals("9.2.3-rc.1+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-rc.1+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-rc.1+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-beta+b", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3-rc.1+z", v.copy(buildMetadata = "z").toString())
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-rc.1", v.copy(buildMetadata = null).toString())
    }

    @Test
    fun `copy validates`() {
        assertThrows<VersionFormatException> { Version(1).copy(major = -1) }
        assertThrows<VersionFormatException> { Version(1).copy(preRelease = "a..b") }
    }

    @Test
    fun `destructuring`() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc", pre)
        assertEquals("b", build)
        val (a, _, _, p2, b2) = Version(4, 5, 6)
        assertEquals(4, a)
        assertNull(p2)
        assertNull(b2)
    }

    @Test
    fun `withoutSuffixes strips pre-release and build`() {
        val v = Version(1, 2, 3, "rc", "b").withoutSuffixes()
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals("1.2.3", v.toString())
    }

    @Test
    fun `property withoutSuffixes`() =
        runBlocking {
            checkAll(versionArb) { v ->
                val s = v.withoutSuffixes()
                assertEquals(Version(v.major, v.minor, v.patch).toString(), s.toString())
                assertFalse(s.isPreRelease)
                assertEquals(s.toString(), s.withoutSuffixes().toString())
                assertTrue(s >= v)
            }
        }

    @Test
    fun `property copy with own values is identity`() =
        runBlocking {
            checkAll(versionArb) { v ->
                val c = v.copy(v.major, v.minor, v.patch, v.preRelease, v.buildMetadata)
                assertEquals(v.toString(), c.toString())
                assertEquals(v, c)
            }
        }

    // ---------- comparison ----------

    @Test
    fun `semver spec precedence chain`() {
        val ordered =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
                "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        for (i in ordered.indices) {
            for (j in ordered.indices) {
                assertEquals(i.compareTo(j).coerceIn(-1, 1), ordered[i].compareTo(ordered[j]).coerceIn(-1, 1), "${ordered[i]} vs ${ordered[j]}")
            }
        }
    }

    @Test
    fun `major minor patch ordering`() {
        assertTrue("2.0.0".toVersion() > "1.9.9".toVersion())
        assertTrue("1.2.0".toVersion() > "1.1.9".toVersion())
        assertTrue("1.1.2".toVersion() > "1.1.1".toVersion())
        assertTrue("1.0.0".toVersion() < "1.0.1".toVersion())
        assertTrue("10.0.0".toVersion() > "9.0.0".toVersion())
    }

    @Test
    fun `numeric pre-release parts compare numerically and before alphanumeric`() {
        assertTrue("1.0.0-2".toVersion() < "1.0.0-10".toVersion())
        assertTrue("1.0.0-99".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-a".toVersion() < "1.0.0-b".toVersion())
        assertTrue("1.0.0-A".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-a".toVersion() < "1.0.0-a.0".toVersion())
    }

    @Test
    fun `build metadata is ignored in comparison and equality`() {
        assertEquals("1.0.0+a".toVersion(), "1.0.0+b".toVersion())
        assertEquals(0, "1.0.0+a".toVersion().compareTo("1.0.0".toVersion()))
        assertEquals("1.0.0+a".toVersion().hashCode(), "1.0.0+b".toVersion().hashCode())
    }

    @Test
    fun `equals with other types`() {
        assertNotEquals<Any?>(Version(1), "1.0.0")
        assertNotEquals<Any?>(Version(1), null)
        assertNotEquals(Version(1), Version(2))
        assertNotEquals(Version(1, 0, 0, "a"), Version(1))
    }

    @Test
    fun `property compare is reflexive antisymmetric and consistent with equals`() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                assertEquals(0, a.compareTo(a))
                assertEquals(a.compareTo(b).coerceIn(-1, 1), -b.compareTo(a).coerceIn(-1, 1))
                assertEquals(a.compareTo(b) == 0, a == b)
                if (a == b) assertEquals(a.hashCode(), b.hashCode())
            }
        }

    @Test
    fun `property compare is transitive`() =
        runBlocking {
            checkAll(versionArb, versionArb, versionArb) { a, b, c ->
                if (a <= b && b <= c) assertTrue(a <= c)
                if (a >= b && b >= c) assertTrue(a >= c)
            }
        }

    @Test
    fun `property sorting is consistent`() =
        runBlocking {
            checkAll(Arb.list(versionArb, 0..12)) { list ->
                val sorted = list.sorted()
                sorted.zipWithNext().forEach { (x, y) -> assertTrue(x <= y) }
                assertEquals(list.size, sorted.size)
                assertEquals(sorted, sorted.shuffled().sorted())
            }
        }

    @Test
    fun `property release is greater than its pre-releases`() =
        runBlocking {
            checkAll(versionArb) { v ->
                val pre = v.copy(preRelease = "alpha")
                pre.withoutSuffixes() shouldBeGreaterThan pre
            }
        }

    @Test
    fun `property equal hashes for equal versions built differently`() =
        runBlocking {
            checkAll(versionArb) { v ->
                val other = v.toString().toVersion()
                assertEquals(v.hashCode(), other.hashCode())
                assertEquals(v.copy(buildMetadata = "zzz").hashCode(), v.copy(buildMetadata = null).hashCode())
            }
        }

    @Test
    fun `property numeric field ordering dominates`() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                if (a.major != b.major) assertEquals(a.major.compareTo(b.major), a.compareTo(b).coerceIn(-1, 1))
                else if (a.minor != b.minor) assertEquals(a.minor.compareTo(b.minor), a.compareTo(b).coerceIn(-1, 1))
                else if (a.patch != b.patch) assertEquals(a.patch.compareTo(b.patch), a.compareTo(b).coerceIn(-1, 1))
            }
        }

    @Test
    fun `property toString format`() =
        runBlocking {
            checkAll(versionArb) { v ->
                val expected =
                    "${v.major}.${v.minor}.${v.patch}" +
                        (v.preRelease?.let { "-$it" } ?: "") +
                        (v.buildMetadata?.let { "+$it" } ?: "")
                assertEquals(expected, v.toString())
            }
        }

    @Test
    fun `less than example using matchers`() {
        Version(1, 0, 0) shouldBeLessThan Version(1, 0, 1)
        Version(1, 0, 0) shouldBe Version(1, 0, 0)
        assertNotNull(Version.min)
    }
}
