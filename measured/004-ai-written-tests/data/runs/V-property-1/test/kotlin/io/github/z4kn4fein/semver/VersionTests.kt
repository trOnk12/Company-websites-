package io.github.z4kn4fein.semver

import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTests {
    // ---------- parsing: examples ----------

    @Test
    fun parsesFullVersion() {
        val v = "1.2.3-alpha.1+build.5".toVersion()
        assertEquals(1, v.major)
        assertEquals(2, v.minor)
        assertEquals(3, v.patch)
        assertEquals("alpha.1", v.preRelease)
        assertEquals("build.5", v.buildMetadata)
        assertTrue(v.isPreRelease)
    }

    @Test
    fun parsesCoreOnly() {
        val v = Version.parse("10.20.30")
        assertEquals(Triple(10, 20, 30), Triple(v.major, v.minor, v.patch))
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertFalse(v.isPreRelease)
    }

    @Test
    fun parsesBuildWithoutPreRelease() {
        val v = "1.0.0+exp.sha.5114f85".toVersion()
        assertNull(v.preRelease)
        assertEquals("exp.sha.5114f85", v.buildMetadata)
    }

    @Test
    fun parsesHyphenatedIdentifiers() {
        val v = "1.0.0-x-y-z.--+a-b".toVersion()
        assertEquals("x-y-z.--", v.preRelease)
        assertEquals("a-b", v.buildMetadata)
    }

    @Test
    fun parsesNumericLookingNonNumericPreRelease() {
        assertEquals("0a", "1.0.0-0a".toVersion().preRelease)
        assertEquals("01a", "1.0.0-01a".toVersion().preRelease)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "v1.2.3", "1.2.3-", "1.2.3+", "1.2.3-01",
            "1.2.3-a..b", "1.2.3-a.", "1.2.3-.a", "1.2.3-a_b", "1.2.3+a..b", "1.2.3+a_b", " 1.2.3", "1.2.3 ",
            "-1.2.3", "1.-2.3", "a.b.c", "1.2.3-alpha+build+more",
        ],
    )
    fun strictParsingRejectsInvalid(input: String) {
        assertFailsWith<VersionFormatException> { input.toVersion() }
        assertNull(input.toVersionOrNull())
        assertFailsWith<VersionFormatException> { Version.parse(input) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "v1", "v1.2", "v1.2.3", "1.2.3", "1-alpha", "v1.2-alpha+b"])
    fun strictRejectsLooseOnlyInputButLooseAccepts(input: String) {
        if (!input.matches(Regex("^\\d+\\.\\d+\\.\\d+.*$"))) {
            assertFailsWith<VersionFormatException> { input.toVersion(strict = true) }
            assertNull(input.toVersionOrNull(strict = true))
        }
        input.toVersion(strict = false)
        assertTrue(input.toVersionOrNull(strict = false) != null)
    }

    @Test
    fun looseParsingFillsMissingParts() {
        assertEquals(Version(1, 0, 0), "1".toVersion(false))
        assertEquals(Version(1, 2, 0), "1.2".toVersion(false))
        assertEquals(Version(1, 2, 3), "v1.2.3".toVersion(false))
        val v = "v2-beta.1+meta".toVersion(false)
        assertEquals(2, v.major)
        assertEquals(0, v.minor)
        assertEquals(0, v.patch)
        assertEquals("beta.1", v.preRelease)
        assertEquals("meta", v.buildMetadata)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "x", "1.2.3.4", "vv1", "01", "1.", ".1", "V1"])
    fun looseParsingRejectsInvalid(input: String) {
        assertFailsWith<VersionFormatException> { input.toVersion(strict = false) }
        assertNull(input.toVersionOrNull(strict = false))
    }

    @Test
    fun numbersOverflowingIntAreRejected() {
        assertFailsWith<VersionFormatException> { "99999999999.0.0".toVersion() }
        assertNull("1.99999999999.0".toVersionOrNull())
        assertFailsWith<VersionFormatException> { "99999999999".toVersion(false) }
    }

    @Test
    fun maxIntIsAccepted() {
        assertEquals(Int.MAX_VALUE, "${Int.MAX_VALUE}.0.0".toVersion().major)
    }

    @Test
    fun errorMessageContainsInput() {
        val ex = assertFailsWith<VersionFormatException> { "nope".toVersion() }
        assertTrue(ex.message!!.contains("nope"))
    }

    // ---------- constructor ----------

    @Test
    fun defaultsAreZero() {
        assertEquals("0.0.0", Version().toString())
        assertEquals(Version.min, Version())
        assertEquals("0.0.0", Version.min.toString())
    }

    @Test
    fun constructorRejectsNegatives() {
        assertFailsWith<VersionFormatException> { Version(major = -1) }
        assertFailsWith<VersionFormatException> { Version(minor = -1) }
        assertFailsWith<VersionFormatException> { Version(patch = -1) }
        assertFailsWith<VersionFormatException> { Version(1, 2, 3).copy(major = -5) }
    }

    @Test
    fun constructorValidatesPreRelease() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, preRelease = "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, preRelease = "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, preRelease = "a_b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, preRelease = "a.") }
    }

    @Test
    fun blankPreReleaseBecomesZero() {
        assertEquals("0", Version(1, 0, 0, preRelease = "").preRelease)
        assertEquals("0", Version(1, 0, 0, preRelease = "   ").preRelease)
        assertTrue(Version(1, 0, 0, preRelease = "").isPreRelease)
    }

    @Test
    fun preReleaseIsTrimmed() {
        assertEquals("alpha.1", Version(1, 0, 0, preRelease = "  alpha.1 ").preRelease)
    }

    @Test
    fun nullPreReleaseMeansStable() {
        assertNull(Version(1, 0, 0, preRelease = null).preRelease)
    }

    // ---------- isStable / isPreRelease ----------

    @Test
    fun stabilityRules() {
        assertTrue(Version(1, 0, 0).isStable)
        assertFalse(Version(0, 9, 0).isStable)
        assertFalse(Version(1, 0, 0, "rc.1").isStable)
        assertFalse(Version(0, 0, 0, "rc.1").isStable)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertTrue(Version(0, 0, 0, "x").isPreRelease)
        assertTrue(Version(1, 0, 0, buildMetadata = "b").isStable)
    }

    // ---------- toString ----------

    @Test
    fun toStringFormats() {
        assertEquals("1.2.3", Version(1, 2, 3).toString())
        assertEquals("1.2.3-a.1", Version(1, 2, 3, "a.1").toString())
        assertEquals("1.2.3+b", Version(1, 2, 3, buildMetadata = "b").toString())
        assertEquals("1.2.3-a.1+b.2", Version(1, 2, 3, "a.1", "b.2").toString())
    }

    // ---------- destructuring / copy ----------

    @Test
    fun destructuring() {
        val (major, minor, patch, pre, build) = Version(1, 2, 3, "a", "b")
        assertEquals(1, major)
        assertEquals(2, minor)
        assertEquals(3, patch)
        assertEquals("a", pre)
        assertEquals("b", build)
    }

    @Test
    fun copyWithoutArgsEqualsOriginalIncludingBuild() {
        val v = Version(1, 2, 3, "a.1", "meta")
        val c = v.copy()
        assertEquals(v, c)
        assertEquals("meta", c.buildMetadata)
        assertEquals("a.1", c.preRelease)
    }

    @Test
    fun copyChangesOnlyGivenFields() {
        val v = Version(1, 2, 3, "a.1", "meta")
        assertEquals(Version(9, 2, 3, "a.1", "meta").toString(), v.copy(major = 9).toString())
        assertEquals("1.9.3-a.1+meta", v.copy(minor = 9).toString())
        assertEquals("1.2.9-a.1+meta", v.copy(patch = 9).toString())
        assertEquals("1.2.3-b+meta", v.copy(preRelease = "b").toString())
        assertEquals("1.2.3-a.1+other", v.copy(buildMetadata = "other").toString())
        assertEquals("1.2.3+meta", v.copy(preRelease = null).toString())
        assertEquals("1.2.3-a.1", v.copy(buildMetadata = null).toString())
    }

    // ---------- comparison: examples ----------

    @Test
    fun specPrecedenceChain() {
        val chain =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
                "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        for (i in chain.indices) {
            for (j in chain.indices) {
                assertEquals(i.compareTo(j).coerceIn(-1, 1), chain[i].compareTo(chain[j]).coerceIn(-1, 1), "$i $j")
            }
        }
    }

    @Test
    fun compareCoreNumbersInOrder() {
        assertTrue(Version(2, 0, 0) > Version(1, 9, 9))
        assertTrue(Version(1, 2, 0) > Version(1, 1, 9))
        assertTrue(Version(1, 1, 2) > Version(1, 1, 1))
        assertTrue(Version(1, 10, 0) > Version(1, 9, 0))
        assertTrue(Version(1, 0, 0, "a") < Version(1, 0, 0))
        assertTrue(Version(1, 0, 0) > Version(1, 0, 0, "a"))
        assertTrue(Version(0, 0, 1, "a") > Version(0, 0, 0))
    }

    @Test
    fun buildMetadataIgnoredInEqualityAndComparison() {
        val a = Version(1, 0, 0, "a", "x")
        val b = Version(1, 0, 0, "a", "y")
        assertEquals(a, b)
        assertEquals(0, a.compareTo(b))
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(Version(1, 0, 0), Version(1, 0, 0, buildMetadata = "z"))
    }

    @Test
    fun equalsHandlesOtherTypes() {
        assertNotEquals<Any?>(Version(1, 0, 0), null)
        assertNotEquals<Any?>(Version(1, 0, 0), "1.0.0")
        assertFalse(Version(1, 0, 0).equals(1))
    }

    @Test
    fun numericPreReleaseComparedNumerically() {
        assertTrue("1.0.0-a.2".toVersion() < "1.0.0-a.10".toVersion())
        assertTrue("1.0.0-a.1".toVersion() < "1.0.0-a.1.0".toVersion())
    }

    @Test
    fun numericPartsRankBelowAlphanumeric() {
        assertTrue("1.0.0-1".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-999".toVersion() < "1.0.0--".toVersion())
    }

    @Test
    fun alphanumericPartsCompareLexically() {
        assertTrue("1.0.0-A".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-alpha".toVersion() < "1.0.0-beta".toVersion())
        assertTrue("1.0.0-a1".toVersion() < "1.0.0-a2".toVersion())
    }

    @Test
    fun hyphenLeadingPreReleaseIsValid() {
        assertEquals("-01", "1.2.3--01".toVersion().preRelease)
    }

    @Test
    fun sortingProducesAscendingOrder() {
        val sorted =
            listOf("1.0.0", "2.0.0", "1.0.0-rc.1", "1.1.0", "0.9.0", "1.0.0-alpha").map { it.toVersion() }.sorted()
        assertEquals(
            listOf("0.9.0", "1.0.0-alpha", "1.0.0-rc.1", "1.0.0", "1.1.0", "2.0.0"),
            sorted.map { it.toString() },
        )
    }

    // ---------- property tests: parsing ----------

    @Test
    fun propertyToStringParsesBackToSameParts() =
        runBlocking {
            checkAll(versionArb) { v ->
                val parsed = v.toString().toVersion()
                parsed.major shouldBe v.major
                parsed.minor shouldBe v.minor
                parsed.patch shouldBe v.patch
                parsed.preRelease shouldBe v.preRelease
                parsed.buildMetadata shouldBe v.buildMetadata
                parsed.toString() shouldBe v.toString()
            }
        }

    @Test
    fun propertyStrictParsedEqualsLooseParsed() =
        runBlocking {
            checkAll(versionArb) { v ->
                v.toString().toVersion(strict = false).toString() shouldBe v.toString()
                v.toString().toVersionOrNull() shouldBe v
            }
        }

    @Test
    fun propertyVPrefixAcceptedOnlyInLooseMode() =
        runBlocking {
            checkAll(versionArb) { v ->
                val s = "v$v"
                s.toVersionOrNull(strict = true) shouldBe null
                s.toVersion(strict = false).toString() shouldBe v.toString()
            }
        }

    @Test
    fun propertyLoosePartialVersionsFillZeros() =
        runBlocking {
            checkAll(numberArb, numberArb) { a, b ->
                "$a".toVersion(false).toString() shouldBe "$a.0.0"
                "$a.$b".toVersion(false).toString() shouldBe "$a.$b.0"
                "$a".toVersionOrNull(true) shouldBe null
                "$a.$b".toVersionOrNull(true) shouldBe null
            }
        }

    @Test
    fun propertyLeadingZerosRejected() =
        runBlocking {
            checkAll(Arb.int(1..999)) { n ->
                "0$n.0.0".toVersionOrNull() shouldBe null
                "0.0$n.0".toVersionOrNull() shouldBe null
                "0.0.0$n".toVersionOrNull() shouldBe null
                "1.0.0-0$n".toVersionOrNull() shouldBe null
                "0$n".toVersionOrNull(false) shouldBe null
            }
        }

    @Test
    fun propertyNegativeNumbersRejected() =
        runBlocking {
            checkAll(Arb.int(Int.MIN_VALUE..-1)) { n ->
                runCatching { Version(n, 0, 0) }.isFailure shouldBe true
                runCatching { Version(0, n, 0) }.isFailure shouldBe true
                runCatching { Version(0, 0, n) }.isFailure shouldBe true
            }
        }

    @Test
    fun propertyAppendedGarbageRejected() =
        runBlocking {
            checkAll(versionArb) { v ->
                "$v.1".let { if (v.preRelease == null && v.buildMetadata == null) it.toVersionOrNull() shouldBe null }
                "$v!".toVersionOrNull() shouldBe null
                " $v".toVersionOrNull() shouldBe null
                "$v ".toVersionOrNull() shouldBe null
            }
        }

    // ---------- property tests: ordering ----------

    @Test
    fun propertyCompareIsReflexive() =
        runBlocking {
            checkAll(versionArb) { v ->
                v.compareTo(v) shouldBe 0
                (v == v) shouldBe true
            }
        }

    @Test
    fun propertyCompareIsAntisymmetric() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                a.compareTo(b).coerceIn(-1, 1) shouldBe -(b.compareTo(a).coerceIn(-1, 1))
            }
        }

    @Test
    fun propertyCompareIsTransitive() =
        runBlocking {
            checkAll(versionArb, versionArb, versionArb) { a, b, c ->
                val sorted = listOf(a, b, c).sorted()
                (sorted[0] <= sorted[1]) shouldBe true
                (sorted[1] <= sorted[2]) shouldBe true
                (sorted[0] <= sorted[2]) shouldBe true
            }
        }

    @Test
    fun propertyEqualsConsistentWithCompareAndHash() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                (a == b) shouldBe (a.compareTo(b) == 0)
                if (a == b) a.hashCode() shouldBe b.hashCode()
            }
        }

    @Test
    fun propertyBuildMetadataNeverAffectsOrdering() =
        runBlocking {
            checkAll(versionArb, buildArb) { v, build ->
                val other = v.copy(buildMetadata = build)
                v.compareTo(other) shouldBe 0
                other.hashCode() shouldBe v.hashCode()
            }
        }

    @Test
    fun propertyStableOutranksItsPreReleases() =
        runBlocking {
            checkAll(stableVersionArb, preReleaseArb) { v, pre ->
                (v.copy(preRelease = pre) < v) shouldBe true
            }
        }

    @Test
    fun propertyCoreNumbersDominateOrdering() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                val core = compareValuesBy(a, b, { it.major }, { it.minor }, { it.patch })
                if (core != 0) a.compareTo(b).coerceIn(-1, 1) shouldBe core.coerceIn(-1, 1)
            }
        }

    @Test
    fun propertySortingIsMonotonic() =
        runBlocking {
            checkAll(Arb.list(versionArb, 0..12)) { list ->
                val sorted = list.sorted()
                sorted.zipWithNext().all { (x, y) -> x <= y } shouldBe true
                sorted.size shouldBe list.size
            }
        }

    @Test
    fun propertyCopyRoundTrip() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                val c = a.copy(b.major, b.minor, b.patch, b.preRelease, b.buildMetadata)
                c.toString() shouldBe b.toString()
                a.copy().toString() shouldBe a.toString()
            }
        }

    @Test
    fun propertyIsStableMatchesDefinition() =
        runBlocking {
            checkAll(versionArb) { v ->
                v.isStable shouldBe (v.major > 0 && v.preRelease == null)
                v.isPreRelease shouldBe (v.preRelease != null)
            }
        }

    @Test
    fun propertyDestructuringMatchesProperties() =
        runBlocking {
            checkAll(versionArb) { v ->
                val (a, b, c, d, e) = v
                a shouldBe v.major
                b shouldBe v.minor
                c shouldBe v.patch
                d shouldBe v.preRelease
                e shouldBe v.buildMetadata
            }
        }
}
