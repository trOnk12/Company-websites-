package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTests {
    @Test
    fun defaultIsZero() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun identityIsFirstPart() {
        assertEquals("alpha", "alpha.1.2".toPreRelease().identity)
        assertEquals("rc", "rc".toPreRelease().identity)
        assertEquals("7", "7.a".toPreRelease().identity)
    }

    @Test
    fun toStringRoundTrips() {
        listOf("alpha", "alpha.1", "0", "a-b.c", "1.2.3", "x.0.y").forEach {
            assertEquals(it, it.toPreRelease().toString())
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["01", "a.01", "00", "a..b", ".a", "a.", "a_b", "a b", "a+b", "é", "a.b.00"])
    fun invalidPartsAreRejected(input: String) {
        assertFailsWith<VersionFormatException> { input.toPreRelease() }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "1", "10", "a", "-", "--", "0a", "a0", "a-0", "00a", "1.0", "0.0.0", "alpha.beta.1"])
    fun validPartsAreAccepted(input: String) {
        assertEquals(input, input.toPreRelease().toString())
    }

    @Test
    fun numericIdentifiersCompareNumerically() {
        assertTrue("2".toPreRelease() < "10".toPreRelease())
        assertTrue("alpha.2".toPreRelease() < "alpha.10".toPreRelease())
        assertTrue("0".toPreRelease() < "1".toPreRelease())
    }

    @Test
    fun alphanumericIdentifiersCompareLexically() {
        assertTrue("alpha".toPreRelease() < "beta".toPreRelease())
        assertTrue("a2".toPreRelease() > "a10".toPreRelease())
        assertTrue("B".toPreRelease() < "a".toPreRelease())
        assertTrue("alpha-1".toPreRelease() < "alpha-2".toPreRelease())
    }

    @Test
    fun numericIdentifiersHaveLowerPrecedenceThanAlphanumeric() {
        assertTrue("999999".toPreRelease() < "a".toPreRelease())
        assertTrue("1.1".toPreRelease() < "1.a".toPreRelease())
        assertTrue("a".toPreRelease() > "1".toPreRelease())
    }

    @Test
    fun largerSetOfFieldsHasHigherPrecedenceIfPrefixEqual() {
        assertTrue("alpha".toPreRelease() < "alpha.1".toPreRelease())
        assertTrue("alpha.1".toPreRelease() < "alpha.1.0".toPreRelease())
        assertTrue("alpha.2".toPreRelease() > "alpha.1.0".toPreRelease())
    }

    @Test
    fun equalityAndHashCode() {
        assertEquals("alpha.1".toPreRelease(), "alpha.1".toPreRelease())
        assertEquals("alpha.1".toPreRelease().hashCode(), "alpha.1".toPreRelease().hashCode())
        assertNotEquals("alpha.1".toPreRelease(), "alpha.2".toPreRelease())
        assertNotEquals("alpha".toPreRelease(), "alpha.0".toPreRelease())
        assertFalse("alpha".toPreRelease().equals(null))
        assertFalse("alpha".toPreRelease().equals("alpha"))
        assertEquals(0, "a.1".toPreRelease().compareTo("a.1".toPreRelease()))
    }

    @Test
    fun incrementBumpsLastNumericPart() {
        assertEquals("1", "0".toPreRelease().increment().toString())
        assertEquals("alpha.2", "alpha.1".toPreRelease().increment().toString())
        assertEquals("alpha.10", "alpha.9".toPreRelease().increment().toString())
        assertEquals("alpha.1.3", "alpha.1.2".toPreRelease().increment().toString())
    }

    @Test
    fun incrementAppendsZeroWhenNoNumericPart() {
        assertEquals("alpha.0", "alpha".toPreRelease().increment().toString())
        assertEquals("a.b.0", "a.b".toPreRelease().increment().toString())
        assertEquals("0a.0", "0a".toPreRelease().increment().toString())
    }

    @Test
    fun incrementReturnsNewInstanceAndKeepsOriginal() {
        val p = "alpha.1".toPreRelease()
        val n = p.increment()
        assertEquals("alpha.1", p.toString())
        assertEquals("alpha.2", n.toString())
        assertTrue(n > p)
    }

    @Test
    fun incrementKeepsIdentity() {
        assertEquals("alpha", "alpha.5".toPreRelease().increment().identity)
    }

    @Test
    fun incrementedIsAlwaysGreater() {
        listOf("0", "alpha", "alpha.1", "a.b.c", "1.2.3", "x.9").forEach {
            val p = it.toPreRelease()
            assertTrue(p.increment() > p, it)
        }
    }
}

class PatternTests {
    private val strict = Patterns.VERSION_REGEX.toRegex()
    private val loose = Patterns.LOOSE_VERSION_REGEX.toRegex()
    private val onlyNumber = Patterns.ONLY_NUMBER_REGEX.toRegex()
    private val alnumHyphen = Patterns.ONLY_ALPHANUMERIC_OR_HYPHEN_REGEX.toRegex()

    @Test
    fun strictRegexCapturesGroups() {
        val m = strict.matchEntire("1.22.333-alpha.1+build.5")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("22", m.groupValues[2])
        assertEquals("333", m.groupValues[3])
        assertEquals("alpha.1", m.groupValues[4])
        assertEquals("build.5", m.groupValues[5])
    }

    @Test
    fun strictRegexLeavesOptionalGroupsEmpty() {
        val m = strict.matchEntire("1.2.3")!!
        assertEquals(null, m.groups[4])
        assertEquals(null, m.groups[5])
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "v1.2.3", "01.2.3", "1.2.3-01", "1.2.3+", "1.2.3-", "1.2.3\n", "x.y.z"])
    fun strictRegexRejects(input: String) {
        assertFalse(strict.matches(input), input)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1", "1.2", "1.2.3", "v1", "v1.2", "v1.2.3", "v1-rc.1", "1.2-rc.1+b", "v1.2.3-rc.1+b"])
    fun looseRegexAccepts(input: String) {
        assertTrue(loose.matches(input), input)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "v", "1.", "1.2.", "1.2.3.4", "vv1", "01", "1.02", "1.2.3-01", "1.2.3-", "a", "1..2"])
    fun looseRegexRejects(input: String) {
        assertFalse(loose.matches(input), input)
    }

    @Test
    fun looseRegexCapturesPartialVersion() {
        val m = loose.matchEntire("v1.2-rc")!!
        assertEquals("1", m.groupValues[1])
        assertEquals("2", m.groupValues[2])
        assertEquals("", m.groupValues[3])
        assertEquals("rc", m.groupValues[4])
    }

    @Test
    fun onlyNumberRegex() {
        assertTrue(onlyNumber.matches("0"))
        assertTrue(onlyNumber.matches("0123"))
        assertTrue(onlyNumber.matches("9876543210"))
        assertFalse(onlyNumber.matches(""))
        assertFalse(onlyNumber.matches("1a"))
        assertFalse(onlyNumber.matches("-1"))
        assertFalse(onlyNumber.matches("1.0"))
    }

    @Test
    fun onlyAlphanumericOrHyphenRegex() {
        assertTrue(alnumHyphen.matches("abc-XYZ-019"))
        assertTrue(alnumHyphen.matches("-"))
        assertFalse(alnumHyphen.matches(""))
        assertFalse(alnumHyphen.matches("a.b"))
        assertFalse(alnumHyphen.matches("a_b"))
        assertFalse(alnumHyphen.matches("a b"))
        assertFalse(alnumHyphen.matches("é"))
    }
}
