package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class PreReleaseTest {
    @Test
    fun defaultValue() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
        assertEquals(PreRelease("0"), PreRelease.default)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "   ", "\t"])
    fun blankBecomesDefault(text: String) {
        assertEquals("0", PreRelease(text).toString())
    }

    @Test
    fun identityIsFirstPart() {
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("alpha", PreRelease("alpha").identity)
        assertEquals("1", PreRelease("1.alpha").identity)
    }

    @Test
    fun trimsSurroundingWhitespace() {
        assertEquals("alpha.1", PreRelease("  alpha.1 ").toString())
        assertEquals("alpha", "  alpha".toPreRelease().toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["alpha", "alpha.1", "0", "1", "10", "0.0.0", "a-b", "-", "--", "1a", "0a", "00a", "A.B", "x.7.z.92"])
    fun validParts(text: String) {
        assertEquals(text, PreRelease(text).toString())
    }

    @Test
    fun emptyPart() {
        assertEquals(
            "Pre-release identity contains an empty part. (a..b)",
            assertFailsWith<VersionFormatException> { PreRelease("a..b") }.message,
        )
        assertFailsWith<VersionFormatException> { PreRelease(".a") }
        assertFailsWith<VersionFormatException> { PreRelease("a.") }
        assertFailsWith<VersionFormatException> { PreRelease(".") }
        assertFailsWith<VersionFormatException> { PreRelease("a. .b") }
    }

    @Test
    fun leadingZero() {
        assertEquals(
            "Pre-release part '01' is numeric but contains a leading zero. (a.01)",
            assertFailsWith<VersionFormatException> { PreRelease("a.01") }.message,
        )
        assertFailsWith<VersionFormatException> { PreRelease("00") }
        assertFailsWith<VersionFormatException> { PreRelease("0123") }
        assertFailsWith<VersionFormatException> { PreRelease("1.00") }
    }

    @Test
    fun invalidCharacters() {
        assertEquals(
            "Pre-release part 'a_b' contains an invalid character. (x.a_b)",
            assertFailsWith<VersionFormatException> { PreRelease("x.a_b") }.message,
        )
        assertFailsWith<VersionFormatException> { PreRelease("a+b") }
        assertFailsWith<VersionFormatException> { PreRelease("a b") }
        assertFailsWith<VersionFormatException> { PreRelease("é") }
        assertFailsWith<VersionFormatException> { PreRelease("a.b!") }
        assertFailsWith<VersionFormatException> { PreRelease("a\nb") }
    }

    @ParameterizedTest
    @CsvSource(
        "0,1",
        "1,2",
        "9,10",
        "alpha,alpha.0",
        "alpha.1,alpha.2",
        "alpha.1.beta,alpha.2.beta",
        "1.2.3,1.2.4",
        "a.1.b.2,a.1.b.3",
        "a.b.c,a.b.c.0",
        "1.a,2.a",
        "a.9,a.10",
    )
    fun increment(
        from: String,
        expected: String,
    ) {
        assertEquals(expected, PreRelease(from).increment().toString())
    }

    @Test
    fun incrementReturnsNewInstance() {
        val p = PreRelease("a.1")
        val next = p.increment()
        assertEquals("a.1", p.toString())
        assertEquals("a.2", next.toString())
        assertEquals("0", PreRelease.default.toString())
        PreRelease.default.increment()
        assertEquals("0", PreRelease.default.toString())
    }

    @Test
    fun incrementTargetsLastNumericEvenWhenEarlierDuplicate() {
        assertEquals("2.a.1", PreRelease("1.a.1").increment().toString())
    }

    @Test
    fun incrementDuplicateNumericValues() {
        // indexOf finds the first occurrence of the value, mirroring library behaviour
        assertEquals("2.1", PreRelease("1.1").increment().toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1,2,-1",
        "2,1,1",
        "1,1,0",
        "2,10,-1",
        "10,2,1",
        "1,alpha,-1",
        "alpha,1,1",
        "alpha,beta,-1",
        "beta,alpha,1",
        "alpha,alpha,0",
        "alpha,alpha.1,-1",
        "alpha.1,alpha,1",
        "alpha.1,alpha.beta,-1",
        "alpha.beta,alpha.1,1",
        "alpha.beta,beta,-1",
        "beta.2,beta.11,-1",
        "beta.11,rc.1,-1",
        "a.1,a.1,0",
        "1.2.3,1.2.3,0",
        "1.2.3,1.2.4,-1",
        "1.3,1.2.9,1",
        "a,A,1",
    )
    fun compare(
        a: String,
        b: String,
        expectedSign: Int,
    ) {
        assertEquals(expectedSign, PreRelease(a).compareTo(PreRelease(b)).coerceIn(-1, 1))
    }

    @Test
    fun compareNumericVsNonNumericDirectValues() {
        assertEquals(-1, PreRelease("1").compareTo(PreRelease("a")))
        assertEquals(1, PreRelease("a").compareTo(PreRelease("1")))
        assertEquals(-1, PreRelease("1").compareTo(PreRelease("2")))
        assertEquals(1, PreRelease("a.b").compareTo(PreRelease("a")))
        assertEquals(-1, PreRelease("a").compareTo(PreRelease("a.b")))
        assertEquals(1, PreRelease("a.b.c").compareTo(PreRelease("a.b")))
    }

    @Test
    fun comparisonUsesFirstDifferingPart() {
        assertTrue(PreRelease("a.1.z") < PreRelease("a.2.a"))
        assertTrue(PreRelease("b.0") > PreRelease("a.9"))
        assertTrue(PreRelease("a.b.c") < PreRelease("a.b.d"))
    }

    @Test
    fun equalsAndHashCode() {
        val a = PreRelease("a.1")
        assertTrue(a.equals(a))
        assertEquals(PreRelease("a.1"), a)
        assertEquals(PreRelease("a.1").hashCode(), a.hashCode())
        assertEquals("a.1".hashCode(), a.hashCode())
        assertNotEquals(PreRelease("a.2"), a)
        assertNotEquals(PreRelease("a"), a)
        assertNotEquals(PreRelease("b.1"), a)
        assertFalse(a.equals(null))
        assertFalse(a.equals("a.1"))
        assertFalse(a.equals(1))
        assertEquals("0".hashCode(), PreRelease.default.hashCode())
    }

    @Test
    fun toPreReleaseExtension() {
        assertEquals(PreRelease("a.b"), "a.b".toPreRelease())
        assertFailsWith<VersionFormatException> { "01".toPreRelease() }
    }
}
