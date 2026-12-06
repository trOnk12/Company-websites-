package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    @Test
    fun constructorDefaults() {
        val v = Version()
        assertEquals(0, v.major); assertEquals(0, v.minor); assertEquals(0, v.patch)
        assertNull(v.preRelease); assertNull(v.buildMetadata)
        assertEquals(Version.min, v)
        assertEquals("0.0.0", v.toString())
    }

    @Test
    fun constructorWithAllParts() {
        val v = Version(1, 2, 3, "alpha.1", "b5")
        assertEquals("1.2.3-alpha.1+b5", v.toString())
        assertEquals("alpha.1", v.preRelease)
        assertEquals("b5", v.buildMetadata)
        assertTrue(v.isPreRelease)
        assertFalse(v.isStable)
    }

    @Test
    fun negativeNumbersAreRejected() {
        val e1 = assertFailsWith<VersionFormatException> { Version(-1, 0, 0) }
        assertEquals("The major number must be >= 0.", e1.message)
        val e2 = assertFailsWith<VersionFormatException> { Version(0, -1, 0) }
        assertEquals("The minor number must be >= 0.", e2.message)
        val e3 = assertFailsWith<VersionFormatException> { Version(0, 0, -1) }
        assertEquals("The patch number must be >= 0.", e3.message)
    }

    @Test
    fun stableAndPreReleaseFlags() {
        assertTrue(Version(1, 0, 0).isStable)
        assertFalse(Version(1, 0, 0).isPreRelease)
        assertFalse(Version(0, 1, 0).isStable)
        assertFalse(Version(1, 0, 0, "rc").isStable)
        assertTrue(Version(1, 0, 0, "rc").isPreRelease)
    }

    @Test
    fun copyKeepsAndOverrides() {
        val v = Version(1, 2, 3, "rc.1", "x")
        val same = v.copy()
        assertEquals("1.2.3-rc.1+x", same.toString())
        assertEquals("2.2.3-rc.1+x", v.copy(major = 2).toString())
        assertEquals("1.3.3-rc.1+x", v.copy(minor = 3).toString())
        assertEquals("1.2.4-rc.1+x", v.copy(patch = 4).toString())
        assertEquals("1.2.3-beta+x", v.copy(preRelease = "beta").toString())
        assertEquals("1.2.3-rc.1+y", v.copy(buildMetadata = "y").toString())
        assertEquals("1.2.3", v.copy(preRelease = null, buildMetadata = null).toString())
    }

    @Test
    fun destructuring() {
        val (a, b, c, d, e) = Version(1, 2, 3, "pre", "bld")
        assertEquals(1, a); assertEquals(2, b); assertEquals(3, c)
        assertEquals("pre", d); assertEquals("bld", e)
    }

    @Test
    fun parseStrictValid() {
        assertEquals("1.2.3", Version.parse("1.2.3").toString())
        assertEquals("1.2.3-alpha.1+build.5", "1.2.3-alpha.1+build.5".toVersion().toString())
        assertEquals("0.0.0+meta", "0.0.0+meta".toVersion().toString())
        assertEquals("1.0.0-x-y.0A", "1.0.0-x-y.0A".toVersion().toString())
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "", "1", "1.2", "v1.2.3", "1.2.3.4", "01.2.3", "1.02.3", "1.2.03", "1.2.3-", "1.2.3+",
            "1.2.3-01", "1.2.3-a..b", "1.2.3-a_b", "a.b.c", "1.2.3 ", " 1.2.3", "1.2.3-+x", "-1.2.3",
        ],
    )
    fun parseStrictInvalid(s: String) {
        assertFailsWith<VersionFormatException> { s.toVersion() }
        assertNull(s.toVersionOrNull())
    }

    @Test
    fun parseStrictErrorMessage() {
        val e = assertFailsWith<VersionFormatException> { Version.parse("nope") }
        assertEquals("Invalid version: nope", e.message)
    }

    @Test
    fun parseNumberOverflowIsInvalid() {
        assertFailsWith<VersionFormatException> { "99999999999.0.0".toVersion() }
        assertFailsWith<VersionFormatException> { "99999999999".toVersion(strict = false) }
        assertNull("1.99999999999.0".toVersionOrNull())
    }

    @ParameterizedTest
    @CsvSource(
        "1, 1.0.0",
        "1.2, 1.2.0",
        "1.2.3, 1.2.3",
        "v1, 1.0.0",
        "v1.2, 1.2.0",
        "v1.2.3, 1.2.3",
        "1-alpha, 1.0.0-alpha",
        "1.2-alpha+b, 1.2.0-alpha+b",
        "v1.2.3-rc.1+meta, 1.2.3-rc.1+meta",
        "1+meta, 1.0.0+meta",
    )
    fun parseLoose(input: String, expected: String) {
        assertEquals(expected, input.toVersion(strict = false).toString())
        assertEquals(expected, input.toVersionOrNull(strict = false).toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "x", "1.x", "1.2.3.4", "vv1", "1.2.3-", "01"])
    fun parseLooseInvalid(s: String) {
        assertFailsWith<VersionFormatException> { s.toVersion(strict = false) }
        assertNull(s.toVersionOrNull(strict = false))
    }

    @Test
    fun invalidPreReleaseInVersionString() {
        assertNull("1.2.3-01".toVersionOrNull())
    }

    @Test
    fun invalidPreReleaseInConstructor() {
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a..b") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "01") }
        assertFailsWith<VersionFormatException> { Version(1, 0, 0, "a_b") }
    }

    @Test
    fun blankPreReleaseDefaultsToZero() {
        assertEquals("1.0.0-0", Version(1, 0, 0, "").toString())
        assertEquals("1.0.0-0", Version(1, 0, 0, "   ").toString())
    }

    @Test
    fun preReleaseIsTrimmed() {
        assertEquals("1.0.0-alpha.1", Version(1, 0, 0, " alpha.1 ").toString())
    }

    @Test
    fun comparisonByNumbers() {
        assertTrue(Version(2) > Version(1))
        assertTrue(Version(1) < Version(2))
        assertTrue(Version(1, 2) > Version(1, 1))
        assertTrue(Version(1, 1) < Version(1, 2))
        assertTrue(Version(1, 1, 2) > Version(1, 1, 1))
        assertTrue(Version(1, 1, 1) < Version(1, 1, 2))
        assertTrue(Version(1, 9, 9) < Version(2, 0, 0))
        assertTrue(Version(1, 0, 9) < Version(1, 1, 0))
        assertEquals(0, Version(1, 2, 3).compareTo(Version(1, 2, 3)))
    }

    @Test
    fun comparisonWithPreRelease() {
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 0))
        assertTrue(Version(1, 0, 0) > Version(1, 0, 0, "alpha"))
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 0, "beta"))
        assertTrue(Version(1, 0, 0, "alpha") < Version(1, 0, 0, "alpha.1"))
        assertEquals(0, Version(1, 0, 0, "a").compareTo(Version(1, 0, 0, "a")))
    }

    @Test
    fun semverSpecOrdering() {
        val ordered =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta",
                "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        assertEquals(ordered, ordered.shuffled(kotlin.random.Random(7)).sorted())
        for (i in 0 until ordered.size - 1) assertTrue(ordered[i] < ordered[i + 1])
    }

    @Test
    fun buildMetadataIgnoredInComparisonAndEquality() {
        val a = "1.0.0+a".toVersion()
        val b = "1.0.0+b".toVersion()
        assertEquals(0, a.compareTo(b))
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun equalsAndHashCode() {
        val v = Version(1, 2, 3, "rc.1")
        assertEquals(v, v)
        assertEquals(v, Version(1, 2, 3, "rc.1"))
        assertEquals(v.hashCode(), Version(1, 2, 3, "rc.1").hashCode())
        assertNotEquals(v, Version(1, 2, 3))
        assertNotEquals(v, Version(1, 2, 4, "rc.1"))
        assertFalse(v.equals(null))
        assertFalse(v.equals("1.2.3-rc.1"))
        assertEquals(Version(1, 2, 3).hashCode(), Version(1, 2, 3).hashCode())
        assertNotEquals(Version(1, 2, 3).hashCode(), Version(3, 2, 1).hashCode())
        assertEquals(1, setOf(Version(1), Version(1, 0, 0), Version(1, 0, 0, null, "m")).size)
    }

    @Test
    fun nextMajor() {
        assertEquals("2.0.0", Version(1, 2, 3).nextMajor().toString())
        assertEquals("2.0.0", Version(1, 2, 3, "rc", "b").nextMajor().toString())
        assertEquals("2.0.0-alpha", Version(1, 2, 3).nextMajor("alpha").toString())
        assertFailsWith<VersionFormatException> { Version(1).nextMajor("a..b") }
    }

    @Test
    fun nextMinor() {
        assertEquals("1.3.0", Version(1, 2, 3).nextMinor().toString())
        assertEquals("1.3.0", Version(1, 2, 3, "rc").nextMinor().toString())
        assertEquals("1.3.0-beta", Version(1, 2, 3).nextMinor("beta").toString())
    }

    @Test
    fun nextPatch() {
        assertEquals("1.2.4", Version(1, 2, 3).nextPatch().toString())
        assertEquals("1.2.3", Version(1, 2, 3, "rc.1", "m").nextPatch().toString())
        assertEquals("1.2.4-beta", Version(1, 2, 3).nextPatch("beta").toString())
        assertEquals("1.2.4-beta", Version(1, 2, 3, "rc").nextPatch("beta").toString())
    }

    @Test
    fun nextPreRelease() {
        assertEquals("1.2.4-0", Version(1, 2, 3).nextPreRelease().toString())
        assertEquals("1.2.4-beta", Version(1, 2, 3).nextPreRelease("beta").toString())
        assertEquals("1.2.3-2", Version(1, 2, 3, "1").nextPreRelease().toString())
        assertEquals("1.2.3-rc.2", Version(1, 2, 3, "rc.1").nextPreRelease().toString())
        assertEquals("1.2.3-rc.2", Version(1, 2, 3, "rc.1").nextPreRelease("rc").toString())
        assertEquals("1.2.3-beta", Version(1, 2, 3, "rc.1").nextPreRelease("beta").toString())
        assertEquals("1.2.3-alpha.0", Version(1, 2, 3, "alpha").nextPreRelease().toString())
        assertEquals("1.2.3-alpha.0", Version(1, 2, 3, "alpha").nextPreRelease("alpha").toString())
        assertEquals("1.2.3-a.3.b", Version(1, 2, 3, "a.2.b").nextPreRelease().toString())
        assertEquals("1.2.3-1.b.3", Version(1, 2, 3, "1.b.2").nextPreRelease().toString())
    }

    @Test
    fun incDispatch() {
        val v = Version(1, 2, 3, "rc.1")
        assertEquals(v.nextMajor(), v.inc(Inc.MAJOR))
        assertEquals(v.nextMinor(), v.inc(Inc.MINOR))
        assertEquals(v.nextPatch(), v.inc(Inc.PATCH))
        assertEquals(v.nextPreRelease(), v.inc(Inc.PRE_RELEASE))
        assertEquals("2.0.0-x", v.inc(Inc.MAJOR, "x").toString())
        assertEquals("1.3.0-x", v.inc(Inc.MINOR, "x").toString())
        assertEquals("1.2.4-x", v.inc(Inc.PATCH, "x").toString())
        assertEquals("1.2.3-x", v.inc(Inc.PRE_RELEASE, "x").toString())
        assertEquals(4, Inc.values().size)
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
    }

    @Test
    fun originalIsUnchangedByIncrement() {
        val v = Version(1, 2, 3, "rc.1")
        v.inc(Inc.MAJOR); v.nextPreRelease()
        assertEquals("1.2.3-rc.1", v.toString())
    }

    @Test
    fun withoutSuffixes() {
        assertEquals("1.2.3", Version(1, 2, 3, "rc", "b").withoutSuffixes().toString())
        assertEquals("1.2.3", Version(1, 2, 3).withoutSuffixes().toString())
    }

    @Test
    fun satisfiesExtensions() {
        val v = "1.5.0".toVersion()
        val yes = ">=1.0.0".toConstraint()
        val no = "<1.0.0".toConstraint()
        assertTrue(v satisfies yes)
        assertFalse(v satisfies no)
        assertTrue(v satisfiesAll listOf(yes, "<2.0.0".toConstraint()))
        assertFalse(v satisfiesAll listOf(yes, no))
        assertTrue(v satisfiesAll emptyList())
        assertTrue(v satisfiesAny listOf(no, yes))
        assertFalse(v satisfiesAny listOf(no, "<1.1.0".toConstraint()))
        assertFalse(v satisfiesAny emptyList())
    }

    @Test
    fun versionFormatExceptionMessage() {
        assertEquals("msg", VersionFormatException("msg").message)
    }
}

