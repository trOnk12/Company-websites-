package io.github.z4kn4fein.semver

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    @Test
    fun `constructor defaults to 0_0_0`() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals(Version.min, v)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun `constructor stores all fields`() {
        val v = Version(1, 2, 3, "alpha.1", "build.5")
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertEquals("1.2.3-alpha.1+build.5", v.toString())
    }

    @Test
    fun `constructor rejects negative numbers`() {
        assertEquals(
            "The major number must be >= 0.",
            assertFailsWith<VersionFormatException> { Version(major = -1) }.message,
        )
        assertEquals(
            "The minor number must be >= 0.",
            assertFailsWith<VersionFormatException> { Version(minor = -1) }.message,
        )
        assertEquals(
            "The patch number must be >= 0.",
            assertFailsWith<VersionFormatException> { Version(patch = -1) }.message,
        )
    }

    @Test
    fun `constructor accepts zero values`() {
        Version(0, 0, 0)
    }

    @Test
    fun `constructor rejects invalid pre-release`() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
    }

    @Test
    fun `isPreRelease and isStable`() {
        assertTrue(Version(1, 0, 0).isStable)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(1, 0, 0, "alpha").isStable)
        assertTrue(Version(1, 0, 0, "alpha").isPreRelease)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(0, 1, 0, "rc").isStable)
        assertTrue(Version(2, 0, 0, buildMetadata = "b").isStable)
    }

    @ParameterizedTest
    @CsvSource(
        "0.0.0,0,0,0",
        "1.2.3,1,2,3",
        "10.20.30,10,20,30",
        "1.1.2147483647,1,1,2147483647",
    )
    fun `parse valid core versions`(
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
        assertEquals(text, v.toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0-alpha,alpha,",
        "1.0.0-alpha.1,alpha.1,",
        "1.0.0-0.3.7,0.3.7,",
        "1.0.0-x.7.z.92,x.7.z.92,",
        "1.0.0-x-y-z.--,x-y-z.--,",
        "1.0.0-alpha+001,alpha,001",
        "1.0.0+20130313144700,,20130313144700",
        "1.0.0-beta+exp.sha.5114f85,beta,exp.sha.5114f85",
        "1.0.0+21AF26D3--117B344092BD,,21AF26D3--117B344092BD",
        "1.0.0-0A.is.legal,0A.is.legal,",
        "1.0.0-1a,1a,",
    )
    fun `parse pre-release and build metadata`(
        text: String,
        pre: String?,
        build: String?,
    ) {
        val v = Version.parse(text)
        assertEquals(pre, v.preRelease)
        assertEquals(build, v.buildMetadata)
        assertEquals(text, v.toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "",
            " ",
            "1",
            "1.2",
            "1.2.3.4",
            "v1.2.3",
            "01.2.3",
            "1.02.3",
            "1.2.03",
            "-1.2.3",
            "1.2.3-",
            "1.2.3+",
            "1.2.3-01",
            "1.2.3-alpha..1",
            "1.2.3-alpha_1",
            "1.2.3+build..1",
            "1.2.3+bu_ild",
            "a.b.c",
            " 1.2.3",
            "1.2.3 ",
            "1.2.3-alpha beta",
            "99999999999.0.0",
            "1.2.3\n",
        ],
    )
    fun `parse strict rejects invalid`(text: String) {
        assertFailsWith<VersionFormatException> { Version.parse(text) }
        assertFailsWith<VersionFormatException> { text.toVersion() }
        assertNull(text.toVersionOrNull())
    }

    @Test
    fun `parse error message contains input`() {
        val e = assertFailsWith<VersionFormatException> { Version.parse("nope") }
        assertEquals("Invalid version: nope", e.message)
    }

    @ParameterizedTest
    @CsvSource(
        "1,1.0.0",
        "1.2,1.2.0",
        "1.2.3,1.2.3",
        "v1,1.0.0",
        "v1.2,1.2.0",
        "v1.2.3,1.2.3",
        "1-alpha,1.0.0-alpha",
        "1.2-alpha+b,1.2.0-alpha+b",
        "v1.2.3-rc.1+b.2,1.2.3-rc.1+b.2",
        "0,0.0.0",
    )
    fun `parse loose accepts partial and prefixed`(
        text: String,
        expected: String,
    ) {
        assertEquals(expected, Version.parse(text, strict = false).toString())
        assertEquals(expected, text.toVersion(strict = false).toString())
        assertEquals(expected, text.toVersionOrNull(strict = false).toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "x.1", "1.x", "1.2.3.4", "vv1", "V1.2.3", "01", "1.2.3-", "1.2.3-01"])
    fun `parse loose rejects invalid`(text: String) {
        assertFailsWith<VersionFormatException> { Version.parse(text, strict = false) }
        assertNull(text.toVersionOrNull(strict = false))
    }

    @Test
    fun `strict parse rejects partial and v prefixed forms that loose accepts`() {
        for (s in listOf("1", "1.2", "v1.2.3")) {
            assertNull(s.toVersionOrNull(strict = true))
            assertNotNull(s.toVersionOrNull(strict = false))
        }
    }

    @Test
    fun `toVersionOrNull returns version for valid input`() {
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
        assertEquals("1.2.3-a+b", "1.2.3-a+b".toVersionOrNull().toString())
    }

    @Test
    fun `copy keeps values when no args`() {
        val v = Version(1, 2, 3, "a", "b")
        val c = v.copy()
        assertEquals("1.2.3-a+b", c.toString())
    }

    @Test
    fun `copy replaces individual fields`() {
        val v = Version(1, 2, 3, "a", "b")
        assertEquals("9.2.3-a+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-a+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-a+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-z+b", v.copy(preRelease = "z").toString())
        assertEquals("1.2.3-a+z", v.copy(buildMetadata = "z").toString())
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-a", v.copy(buildMetadata = null).toString())
    }

    @Test
    fun `copy does not mutate original`() {
        val v = Version(1, 2, 3)
        v.copy(major = 5)
        assertEquals(1, v.major)
    }

    @Test
    fun `copy validates`() {
        assertFailsWith<VersionFormatException> { Version(1, 2, 3).copy(major = -1) }
        assertFailsWith<VersionFormatException> { Version(1, 2, 3).copy(preRelease = "01") }
    }

    @Test
    fun `destructuring yields all components`() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "rc.1", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("rc.1", pre)
        assertEquals("b", build)
        val (a, b, c, d, e) = Version(4, 5, 6)
        assertEquals(listOf(4, 5, 6), listOf(a, b, c))
        assertNull(d)
        assertNull(e)
    }

    @Test
    fun `compareTo orders by major minor patch`() {
        assertTrue(Version(2, 0, 0) > Version(1, 9, 9))
        assertTrue(Version(1, 0, 0) < Version(2, 0, 0))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 9))
        assertTrue(Version(1, 1, 0) < Version(1, 2, 0))
        assertTrue(Version(1, 1, 2) > Version(1, 1, 1))
        assertTrue(Version(1, 1, 1) < Version(1, 1, 2))
        assertEquals(0, Version(1, 1, 1).compareTo(Version(1, 1, 1)))
        assertEquals(1, Version(2, 0, 0).compareTo(Version(1, 0, 0)))
        assertEquals(-1, Version(1, 0, 0).compareTo(Version(2, 0, 0)))
    }

    @Test
    fun `compareTo major takes precedence over minor and patch`() {
        assertTrue(Version(2, 0, 0) > Version(1, 99, 99))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 99))
    }

    @Test
    fun `pre-release is lower than release`() {
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 0))
        assertTrue(Version(1, 0, 0) > Version(1, 0, 0, "alpha"))
    }

    @Test
    fun `spec precedence chain`() {
        val chain =
            listOf(
                "1.0.0-alpha",
                "1.0.0-alpha.1",
                "1.0.0-alpha.beta",
                "1.0.0-beta",
                "1.0.0-beta.2",
                "1.0.0-beta.11",
                "1.0.0-rc.1",
                "1.0.0",
            ).map { it.toVersion() }
        for (i in 0 until chain.size - 1) {
            assertTrue(chain[i] < chain[i + 1], "${chain[i]} < ${chain[i + 1]}")
            assertTrue(chain[i + 1] > chain[i])
        }
        assertEquals(chain, chain.shuffled().sorted())
    }

    @Test
    fun `build metadata is ignored in comparison and equality`() {
        val a = Version(1, 0, 0, buildMetadata = "a")
        val b = Version(1, 0, 0, buildMetadata = "b")
        val c = Version(1, 0, 0)
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a, c)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(a.hashCode(), c.hashCode())
        assertEquals(1, setOf(a, b, c).size)
    }

    @Test
    fun `equals semantics`() {
        val v = Version(1, 2, 3, "a")
        assertEquals(v, v)
        assertEquals(v, Version(1, 2, 3, "a"))
        assertNotEquals(v, Version(1, 2, 3))
        assertNotEquals(v, Version(1, 2, 3, "b"))
        assertNotEquals(v, Version(1, 2, 4, "a"))
        assertNotEquals(v, Version(1, 3, 3, "a"))
        assertNotEquals(v, Version(2, 2, 3, "a"))
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.2.3-a"))
    }

    @Test
    fun `equal versions have equal hash codes`() {
        assertEquals(Version(1, 2, 3, "a.1").hashCode(), "1.2.3-a.1".toVersion().hashCode())
        assertEquals(Version(1, 2, 3).hashCode(), "1.2.3".toVersion().hashCode())
    }

    @Test
    fun `different versions work as distinct map keys`() {
        val map = mapOf(Version(1, 2, 3) to "a", Version(1, 2, 4) to "b", Version(1, 2, 3, "x") to "c")
        assertEquals("a", map[Version(1, 2, 3)])
        assertEquals("b", map["1.2.4".toVersion()])
        assertEquals("c", map["1.2.3-x".toVersion()])
    }

    @Test
    fun `toString round trips`() {
        for (s in listOf("0.0.0", "1.2.3", "1.2.3-a", "1.2.3+b", "1.2.3-a.b.1+c.d", "1.0.0-0.3.7")) {
            assertEquals(s, s.toVersion().toString())
        }
    }

    @Test
    fun `property round trip of toString and parse`() =
        runBlocking {
            checkAll(Arb.int(0..10_000), Arb.int(0..10_000), Arb.int(0..10_000)) { a, b, c ->
                val v = Version(a, b, c)
                v.toString() shouldBe "$a.$b.$c"
                Version.parse(v.toString()) shouldBe v
            }
        }

    @Test
    fun `property compare is consistent with tuple order`() =
        runBlocking {
            val n = Arb.int(0..5)
            checkAll(n, n, n, n, n, n) { a, b, c, d, e, f ->
                val x = Version(a, b, c)
                val y = Version(d, e, f)
                val expected = compareValuesBy(Triple(a, b, c), Triple(d, e, f), { it.first }, { it.second }, { it.third })
                Integer.signum(x.compareTo(y)) shouldBe Integer.signum(expected)
                Integer.signum(y.compareTo(x)) shouldBe -Integer.signum(expected)
            }
        }

    @Test
    fun `kotest negative major throws`() {
        shouldThrow<VersionFormatException> { Version(-5) }
    }
}
