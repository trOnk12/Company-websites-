package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PreReleaseTest {
    @Test
    fun defaultAndBlank() {
        assertEquals("0", PreRelease.default.toString())
        assertEquals("0", PreRelease("").toString())
        assertEquals("0", PreRelease("  ").toString())
        assertEquals("0", PreRelease.default.identity)
    }

    @Test
    fun parsingAndIdentity() {
        val p = PreRelease("alpha.1.beta")
        assertEquals("alpha.1.beta", p.toString())
        assertEquals("alpha", p.identity)
        assertEquals("a.b", PreRelease("  a.b  ").toString())
        assertEquals("1-2", PreRelease("1-2").toString())
        assertEquals("0", PreRelease("0").toString())
        assertEquals("10", PreRelease("10").toString())
        assertEquals("0a", PreRelease("0a").toString())
    }

    @Test
    fun validation() {
        val empty = assertFailsWith<VersionFormatException> { PreRelease("a..b") }
        assertEquals("Pre-release identity contains an empty part. (a..b)", empty.message)
        assertFailsWith<VersionFormatException> { PreRelease(".a") }
        assertFailsWith<VersionFormatException> { PreRelease("a.") }
        assertFailsWith<VersionFormatException> { PreRelease("a. .b") }
        val zero = assertFailsWith<VersionFormatException> { PreRelease("a.01") }
        assertEquals("Pre-release part '01' is numeric but contains a leading zero. (a.01)", zero.message)
        assertFailsWith<VersionFormatException> { PreRelease("00") }
        val bad = assertFailsWith<VersionFormatException> { PreRelease("a.b_c") }
        assertEquals("Pre-release part 'b_c' contains an invalid character. (a.b_c)", bad.message)
        assertFailsWith<VersionFormatException> { PreRelease("a+b") }
        assertFailsWith<VersionFormatException> { PreRelease("a b") }
        assertFailsWith<VersionFormatException> { PreRelease("é") }
        // a trailing newline would match a '$' based regex but must be rejected per part
        assertFailsWith<VersionFormatException> { PreRelease("a.b\nc") }
    }

    @Test
    fun incrementBehavior() {
        assertEquals("1", PreRelease("0").increment().toString())
        assertEquals("a.0", PreRelease("a").increment().toString())
        assertEquals("a.2", PreRelease("a.1").increment().toString())
        assertEquals("a.2.b", PreRelease("a.1.b").increment().toString())
        assertEquals("1.3", PreRelease("1.2").increment().toString())
        assertEquals("10", PreRelease("9").increment().toString())
        assertEquals("a.1.b.3", PreRelease("a.1.b.2").increment().toString())
        // original not modified
        val p = PreRelease("a.1")
        p.increment()
        assertEquals("a.1", p.toString())
        // duplicate numeric parts: the first matching one is bumped
        assertEquals("2.1", PreRelease("1.1").increment().toString())
    }

    @Test
    fun comparisons() {
        fun cmp(
            a: String,
            b: String,
        ) = PreRelease(a).compareTo(PreRelease(b)).coerceIn(-1, 1)
        assertEquals(0, cmp("a", "a"))
        assertEquals(0, cmp("1.2", "1.2"))
        assertEquals(-1, cmp("a", "b"))
        assertEquals(1, cmp("b", "a"))
        assertTrue(cmp("a", "b") < 0)
        assertEquals(-1, cmp("1", "a"))
        assertEquals(1, cmp("a", "1"))
        assertEquals(-1, cmp("2", "10"))
        assertEquals(1, cmp("10", "2"))
        assertEquals(-1, cmp("a", "a.1"))
        assertEquals(1, cmp("a.1", "a"))
        assertEquals(-1, cmp("a.1", "a.2"))
        assertEquals(1, cmp("a.2", "a.1"))
        assertEquals(-1, cmp("a.1", "b"))
        assertEquals(1, cmp("b", "a.1"))
        assertEquals(-1, cmp("alpha", "alpha.beta"))
        assertEquals(1, cmp("1.1", "1"))
        assertEquals(-1, cmp("1", "1.1"))
        assertEquals(-1, cmp("beta.2", "beta.11"))
        assertEquals(1, cmp("beta.11", "beta.2"))
        assertEquals(-1, cmp("a.5.a", "a.5.b"))
        assertEquals(-1, cmp("Z", "a"))
        assertEquals(-1, cmp("a.1", "a.b"))
        assertEquals(1, cmp("a.b", "a.1"))
    }

    @Test
    fun equalsAndHash() {
        assertEquals(PreRelease("a.1"), PreRelease("a.1"))
        assertEquals(PreRelease("a.1").hashCode(), PreRelease("a.1").hashCode())
        assertEquals("a.1".hashCode(), PreRelease("a.1").hashCode())
        assertNotEquals(PreRelease("a.1"), PreRelease("a.2"))
        assertNotEquals(PreRelease("a.1"), PreRelease("a"))
        val p = PreRelease("a")
        assertTrue(p.equals(p))
        assertFalse(p.equals(null))
        assertFalse(p.equals("a"))
        assertTrue(PreRelease("") == PreRelease.default)
    }

    @Test
    fun toPreReleaseExtension() {
        assertEquals("x.1", "x.1".toPreRelease().toString())
        assertFailsWith<VersionFormatException> { "x..1".toPreRelease() }
    }
}