class PreReleaseTest {
    @Test
    fun parsingAndToString() {
        assertEquals("a.1.b-c", PreRelease("a.1.b-c").toString())
        assertEquals("a", PreRelease("a").identity)
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease("").toString())
        assertEquals("x.y", "x.y".toPreRelease().toString())
        assertEquals("0", PreRelease("0").toString())
    }

    @Test
    fun validationErrors() {
        assertEquals(
            "Pre-release identity contains an empty part. (a..b)",
            assertFailsWith<VersionFormatException> { PreRelease("a..b") }.message,
        )
        assertEquals(
            "Pre-release part '01' is numeric but contains a leading zero. (a.01)",
            assertFailsWith<VersionFormatException> { PreRelease("a.01") }.message,
        )
        assertEquals(
            "Pre-release part 'a$' contains an invalid character. (a$)",
            assertFailsWith<VersionFormatException> { PreRelease("a$") }.message,
        )
        assertFailsWith<VersionFormatException> { PreRelease("a.") }
        assertFailsWith<VersionFormatException> { PreRelease(".a") }
    }

    @Test
    fun leadingZeroInAlphanumericIsAllowed() {
        assertEquals("0a", PreRelease("0a").toString())
        assertEquals("00a", PreRelease("00a").toString())
    }

    @Test
    fun incrementing() {
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("a.0", PreRelease("a").increment().toString())
        assertEquals("a.10", PreRelease("a.9").increment().toString())
        assertEquals("1.a.3", PreRelease("1.a.2").increment().toString())
        assertEquals("1.3", PreRelease("1.2").increment().toString())
        // Characterization: indexOf finds the first equal part, so duplicates bump the earlier one.
        assertEquals("2.1", PreRelease("1.1").increment().toString())
    }

    @Test
    fun comparing() {
        assertTrue(PreRelease("1") < PreRelease("2"))
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("1") < PreRelease("a"))
        assertTrue(PreRelease("a") > PreRelease("1"))
        assertTrue(PreRelease("a") < PreRelease("b"))
        assertTrue(PreRelease("b") > PreRelease("a"))
        assertTrue(PreRelease("a") < PreRelease("a.1"))
        assertTrue(PreRelease("a.1") > PreRelease("a"))
        assertTrue(PreRelease("a.1") < PreRelease("a.2"))
        assertTrue(PreRelease("A") < PreRelease("a"))
        assertEquals(0, PreRelease("a.1").compareTo(PreRelease("a.1")))
    }

    @Test
    fun equalsAndHash() {
        val p = PreRelease("a.1")
        assertEquals(p, PreRelease("a.1"))
        assertEquals(p.hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(p, PreRelease("a.2"))
        assertFalse(p.equals(null))
        assertFalse(p.equals("a.1"))
    }
}

