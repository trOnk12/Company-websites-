package io.github.z4kn4fein.semver

import io.kotest.matchers.shouldBe
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTests {
    @Test
    fun defaultIsZero() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun blankInputGivesDefault() {
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("  ").toString())
        assertEquals("0", "".toPreRelease().toString())
    }

    @Test
    fun identityIsFirstPart() {
        assertEquals("alpha", PreRelease("alpha.1.2").identity)
        assertEquals("1", PreRelease("1.alpha").identity)
    }

    @Test
    fun toStringRoundTrips() {
        assertEquals("a.b.1", PreRelease("a.b.1").toString())
        assertEquals("a.b", PreRelease(" a.b ").toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["01", "a.01", "00", "a..b", ".a", "a.", "a b", "a_b", "a+b", "é", "a. .b", "1.2.007"])
    fun invalidInputsThrow(input: String) {
        assertFailsWith<VersionFormatException> { PreRelease(input) }
    }

    @Test
    fun errorMessagesDescribeProblem() {
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a..b") }.message!!.contains("empty part"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("01") }.message!!.contains("leading zero"))
        assertTrue(assertFailsWith<VersionFormatException> { PreRelease("a_b") }.message!!.contains("invalid character"))
    }

    @Test
    fun zeroAloneIsAllowed() {
        assertEquals("0", PreRelease("0").toString())
        assertEquals("a.0", PreRelease("a.0").toString())
    }

    @Test
    fun incrementExamples() {
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("a.0", PreRelease("a").increment().toString())
        assertEquals("a.2.b", PreRelease("a.1.b").increment().toString())
        assertEquals("1.a.3", PreRelease("1.a.2").increment().toString())
    }

    @Test
    fun incrementReplacesFirstOccurrenceOfLastNumericValue() {
        // indexOf finds the first part equal to the last numeric part
        assertEquals("2.1", PreRelease("1.1").increment().toString())
    }

    @Test
    fun incrementDoesNotMutate() {
        val p = PreRelease("a.1")
        p.increment()
        assertEquals("a.1", p.toString())
    }

    @Test
    fun compareExamples() {
        assertTrue(PreRelease("alpha") < PreRelease("beta"))
        assertTrue(PreRelease("1") < PreRelease("alpha"))
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("a") < PreRelease("a.0"))
        assertTrue(PreRelease("a.1") < PreRelease("a.2"))
        assertTrue(PreRelease("B") < PreRelease("a"))
    }

    @Test
    fun equalityAndHash() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertNotEquals<Any?>(PreRelease("a"), "a")
        assertNotEquals<Any?>(PreRelease("a"), null)
    }

    @Test
    fun hugeNumbersAreTreatedAsText() {
        // numbers beyond Int range are not numeric for comparison purposes
        val big = PreRelease("99999999999")
        val small = PreRelease("5")
        assertTrue(small < big) // numeric part ranks below non-numeric
        assertEquals("99999999999.0", big.increment().toString())
    }

    @Test
    fun propertyParseToStringRoundTrip() =
        runBlocking {
            checkAll(preReleaseArb) { s ->
                PreRelease(s).toString() shouldBe s
                PreRelease(" $s ").toString() shouldBe s
            }
        }

    @Test
    fun propertyIdentityIsFirstPart() =
        runBlocking {
            checkAll(preReleaseArb) { s ->
                PreRelease(s).identity shouldBe s.substringBefore('.')
            }
        }

    @Test
    fun propertyCompareIsATotalOrder() =
        runBlocking {
            checkAll(preReleaseArb, preReleaseArb, preReleaseArb) { a, b, c ->
                val pa = PreRelease(a)
                val pb = PreRelease(b)
                val pc = PreRelease(c)
                pa.compareTo(pa) shouldBe 0
                pa.compareTo(pb).coerceIn(-1, 1) shouldBe -pb.compareTo(pa).coerceIn(-1, 1)
                val s = listOf(pa, pb, pc).sorted()
                (s[0] <= s[1] && s[1] <= s[2] && s[0] <= s[2]) shouldBe true
                (pa == pb) shouldBe (pa.compareTo(pb) == 0)
                if (pa == pb) pa.hashCode() shouldBe pb.hashCode()
            }
        }

    @Test
    fun propertyIncrementIsGreater() =
        runBlocking {
            checkAll(preReleaseArb) { s ->
                val p = PreRelease(s)
                val n = p.increment()
                (n > p) shouldBe true
            }
        }

    @Test
    fun propertyIncrementPartCountChange() =
        runBlocking {
            checkAll(preReleaseArb) { s ->
                val parts = s.split('.')
                val n = PreRelease(s).increment().toString().split('.')
                val hasNumeric = parts.any { it.toIntOrNull() != null }
                n.size shouldBe (if (hasNumeric) parts.size else parts.size + 1)
            }
        }

    @Test
    fun propertyNumericPartsRankBelowNonNumeric() =
        runBlocking {
            checkAll(preReleasePartArb, preReleasePartArb) { a, b ->
                val na = a.toIntOrNull()
                val nb = b.toIntOrNull()
                val r = PreRelease(a).compareTo(PreRelease(b)).coerceIn(-1, 1)
                when {
                    na != null && nb == null -> r shouldBe -1
                    na == null && nb != null -> r shouldBe 1
                    na != null && nb != null -> r shouldBe na.compareTo(nb).coerceIn(-1, 1)
                    else -> r shouldBe a.compareTo(b).coerceIn(-1, 1)
                }
            }
        }

    @Test
    fun propertyPrefixIsSmaller() =
        runBlocking {
            checkAll(preReleaseArb, preReleasePartArb) { s, extra ->
                (PreRelease(s) < PreRelease("$s.$extra")) shouldBe true
            }
        }
}
