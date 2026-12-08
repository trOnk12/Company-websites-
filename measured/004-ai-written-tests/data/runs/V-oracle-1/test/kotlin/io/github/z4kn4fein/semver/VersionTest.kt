package io.github.z4kn4fein.semver

import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull
import io.kotest.property.arbitrary.element
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import org.junit.jupiter.api.Disabled
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    private fun v(s: String) = s.toVersion()

    // ---------- construction ----------

    @Test
    fun constructorDefaultsToZero() {
        val v = Version()
        assertEquals(0, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertEquals("0.0.0", v.toString())
    }

    @Test
    fun minIsZeroZeroZero() {
        assertEquals(Version(0, 0, 0), Version.min)
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun constructorWithAllArguments() {
        val v = Version(1, 2, 3, "beta.2", "sha.5")
        assertEquals("1.2.3-beta.2+sha.5", v.toString())
        assertEquals("beta.2", v.preRelease)
        assertEquals("sha.5", v.buildMetadata)
    }

    @Test
    fun constructorWithNamedArguments() {
        assertEquals("1.0.5", Version(major = 1, patch = 5).toString())
        assertEquals("0.2.0", Version(minor = 2).toString())
        assertEquals("0.0.0-rc.1", Version(preRelease = "rc.1").toString())
        assertEquals("0.0.0+b", Version(buildMetadata = "b").toString())
    }

    @Test
    fun constructorRejectsNegativeNumbers() {
        assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }
        assertFailsWith<VersionFormatException> { Version(0, -1, 0) }
        assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
        assertFailsWith<VersionFormatException> { Version(Int.MIN_VALUE) }
    }

    @Test
    fun constructorRejectsInvalidPreRelease() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a.") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, ".a") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a b") }
    }

    @Test
    fun constructorAcceptsLegalPreReleaseForms() {
        assertEquals("0", Version(1, 0, 0, "0").preRelease)
        assertEquals("0A.is.legal", Version(1, 0, 0, "0A.is.legal").preRelease)
        assertEquals("-", Version(1, 0, 0, "-").preRelease)
        assertEquals("a-b.1-1", Version(1, 0, 0, "a-b.1-1").preRelease)
    }

    // ---------- flags ----------

    @Test
    fun isPreRelease() {
        assertTrue(v("1.0.0-alpha").isPreRelease)
        assertTrue(v("0.0.1-0").isPreRelease)
        assertFalse(v("1.0.0").isPreRelease)
        assertFalse(v("1.0.0+build").isPreRelease)
    }

    @Test
    fun isStableNeedsPositiveMajorAndNoPreRelease() {
        assertTrue(v("1.0.0").isStable)
        assertTrue(v("5.4.3+build").isStable)
        assertFalse(v("0.9.9").isStable)
        assertFalse(v("0.0.0").isStable)
        assertFalse(v("1.0.0-rc.1").isStable)
        assertFalse(v("0.1.0-alpha").isStable)
    }

    // ---------- destructuring / toString / copy ----------

    @Test
    fun destructuring() {
        val (major, minor, patch, pre, build) = v("4.5.6-rc.1+b9")
        assertEquals(4, major)
        assertEquals(5, minor)
        assertEquals(6, patch)
        assertEquals("rc.1", pre)
        assertEquals("b9", build)
        val (a, b, c, d, e) = v("1.2.3")
        assertEquals(listOf(1, 2, 3), listOf(a, b, c))
        assertNull(d)
        assertNull(e)
    }

    @Test
    fun toStringFormats() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a", Version(1, 2, 3, "a").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, null, "b").toString())
        assertEquals("1.2.3-a+b", Version(1, 2, 3, "a", "b").toString())
    }

    @Test
    fun copyWithoutArgumentsEqualsOriginal() {
        val v = v("1.2.3-a.1+b")
        val c = v.copy()
        assertEquals(v, c)
        assertEquals(v.toString(), c.toString())
    }

    @Test
    fun copyChangesOnlyRequestedParts() {
        val v = v("1.2.3-a.1+b")
        assertEquals("9.2.3-a.1+b", v.copy(major = 9).toString())
        assertEquals("1.9.3-a.1+b", v.copy(minor = 9).toString())
        assertEquals("1.2.9-a.1+b", v.copy(patch = 9).toString())
        assertEquals("1.2.3-z+b", v.copy(preRelease = "z").toString())
        assertEquals("1.2.3-a.1+z", v.copy(buildMetadata = "z").toString())
    }

    @Test
    fun copyCanClearPreReleaseAndBuild() {
        val v = v("1.2.3-a.1+b")
        assertEquals("1.2.3+b", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-a.1", v.copy(buildMetadata = null).toString())
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
    }

    @Test
    fun copyDoesNotModifyOriginal() {
        val v = v("1.2.3-a+b")
        v.copy(major = 7, preRelease = null, buildMetadata = null)
        assertEquals("1.2.3-a+b", v.toString())
    }

    @Test
    fun copyValidates() {
        assertFailsWith<VersionFormatException> { v("1.0.0").copy(major = -1) }
        assertFailsWith<VersionFormatException> { v("1.0.0").copy(preRelease = "01") }
    }

    // ---------- precedence ----------

    @Test
    fun specExamplePrecedenceChain() {
        val chain =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta", "1.0.0-beta.2",
                "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map(::v)
        for (i in chain.indices) {
            for (j in chain.indices) {
                assertEquals(i.compareTo(j).coerceIn(-1, 1), chain[i].compareTo(chain[j]).coerceIn(-1, 1), "${chain[i]} vs ${chain[j]}")
            }
        }
    }

    @Test
    fun specExampleNumericOrdering() {
        val chain = listOf("1.0.0", "2.0.0", "2.1.0", "2.1.1").map(::v)
        for (i in 0 until chain.size - 1) {
            assertTrue(chain[i] < chain[i + 1])
            assertTrue(chain[i + 1] > chain[i])
        }
    }

    @Test
    fun numericComparisonIsNotLexical() {
        assertTrue(v("1.2.10") > v("1.2.9"))
        assertTrue(v("1.10.0") > v("1.9.0"))
        assertTrue(v("10.0.0") > v("9.0.0"))
        assertTrue(v("1.0.0-beta.11") > v("1.0.0-beta.2"))
    }

    @Test
    fun majorDominatesMinorDominatesPatch() {
        assertTrue(v("2.0.0") > v("1.99.99"))
        assertTrue(v("1.2.0") > v("1.1.99"))
        assertTrue(v("0.0.2") > v("0.0.1"))
    }

    @Test
    fun preReleaseIsLowerThanRelease() {
        assertTrue(v("1.0.0-alpha") < v("1.0.0"))
        assertTrue(v("1.0.0-0") < v("1.0.0"))
        assertTrue(v("1.0.0") > v("1.0.0-zzz"))
        // pre-release of a higher core still beats release of lower core
        assertTrue(v("1.0.1-alpha") > v("1.0.0"))
    }

    @Test
    fun numericIdentifiersAreLowerThanAlphanumeric() {
        assertTrue(v("1.0.0-1") < v("1.0.0-a"))
        assertTrue(v("1.0.0-99999") < v("1.0.0-0a"))
        assertTrue(v("1.0.0-alpha.1") < v("1.0.0-alpha.a"))
    }

    @Test
    fun alphanumericIdentifiersCompareInAsciiOrder() {
        assertTrue(v("1.0.0-a") < v("1.0.0-b"))
        assertTrue(v("1.0.0-B") < v("1.0.0-a"))
        assertTrue(v("1.0.0-a-") > v("1.0.0-a"))
        assertTrue(v("1.0.0-a1") < v("1.0.0-a2"))
        assertTrue(v("1.0.0-a10") < v("1.0.0-a2"))
        assertTrue(v("1.0.0--") < v("1.0.0-a"))
    }

    @Test
    fun largerSetOfPreReleaseFieldsWinsWhenPrefixEqual() {
        assertTrue(v("1.0.0-alpha") < v("1.0.0-alpha.1"))
        assertTrue(v("1.0.0-1.2") < v("1.0.0-1.2.0"))
        assertTrue(v("1.0.0-a.b.c") > v("1.0.0-a.b"))
    }

    @Test
    fun firstDifferingIdentifierDecides() {
        assertTrue(v("1.0.0-a.5.z") < v("1.0.0-b.1"))
        assertTrue(v("1.0.0-1.2.3") < v("1.0.0-1.3"))
    }

    @Test
    fun buildMetadataIgnoredForPrecedence() {
        assertEquals(0, v("1.0.0+a").compareTo(v("1.0.0+b")))
        assertEquals(0, v("1.0.0+a").compareTo(v("1.0.0")))
        assertEquals(0, v("1.0.0-rc.1+a").compareTo(v("1.0.0-rc.1+zzz")))
        assertEquals(v("1.0.0+a"), v("1.0.0+b"))
        assertEquals(v("1.0.0"), v("1.0.0+b"))
        assertTrue(v("1.0.1+a") > v("1.0.0+z"))
    }

    @Disabled("KNOWN BUG: numeric identifiers above Int.MAX_VALUE are compared as text (PreRelease.compareParts uses toIntOrNull); spec 11.4.1 says numerically")
    @Test
    fun hugeNumericPreReleaseIdentifiersCompareNumerically() {
        // Spec: identifiers consisting of only digits are compared numerically (no size limit given)
        assertTrue(v("1.0.0-10000000000") > v("1.0.0-9999999999"))
        assertTrue(v("1.0.0-4294967296") > v("1.0.0-4294967295"))
    }

    // ---------- equals / hashCode ----------

    @Test
    fun equalsBasics() {
        val a = v("1.2.3-rc.1")
        assertEquals(a, a)
        assertEquals(a, v("1.2.3-rc.1"))
        assertNotEquals(a, v("1.2.3"))
        assertNotEquals(a, v("1.2.4-rc.1"))
        assertNotEquals(a, v("1.3.3-rc.1"))
        assertNotEquals(a, v("2.2.3-rc.1"))
        assertNotEquals(a, v("1.2.3-rc.2"))
        assertFalse(a.equals(null))
        assertFalse(a.equals("1.2.3-rc.1"))
        assertFalse(a.equals(1))
    }

    @Test
    fun equalVersionsHaveEqualHashCodes() {
        assertEquals(v("1.2.3").hashCode(), v("1.2.3").hashCode())
        assertEquals(v("1.2.3-a.1").hashCode(), v("1.2.3-a.1").hashCode())
        assertEquals(v("1.2.3+x").hashCode(), v("1.2.3+y").hashCode())
        assertEquals(v("1.2.3-a+x").hashCode(), v("1.2.3-a+y").hashCode())
    }

    @Test
    fun versionsWorkInHashSetsAndSortedCollections() {
        val set = hashSetOf(v("1.0.0"), v("1.0.0+b"), v("2.0.0"), v("1.0.0-a"))
        assertEquals(3, set.size)
        val sorted = listOf("2.0.0", "1.0.0-rc.1", "1.0.0", "0.9.0", "1.0.0-alpha").map(::v).sorted()
        assertEquals(listOf("0.9.0", "1.0.0-alpha", "1.0.0-rc.1", "1.0.0", "2.0.0"), sorted.map { it.toString() })
        assertEquals(v("2.0.0"), sorted.max())
        assertEquals(v("0.9.0"), sorted.min())
    }

    @Test
    fun compareToIsConsistentWithEquals() {
        val a = v("3.1.4-pi")
        val b = v("3.1.4-pi+1")
        assertTrue(a == b)
        assertTrue(a <= b)
        assertTrue(a >= b)
        assertFalse(a < b)
        assertFalse(a > b)
    }

    // ---------- property based ----------

    private val preReleaseParts = listOf("0", "1", "2", "10", "alpha", "beta", "rc", "a-b", "0a", "x1", "Z")

    private val versionArb: Arb<Version> =
        Arb.int(0..30).let { n ->
            Arb.list(Arb.element(preReleaseParts), 1..3).orNull(0.5).let { pre ->
                Arb.int(0..30).let { _ ->
                    io.kotest.property.arbitrary.arbitrary {
                        Version(n.bind(), n.bind(), n.bind(), pre.bind()?.joinToString("."))
                    }
                }
            }
        }

    @Test
    fun propertyParseRoundTrip() =
        runBlocking {
            checkAll(versionArb) { v ->
                v.toString().toVersion() shouldBe v
                v.toString().toVersion().toString() shouldBe v.toString()
            }
        }

    @Test
    fun propertyCompareIsAntisymmetricAndReflexive() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                a.compareTo(a) shouldBe 0
                Integer.signum(a.compareTo(b)) shouldBe -Integer.signum(b.compareTo(a))
                (a == b) shouldBe (a.compareTo(b) == 0)
                if (a == b) a.hashCode() shouldBe b.hashCode()
            }
        }

    @Test
    fun propertyCompareIsTransitive() =
        runBlocking {
            checkAll(versionArb, versionArb, versionArb) { a, b, c ->
                if (a <= b && b <= c) (a <= c) shouldBe true
                if (a >= b && b >= c) (a >= c) shouldBe true
            }
        }

    @Test
    fun propertyBuildMetadataNeverAffectsEquality() =
        runBlocking {
            checkAll(versionArb) { v ->
                v.copy(buildMetadata = "meta.1") shouldBe v
                v.copy(buildMetadata = "meta.1").compareTo(v.copy(buildMetadata = "other")) shouldBe 0
            }
        }
}
