package io.github.z4kn4fein.semver

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VersionComparisonTest {
    @Test
    fun specPrecedenceChainIsStrictlyIncreasing() {
        val chain =
            listOf(
                "1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta", "1.0.0-beta.2",
                "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0",
            ).map { it.toVersion() }
        for (i in chain.indices) {
            for (j in chain.indices) {
                val expected = i.compareTo(j)
                assertEquals(expected, chain[i].compareTo(chain[j]).coerceIn(-1, 1), "${chain[i]} vs ${chain[j]}")
            }
        }
    }

    @Test
    fun specNumericOrdering() {
        val chain = listOf("1.0.0", "2.0.0", "2.1.0", "2.1.1").map { it.toVersion() }
        assertEquals(chain, chain.shuffled().sorted())
    }

    @Test
    fun majorMinorPatchComparedNumericallyNotLexically() {
        assertTrue("1.10.0".toVersion() > "1.9.0".toVersion())
        assertTrue("1.0.10".toVersion() > "1.0.9".toVersion())
        assertTrue("10.0.0".toVersion() > "9.0.0".toVersion())
    }

    @Test
    fun majorDominatesMinorDominatesPatch() {
        assertTrue("2.0.0".toVersion() > "1.99.99".toVersion())
        assertTrue("1.2.0".toVersion() > "1.1.99".toVersion())
        assertTrue("1.1.1".toVersion() > "1.1.0".toVersion())
    }

    @Test
    fun preReleaseIsLowerThanReleaseOfSameCore() {
        assertTrue("1.0.0-rc.1".toVersion() < "1.0.0".toVersion())
        assertTrue("1.0.0".toVersion() > "1.0.0-zzz".toVersion())
    }

    @Test
    fun preReleaseOfHigherCoreStillHigher() {
        assertTrue("1.0.1-alpha".toVersion() > "1.0.0".toVersion())
        assertTrue("2.0.0-alpha".toVersion() > "1.9.9".toVersion())
    }

    @Test
    fun numericIdentifiersCompareNumerically() {
        assertTrue("1.0.0-2".toVersion() < "1.0.0-11".toVersion())
        assertTrue("1.0.0-beta.2".toVersion() < "1.0.0-beta.11".toVersion())
    }

    @Test
    fun numericIdentifiersLowerThanAlphanumeric() {
        assertTrue("1.0.0-1".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-99999".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-a".toVersion() > "1.0.0-1".toVersion())
    }

    @Test
    fun alphanumericComparedAsciiOrder() {
        assertTrue("1.0.0-Z".toVersion() < "1.0.0-a".toVersion())
        assertTrue("1.0.0-alpha".toVersion() < "1.0.0-beta".toVersion())
        assertTrue("1.0.0-a".toVersion() < "1.0.0-ab".toVersion())
        assertTrue("1.0.0-a-b".toVersion() > "1.0.0-a".toVersion())
    }

    @Test
    fun largerSetOfFieldsWinsWhenPrefixEqual() {
        assertTrue("1.0.0-a".toVersion() < "1.0.0-a.0".toVersion())
        assertTrue("1.0.0-a.1".toVersion() < "1.0.0-a.1.0".toVersion())
    }

    @Test
    fun comparisonStopsAtFirstDifference() {
        assertTrue("1.0.0-a.1.z".toVersion() < "1.0.0-a.2.a".toVersion())
    }

    @Test
    fun buildMetadataIgnoredInPrecedence() {
        assertEquals(0, "1.0.0+a".toVersion().compareTo("1.0.0+b".toVersion()))
        assertEquals(0, "1.0.0-rc.1+a".toVersion().compareTo("1.0.0-rc.1".toVersion()))
        assertTrue("1.0.0-rc.1+zzz".toVersion() < "1.0.0-rc.2+aaa".toVersion())
    }

    @Test
    fun zeroPreReleaseIsLowerThanOtherNumeric() {
        assertTrue("1.0.0-0".toVersion() < "1.0.0-1".toVersion())
    }

    @Test
    fun compareToIsAntisymmetric() {
        val a = "1.2.3-a.4".toVersion()
        val b = "1.2.3-a.5".toVersion()
        assertEquals(-a.compareTo(b).coerceIn(-1, 1), b.compareTo(a).coerceIn(-1, 1))
        assertEquals(0, a.compareTo(a))
    }

    @ParameterizedTest
    @MethodSource("ordered")
    fun orderedPairs(
        lo: String,
        hi: String,
    ) {
        assertTrue(lo.toVersion() < hi.toVersion(), "$lo < $hi")
        assertTrue(hi.toVersion() > lo.toVersion(), "$hi > $lo")
    }

    @Test
    fun maxAndSort() {
        val vs = listOf("1.0.0", "1.0.0-rc.1", "0.9.0", "1.0.0-alpha", "1.1.0-beta").map { it.toVersion() }
        assertEquals(
            listOf("0.9.0", "1.0.0-alpha", "1.0.0-rc.1", "1.0.0", "1.1.0-beta"),
            vs.sorted().map { it.toString() },
        )
        assertEquals("1.1.0-beta", vs.max().toString())
    }

    companion object {
        @JvmStatic
        fun ordered(): Stream<Arguments> =
            Stream.of(
                Arguments.of("0.0.0", "0.0.1"),
                Arguments.of("0.0.9", "0.1.0"),
                Arguments.of("0.9.9", "1.0.0"),
                Arguments.of("1.0.0-alpha", "1.0.0-alpha.1"),
                Arguments.of("1.0.0-alpha.1", "1.0.0-alpha.beta"),
                Arguments.of("1.0.0-alpha.beta", "1.0.0-beta"),
                Arguments.of("1.0.0-beta.2", "1.0.0-beta.11"),
                Arguments.of("1.0.0-beta.11", "1.0.0-rc.1"),
                Arguments.of("1.0.0-rc.1", "1.0.0"),
                Arguments.of("1.0.0-1.2", "1.0.0-1.10"),
                Arguments.of("1.0.0-9", "1.0.0-10"),
                Arguments.of("1.0.0-9.9", "1.0.0-10"),
            )
    }
}
