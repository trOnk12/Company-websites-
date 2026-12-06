package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.enum
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IncTests {
    // ---------- examples ----------

    @Test
    fun nextMajorExamples() {
        assertEquals("2.0.0", "1.2.3".toVersion().nextMajor().toString())
        assertEquals("2.0.0", "1.2.3-alpha+b".toVersion().nextMajor().toString())
        assertEquals("2.0.0-beta", "1.2.3".toVersion().nextMajor("beta").toString())
        assertEquals("1.0.0", "0.9.9".toVersion().nextMajor().toString())
    }

    @Test
    fun nextMinorExamples() {
        assertEquals("1.3.0", "1.2.3".toVersion().nextMinor().toString())
        assertEquals("1.3.0", "1.2.3-alpha+b".toVersion().nextMinor().toString())
        assertEquals("1.3.0-beta.1", "1.2.3".toVersion().nextMinor("beta.1").toString())
    }

    @Test
    fun nextPatchExamples() {
        assertEquals("1.2.4", "1.2.3".toVersion().nextPatch().toString())
        assertEquals("1.2.4-beta", "1.2.3".toVersion().nextPatch("beta").toString())
    }

    @Test
    fun nextPatchOfPreReleaseOnlyDropsPreRelease() {
        assertEquals("1.2.3", "1.2.3-alpha.1+b".toVersion().nextPatch().toString())
    }

    @Test
    fun nextPatchOfPreReleaseWithNewPreReleaseBumpsPatch() {
        assertEquals("1.2.4-beta", "1.2.3-alpha".toVersion().nextPatch("beta").toString())
    }

    @Test
    fun nextPreReleaseOfStable() {
        assertEquals("1.2.4-0", "1.2.3".toVersion().nextPreRelease().toString())
        assertEquals("1.2.4-alpha", "1.2.3".toVersion().nextPreRelease("alpha").toString())
    }

    @Test
    fun nextPreReleaseIncrementsLastNumber() {
        assertEquals("1.2.3-alpha.2", "1.2.3-alpha.1".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-1", "1.2.3-0".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-alpha.1.3", "1.2.3-alpha.1.2".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-1.b", "1.2.3-0.b".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-9.a.11", "1.2.3-9.a.10".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-10", "1.2.3-9".toVersion().nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseAppendsZeroWhenNoNumber() {
        assertEquals("1.2.3-alpha.0", "1.2.3-alpha".toVersion().nextPreRelease().toString())
        assertEquals("1.2.3-a.b.0", "1.2.3-a.b".toVersion().nextPreRelease().toString())
    }

    @Test
    fun nextPreReleaseWithMatchingIdentityIncrements() {
        assertEquals("1.2.3-alpha.2", "1.2.3-alpha.1".toVersion().nextPreRelease("alpha").toString())
        assertEquals("1.2.3-alpha.0", "1.2.3-alpha".toVersion().nextPreRelease("alpha").toString())
    }

    @Test
    fun nextPreReleaseWithDifferentIdentityReplaces() {
        assertEquals("1.2.3-beta", "1.2.3-alpha.5".toVersion().nextPreRelease("beta").toString())
    }

    @Test
    fun nextPreReleaseDropsBuildMetadata() {
        assertNull("1.2.3-alpha.1+b".toVersion().nextPreRelease().buildMetadata)
        assertNull("1.2.3+b".toVersion().nextPreRelease().buildMetadata)
    }

    @Test
    fun nextPreReleaseWithInvalidIdentifierThrows() {
        assertFailsWith<VersionFormatException> { "1.2.3".toVersion().nextPreRelease("a..b") }
        assertFailsWith<VersionFormatException> { "1.2.3".toVersion().nextMajor("01") }
        assertFailsWith<VersionFormatException> { "1.2.3".toVersion().nextMinor("a_b") }
        assertFailsWith<VersionFormatException> { "1.2.3".toVersion().nextPatch("a b") }
    }

    @Test
    fun incDispatchesToNextFunctions() {
        val v = "1.2.3-alpha.1+build".toVersion()
        assertEquals(v.nextMajor("x").toString(), v.inc(Inc.MAJOR, "x").toString())
        assertEquals(v.nextMinor("x").toString(), v.inc(Inc.MINOR, "x").toString())
        assertEquals(v.nextPatch("x").toString(), v.inc(Inc.PATCH, "x").toString())
        assertEquals(v.nextPreRelease("x").toString(), v.inc(Inc.PRE_RELEASE, "x").toString())
        assertEquals("2.0.0", v.inc(Inc.MAJOR).toString())
        assertEquals("1.3.0", v.inc(Inc.MINOR).toString())
        assertEquals("1.2.3", v.inc(Inc.PATCH).toString())
        assertEquals("1.2.3-alpha.2", v.inc(Inc.PRE_RELEASE).toString())
    }

    @Test
    fun incEnumHasFourEntries() {
        assertEquals(listOf("MAJOR", "MINOR", "PATCH", "PRE_RELEASE"), Inc.values().map { it.name })
        assertEquals(Inc.PATCH, Inc.valueOf("PATCH"))
    }

    @Test
    fun originalVersionIsUnchanged() {
        val v = "1.2.3-alpha.1+b".toVersion()
        Inc.values().forEach { v.inc(it, "z") }
        assertEquals("1.2.3-alpha.1+b", v.toString())
    }

    // ---------- withoutSuffixes ----------

    @Test
    fun withoutSuffixesRemovesPreReleaseAndBuild() {
        val v = "1.2.3-alpha.1+b".toVersion().withoutSuffixes()
        assertEquals("1.2.3", v.toString())
        assertNull(v.preRelease)
        assertNull(v.buildMetadata)
        assertFalse(v.isPreRelease)
        assertEquals("1.2.3", "1.2.3".toVersion().withoutSuffixes().toString())
    }

    // ---------- satisfies ----------

    @Test
    fun satisfiesSingle() {
        assertTrue("1.2.3".toVersion() satisfies ">=1.0.0".toConstraint())
        assertFalse("0.2.3".toVersion() satisfies ">=1.0.0".toConstraint())
        assertTrue("1.2.3".toVersion() satisfies "^1.0.0".toConstraint())
        assertFalse("2.0.0".toVersion() satisfies "^1.0.0".toConstraint())
    }

    @Test
    fun satisfiesAllAndAny() {
        val constraints = listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint())
        assertTrue("1.5.0".toVersion() satisfiesAll constraints)
        assertFalse("2.5.0".toVersion() satisfiesAll constraints)
        assertTrue("2.5.0".toVersion() satisfiesAny constraints)
        assertFalse("2.5.0".toVersion() satisfiesAny listOf("<1.0.0".toConstraint(), "<2.0.0".toConstraint()))
    }

    @Test
    fun satisfiesAllAndAnyOnEmptyCollections() {
        assertTrue("1.0.0".toVersion() satisfiesAll emptyList())
        assertFalse("1.0.0".toVersion() satisfiesAny emptyList())
    }

    // ---------- properties ----------

    @Test
    fun propertyNextMajor() =
        runBlocking {
            checkAll(versionArb) { v ->
                val n = v.nextMajor()
                n.major shouldBe v.major + 1
                n.minor shouldBe 0
                n.patch shouldBe 0
                n.preRelease shouldBe null
                n.buildMetadata shouldBe null
                (n > v) shouldBe true
            }
        }

    @Test
    fun propertyNextMinor() =
        runBlocking {
            checkAll(versionArb) { v ->
                val n = v.nextMinor()
                n.major shouldBe v.major
                n.minor shouldBe v.minor + 1
                n.patch shouldBe 0
                n.preRelease shouldBe null
                (n > v) shouldBe true
            }
        }

    @Test
    fun propertyNextPatch() =
        runBlocking {
            checkAll(versionArb) { v ->
                val n = v.nextPatch()
                n.major shouldBe v.major
                n.minor shouldBe v.minor
                n.patch shouldBe (if (v.isPreRelease) v.patch else v.patch + 1)
                n.preRelease shouldBe null
                (n > v) shouldBe true
            }
        }

    @Test
    fun propertyNextWithPreReleaseProducesPreRelease() =
        runBlocking {
            checkAll(versionArb, preReleaseArb) { v, pre ->
                for (n in listOf(v.nextMajor(pre), v.nextMinor(pre), v.nextPatch(pre))) {
                    n.preRelease shouldBe pre
                    n.isPreRelease shouldBe true
                    (n > v) shouldBe true
                }
                v.nextMajor(pre).patch shouldBe 0
                v.nextPatch(pre).patch shouldBe v.patch + 1
            }
        }

    @Test
    fun propertyNextPreReleaseIsAlwaysGreaterAndPreRelease() =
        runBlocking {
            checkAll(versionArb, Arb.enum<Inc>()) { v, by ->
                val n = v.inc(by)
                (n > v) shouldBe true
                n.buildMetadata shouldBe null
            }
        }

    @Test
    fun propertyNextPreReleaseKeepsCoreOfPreRelease() =
        runBlocking {
            checkAll(versionArb) { v ->
                val n = v.nextPreRelease()
                n.isPreRelease shouldBe true
                (n > v) shouldBe true
                n.major shouldBe v.major
                n.minor shouldBe v.minor
                n.patch shouldBe (if (v.isPreRelease) v.patch else v.patch + 1)
            }
        }

    @Test
    fun propertyNextPreReleaseWithSameIdentityKeepsIdentity() =
        runBlocking {
            checkAll(stableVersionArb, preReleasePartArb) { v, part ->
                val first = v.nextPreRelease(part)
                first.preRelease shouldBe part
                val second = first.nextPreRelease(part)
                second.preRelease!!.startsWith(part) shouldBe true
                (second > first) shouldBe true
            }
        }

    @Test
    fun propertyRepeatedPreReleaseIncrementsAreStrictlyIncreasing() =
        runBlocking {
            checkAll(versionArb) { v ->
                var cur = v
                repeat(4) {
                    val next = cur.nextPreRelease()
                    (next > cur) shouldBe true
                    cur = next
                }
            }
        }

    @Test
    fun propertyIncMatchesNextFunctions() =
        runBlocking {
            checkAll(versionArb, preReleaseArb) { v, pre ->
                v.inc(Inc.MAJOR, pre).toString() shouldBe v.nextMajor(pre).toString()
                v.inc(Inc.MINOR, pre).toString() shouldBe v.nextMinor(pre).toString()
                v.inc(Inc.PATCH, pre).toString() shouldBe v.nextPatch(pre).toString()
                v.inc(Inc.PRE_RELEASE, pre).toString() shouldBe v.nextPreRelease(pre).toString()
            }
        }

    @Test
    fun propertyWithoutSuffixes() =
        runBlocking {
            checkAll(versionArb) { v ->
                val w = v.withoutSuffixes()
                w.major shouldBe v.major
                w.minor shouldBe v.minor
                w.patch shouldBe v.patch
                w.preRelease shouldBe null
                w.buildMetadata shouldBe null
                w.withoutSuffixes().toString() shouldBe w.toString()
                (w >= v) shouldBe true
            }
        }

    @Test
    fun propertySatisfiesExactConstraintMatchesEquality() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                val c = ("=" + b.withoutSuffixes().toString() + (b.preRelease?.let { "-$it" } ?: "")).toConstraint()
                (a satisfies c) shouldBe (a == b)
            }
        }

    @Test
    fun propertySatisfiesAllAnyAgreeWithSingles() =
        runBlocking {
            checkAll(versionArb, versionArb, versionArb) { v, x, y ->
                val cs = listOf(">=${x.withoutSuffixes()}".toConstraint(), "<${y.withoutSuffixes()}".toConstraint())
                (v satisfiesAll cs) shouldBe cs.all { v satisfies it }
                (v satisfiesAny cs) shouldBe cs.any { v satisfies it }
            }
        }
}
