package io.github.z4kn4fein.semver

import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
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
import kotlin.test.assertTrue

class PreReleaseTest {
    @Test
    fun `default is 0`() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun `blank input gives default`() {
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("   ").toString())
    }

    @Test
    fun `input is trimmed`() {
        assertEquals("alpha.1", PreRelease("  alpha.1  ").toString())
    }

    @Test
    fun `identity is the first part`() {
        assertEquals("alpha", "alpha.1.2".toPreRelease().identity)
        assertEquals("5", "5".toPreRelease().identity)
    }

    @ParameterizedTest
    @ValueSource(strings = ["alpha", "a.b.c", "0", "0.0", "1.2.3", "x-y", "-", "--", "a-1", "1a", "0a", "00a", "a0"])
    fun `valid pre-releases round trip`(s: String) {
        assertEquals(s, PreRelease(s).toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["a.", ".a", "a..b", "00", "01", "1.02", "a b", "a_b", "a+b", "é", "a.#"])
    fun `invalid pre-releases throw`(s: String) {
        assertThrows<VersionFormatException> { PreRelease(s) }
    }

    @Test
    fun `error message includes the original string`() {
        val msg = assertThrows<VersionFormatException> { PreRelease("a..b") }.message!!
        assertTrue(msg.endsWith("(a..b)"))
    }

    @ParameterizedTest
    @CsvSource(
        "alpha,alpha.0",
        "0,1",
        "9,10",
        "alpha.1,alpha.2",
        "1.alpha,2.alpha",
        "alpha.1.beta.7,alpha.1.beta.8",
        "a.b,a.b.0",
    )
    fun `increment`(
        from: String,
        to: String,
    ) = assertEquals(to, PreRelease(from).increment().toString())

    @Test
    fun `increment bumps only the last numeric part`() {
        assertEquals("1.2.4", PreRelease("1.2.3").increment().toString())
        assertEquals("1.x.3.y", PreRelease("1.x.2.y").increment().toString())
    }

    @Test
    fun `increment of repeated equal numeric parts changes the first occurrence`() {
        // indexOf returns the first matching element, so "1.1" becomes "2.1"
        assertEquals("2.1", PreRelease("1.1").increment().toString())
    }

    @Test
    fun `increment does not mutate`() {
        val p = PreRelease("a.1")
        p.increment()
        assertEquals("a.1", p.toString())
    }

    @Test
    fun `comparison rules`() {
        assertTrue(PreRelease("1") < PreRelease("2"))
        assertTrue(PreRelease("2") < PreRelease("10"))
        assertTrue(PreRelease("10") < PreRelease("a"))
        assertTrue(PreRelease("a") < PreRelease("b"))
        assertTrue(PreRelease("a") < PreRelease("a.0"))
        assertTrue(PreRelease("a.1") < PreRelease("a.2"))
        assertTrue(PreRelease("alpha.beta") > PreRelease("alpha.1"))
        assertTrue(PreRelease("Z") < PreRelease("a"))
        assertTrue(PreRelease("a.b.c") > PreRelease("a.b"))
    }

    @Test
    fun `equality and hash`() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertFalse(PreRelease("a").equals("a"))
        assertFalse(PreRelease("a").equals(null))
    }

    @Test
    fun `property round trip through string`() =
        runBlocking {
            checkAll(preReleaseArb) { s ->
                assertEquals(s, PreRelease(s).toString())
                assertEquals(PreRelease(s), PreRelease(PreRelease(s).toString()))
            }
        }

    @Test
    fun `property compare laws`() =
        runBlocking {
            checkAll(preReleaseArb, preReleaseArb, preReleaseArb) { a, b, c ->
                val x = PreRelease(a)
                val y = PreRelease(b)
                val z = PreRelease(c)
                assertEquals(0, x.compareTo(x))
                assertEquals(x.compareTo(y).coerceIn(-1, 1), -y.compareTo(x).coerceIn(-1, 1))
                assertEquals(x.compareTo(y) == 0, x == y)
                if (x == y) assertEquals(x.hashCode(), y.hashCode())
                if (x <= y && y <= z) assertTrue(x <= z)
            }
        }

    @Test
    fun `property numeric parts compare as numbers`() =
        runBlocking {
            checkAll(Arb.int(0..100000), Arb.int(0..100000)) { a, b ->
                assertEquals(a.compareTo(b).coerceIn(-1, 1), PreRelease("$a").compareTo(PreRelease("$b")).coerceIn(-1, 1))
            }
        }

    @Test
    fun `property numeric is lower than alphanumeric`() =
        runBlocking {
            checkAll(Arb.int(0..100000), alphaIdentArb) { n, s ->
                assertTrue(PreRelease("$n") < PreRelease(s))
            }
        }

    @Test
    fun `property prefix is lower than longer`() =
        runBlocking {
            checkAll(preReleaseArb, identArb) { base, extra ->
                assertTrue(PreRelease(base) < PreRelease("$base.$extra"))
            }
        }

    @Test
    fun `property increment is strictly greater and valid`() =
        runBlocking {
            checkAll(preReleaseArb) { s ->
                val p = PreRelease(s)
                val n = p.increment()
                assertTrue(n > p, "$p -> $n")
                assertEquals(p.identity, n.identity)
                // result is itself a valid pre-release
                assertEquals(n.toString(), PreRelease(n.toString()).toString())
            }
        }

    @Test
    fun `property increment of a purely alphabetic id appends zero`() =
        runBlocking {
            checkAll(alphaIdentArb) { s ->
                // alpha idents start with a letter/hyphen, but may contain digits only as suffix chars
                if (s.toIntOrNull() == null) {
                    val p = PreRelease(s)
                    assertEquals("$s.0", p.increment().toString())
                }
            }
        }
}