class PatternsTest {
    private val strict = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()

    @Test
    fun strictGroups() {
        val m = strict.matchEntire("1.2.3-rc.1+b.2")!!
        assertEquals(listOf("1.2.3-rc.1+b.2", "1", "2", "3", "rc.1", "b.2"), m.groupValues)
        assertNull(strict.matchEntire("1.2"))
    }

    @Test
    fun looseGroups() {
        val m = loose.matchEntire("v1.2-rc")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc", m.groupValues[4])
        assertNull(loose.matchEntire("vv1"))
    }

    @Test
    fun smallPatterns() {
        assertTrue("123".matches(Patterns.ONLY_NUMBER_REGEX.toRegex()))
        assertFalse("12a".matches(Patterns.ONLY_NUMBER_REGEX.toRegex()))
        assertTrue("a-1".matches(Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()))
        assertFalse("a_1".matches(Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()))
    }

    @Test
    fun conditionPatternsCompile() {
        assertTrue(Regex(Patterns.OPERATOR_CONDITION_REGEX).containsMatchIn(">=1.2.x"))
        assertTrue(Regex(Patterns.HYPHEN_CONDITION_REGEX).matches("1.2.* - 2.0.0"))
        assertTrue(Regex(Patterns.MAVEN_RANGE_REGEX).matches("[1.2.3,2.0.0)"))
        assertTrue(Regex(Patterns.MAVEN_VERSION_REGEX).matches("1.2.3-a+b"))
    }
}
