package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExtensionsTest {
    private fun v(s: String) = s.toVersion()

    // nextMajor

    @ParameterizedTest
    @CsvSource(
        "1.2.3,2.0.0",
        "0.0.0,1.0.0",
        "1.2.3-alpha,2.0.0",
        "1.2.3+build,2.0.0",
        "1.2.3-alpha+build,2.0.0",
        "9.9.9,10.0.0",
    )
    fun `nextMajor without pre-release`(
        start: String,
        expected: String,
    ) {
        assertEquals(expected, v(start).nextMajor().toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,beta,2.0.0-beta",
        "1.2.3-alpha,beta,2.0.0-beta",
        "1.2.3,rc.1,2.0.0-rc.1",
        "1.2.3,'',2.0.0-0",
    )
    fun `nextMajor with pre-release`(
        start: String,
        pre: String,
        expected: String,
    ) {
        assertEquals(expected, v(start).nextMajor(pre).toString())
    }

    @Test
    fun `nextMajor rejects invalid pre-release`() {
        assertFailsWith<VersionFormatException> { v("1.0.0").nextMajor("01") }
    }

    // nextMinor

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.3.0",
        "0.0.0,0.1.0",
        "1.2.3-alpha,1.3.0",
        "1.2.3+build,1.3.0",
        "1.9.0,1.10.0",
    )
    fun `nextMinor without pre-release`(
        start: String,
        expected: String,
    ) {
        assertEquals(expected, v(start).nextMinor().toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,beta,1.3.0-beta",
        "1.2.3-alpha,beta,1.3.0-beta",
        "1.2.3-alpha,alpha,1.3.0-alpha",
    )
    fun `nextMinor with pre-release`(
        start: String,
        pre: String,
        expected: String,
    ) {
        assertEquals(expected, v(start).nextMinor(pre).toString())
    }

    // nextPatch

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4",
        "0.0.0,0.0.1",
        "1.2.3-alpha,1.2.3",
        "1.2.3-alpha.1+build,1.2.3",
        "1.2.3+build,1.2.4",
    )
    fun `nextPatch without pre-release`(
        start: String,
        expected: String,
    ) {
        assertEquals(expected, v(start).nextPatch().toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,beta,1.2.4-beta",
        "1.2.3-alpha,beta,1.2.4-beta",
        "1.2.3-alpha,alpha,1.2.4-alpha",
    )
    fun `nextPatch with pre-release`(
        start: String,
        pre: String,
        expected: String,
    ) {
        assertEquals(expected, v(start).nextPatch(pre).toString())
    }

    // nextPreRelease

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4-0",
        "1.2.3+b,1.2.4-0",
        "1.2.3-0,1.2.3-1",
        "1.2.3-alpha,1.2.3-alpha.0",
        "1.2.3-alpha.1,1.2.3-alpha.2",
        "1.2.3-alpha.1+b,1.2.3-alpha.2",
        "1.2.3-1.a,1.2.3-2.a",
    )
    fun `nextPreRelease without argument`(
        start: String,
        expected: String,
    ) {
        assertEquals(expected, v(start).nextPreRelease().toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3,beta,1.2.4-beta",
        "1.2.3-alpha,beta,1.2.3-beta",
        "1.2.3-alpha,alpha,1.2.3-alpha.0",
        "1.2.3-alpha.1,alpha,1.2.3-alpha.2",
        "1.2.3-alpha.5,beta,1.2.3-beta",
        "1.2.3-alpha.5,alpha.5,1.2.3-alpha.5",
    )
    fun `nextPreRelease with argument`(
        start: String,
        pre: String,
        expected: String,
    ) {
        assertEquals(expected, v(start).nextPreRelease(pre).toString())
    }

    @Test
    fun `nextPreRelease repeated increments`() {
        var x = v("1.0.0")
        val seen = mutableListOf<String>()
        repeat(4) {
            x = x.nextPreRelease("rc")
            seen += x.toString()
        }
        assertEquals(listOf("1.0.1-rc", "1.0.1-rc.0", "1.0.1-rc.1", "1.0.1-rc.2"), seen)
    }

    @Test
    fun `results are strictly greater than the source`() {
        val src = v("1.2.3-alpha.1")
        assertTrue(src.nextMajor() > src)
        assertTrue(src.nextMinor() > src)
        assertTrue(src.nextPatch() > src)
        assertTrue(src.nextPreRelease() > src)
        val stable = v("1.2.3")
        assertTrue(stable.nextPatch() > stable)
        assertTrue(stable.nextPreRelease() > stable)
    }

    @Test
    fun `next functions do not mutate the original`() {
        val src = v("1.2.3-alpha+b")
        src.nextMajor()
        src.nextMinor()
        src.nextPatch()
        src.nextPreRelease()
        assertEquals("1.2.3-alpha+b", src.toString())
    }

    @Test
    fun `next functions drop build metadata`() {
        val src = v("1.2.3+meta")
        assertEquals(null, src.nextMajor().buildMetadata)
        assertEquals(null, src.nextMinor().buildMetadata)
        assertEquals(null, src.nextPatch().buildMetadata)
        assertEquals(null, src.nextPreRelease().buildMetadata)
    }

    // inc

    @Test
    fun `inc delegates to the matching function`() {
        val src = v("1.2.3-alpha.1")
        assertEquals(src.nextMajor(), src.inc(Inc.MAJOR))
        assertEquals(src.nextMinor(), src.inc(Inc.MINOR))
        assertEquals(src.nextPatch(), src.inc(Inc.PATCH))
        assertEquals(src.nextPreRelease(), src.inc(Inc.PRE_RELEASE))
        assertEquals("2.0.0-x", src.inc(Inc.MAJOR, "x").toString())
        assertEquals("1.3.0-x", src.inc(Inc.MINOR, "x").toString())
        assertEquals("1.2.4-x", src.inc(Inc.PATCH, "x").toString())
        assertEquals("1.2.3-x", src.inc(Inc.PRE_RELEASE, "x").toString())
        assertEquals("1.2.3-alpha.2", src.inc(Inc.PRE_RELEASE, "alpha").toString())
    }

    @Test
    fun `Inc enum has four values`() {
        assertEquals(listOf("MAJOR", "MINOR", "PATCH", "PRE_RELEASE"), Inc.values().map { it.name })
        assertEquals(Inc.PATCH, Inc.valueOf("PATCH"))
    }

    // withoutSuffixes

    @Test
    fun `withoutSuffixes strips pre-release and build`() {
        assertEquals("1.2.3", v("1.2.3-alpha.1+build").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3+build").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3-a").withoutSuffixes().toString())
        assertEquals("1.2.3", v("1.2.3").withoutSuffixes().toString())
        assertTrue(v("1.2.3-a+b").withoutSuffixes().isStable)
        assertFalse(v("1.2.3-a+b").withoutSuffixes().isPreRelease)
        assertEquals(null, v("1.2.3-a+b").withoutSuffixes().buildMetadata)
    }

    // satisfies

    @Test
    fun `satisfies checks a constraint`() {
        assertTrue(v("1.2.3") satisfies ">=1.0.0".toConstraint())
        assertFalse(v("0.9.0") satisfies ">=1.0.0".toConstraint())
        assertTrue(v("1.5.0") satisfies "~1.5.0".toConstraint())
        assertFalse(v("1.6.0") satisfies "~1.5.0".toConstraint())
    }

    @Test
    fun `satisfiesAll requires every constraint`() {
        val cs = listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint())
        assertTrue(v("1.5.0") satisfiesAll cs)
        assertFalse(v("2.5.0") satisfiesAll cs)
        assertFalse(v("0.5.0") satisfiesAll cs)
        assertTrue(v("1.0.0") satisfiesAll emptyList())
    }

    @Test
    fun `satisfiesAny requires at least one constraint`() {
        val cs = listOf("<1.0.0".toConstraint(), ">=2.0.0".toConstraint())
        assertTrue(v("0.5.0") satisfiesAny cs)
        assertTrue(v("2.5.0") satisfiesAny cs)
        assertFalse(v("1.5.0") satisfiesAny cs)
        assertFalse(v("1.0.0") satisfiesAny emptyList())
    }
}
