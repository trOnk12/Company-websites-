package io.github.z4kn4fein.semver

import io.kotest.property.arbitrary.orNull
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IncTest {
    private fun v(s: String) = s.toVersion()

    // ---------- nextMajor / nextMinor / nextPatch examples ----------

    @ParameterizedTest
    @CsvSource(
        "1.2.3,2.0.0",
        "1.2.3-alpha,2.0.0",
        "1.2.3+build,2.0.0",
        "0.0.0,1.0.0",
    )
    fun `nextMajor`(
        from: String,
        to: String,
    ) = assertEquals(to, v(from).nextMajor().toString())

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.3.0",
        "1.2.3-alpha,1.3.0",
        "1.2.3+build,1.3.0",
        "0.0.0,0.1.0",
    )
    fun `nextMinor`(
        from: String,
        to: String,
    ) = assertEquals(to, v(from).nextMinor().toString())

    @ParameterizedTest
    @CsvSource(
        "1.2.3,1.2.4",
        "1.2.3-alpha,1.2.3",
        "1.2.3-alpha+build,1.2.3",
        "1.2.3+build,1.2.4",
        "0.0.0,0.0.1",
    )
    fun `nextPatch`(
        from: String,
        to: String,
    ) = assertEquals(to, v(from).nextPatch().toString())

    @Test
    fun `next with pre-release argument`() {
        assertEquals("2.0.0-alpha", v("1.2.3").nextMajor("alpha").toString())
        assertEquals("1.3.0-alpha.1", v("1.2.3").nextMinor("alpha.1").toString())
        assertEquals("1.2.4-alpha", v("1.2.3").nextPatch("alpha").toString())
        // pre-release version with explicit pre-release id bumps the patch
        assertEquals("1.2.4-beta", v("1.2.3-alpha").nextPatch("beta").toString())
        // blank pre-release argument becomes "0"
        assertEquals("2.0.0-0", v("1.2.3").nextMajor("").toString())
    }

    @Test
    fun `next with invalid pre-release throws`() {
        assertThrows<VersionFormatException> { v("1.0.0").nextMajor("a..b") }
        assertThrows<VersionFormatException> { v("1.0.0").nextMinor("01") }
        assertThrows<VersionFormatException> { v("1.0.0").nextPatch("a_b") }
        assertThrows<VersionFormatException> { v("1.0.0").nextPreRelease("a b") }
    }

    @Test
    fun `next drops build metadata`() {
        assertNull(v("1.2.3+b").nextMajor().buildMetadata)
        assertNull(v("1.2.3+b").nextMinor().buildMetadata)
        assertNull(v("1.2.3+b").nextPatch().buildMetadata)
        assertNull(v("1.2.3+b").nextPreRelease().buildMetadata)
    }

    // ---------- nextPreRelease ----------

    @ParameterizedTest
    @CsvSource(
        "1.2.3,,1.2.4-0",
        "1.2.3,alpha,1.2.4-alpha",
        "1.2.3-alpha,,1.2.3-alpha.0",
        "1.2.3-alpha.0,,1.2.3-alpha.1",
        "1.2.3-alpha.1,alpha,1.2.3-alpha.2",
        "1.2.3-alpha.1,beta,1.2.3-beta",
        "1.2.3-alpha,alpha,1.2.3-alpha.0",
        "1.2.3-0,,1.2.3-1",
        "1.2.3-1.x.5,,1.2.3-1.x.6",
        "1.2.3-9,,1.2.3-10",
        "1.2.3-alpha.1.beta,,1.2.3-alpha.2.beta",
        "1.2.3-alpha.1.beta.2,,1.2.3-alpha.1.beta.3",
    )
    fun `nextPreRelease`(
        from: String,
        id: String?,
        to: String,
    ) = assertEquals(to, v(from).nextPreRelease(id).toString())

    @Test
    fun `nextPreRelease on pre-release keeps core numbers`() {
        val r = v("3.4.5-rc.1").nextPreRelease()
        assertEquals(3, r.major)
        assertEquals(4, r.minor)
        assertEquals(5, r.patch)
    }

    // ---------- inc dispatch ----------

    @Test
    fun `inc dispatches to the matching function`() {
        val base = v("1.2.3-rc.1+b")
        assertEquals(base.nextMajor().toString(), base.inc(Inc.MAJOR).toString())
        assertEquals(base.nextMinor().toString(), base.inc(Inc.MINOR).toString())
        assertEquals(base.nextPatch().toString(), base.inc(Inc.PATCH).toString())
        assertEquals(base.nextPreRelease().toString(), base.inc(Inc.PRE_RELEASE).toString())
        assertEquals(base.nextMajor("x").toString(), base.inc(Inc.MAJOR, "x").toString())
        assertEquals(base.nextMinor("x").toString(), base.inc(Inc.MINOR, "x").toString())
        assertEquals(base.nextPatch("x").toString(), base.inc(Inc.PATCH, "x").toString())
        assertEquals(base.nextPreRelease("rc").toString(), base.inc(Inc.PRE_RELEASE, "rc").toString())
    }

    @Test
    fun `Inc enum has four values in order`() {
        assertEquals(listOf(Inc.MAJOR, Inc.MINOR, Inc.PATCH, Inc.PRE_RELEASE), Inc.entries)
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
    }

    // ---------- properties ----------

    @Test
    fun `property original is not mutated`() =
        runBlocking {
            checkAll(versionArb, incArb) { x, by ->
                val before = x.toString()
                x.inc(by)
                x.inc(by, "pre")
                assertEquals(before, x.toString())
            }
        }

    @Test
    fun `property nextMajor`() =
        runBlocking {
            checkAll(versionArb) { x ->
                val n = x.nextMajor()
                assertEquals(x.major + 1, n.major)
                assertEquals(0, n.minor)
                assertEquals(0, n.patch)
                assertFalse(n.isPreRelease)
                assertNull(n.buildMetadata)
                assertTrue(n > x)
            }
        }

    @Test
    fun `property nextMinor`() =
        runBlocking {
            checkAll(versionArb) { x ->
                val n = x.nextMinor()
                assertEquals(x.major, n.major)
                assertEquals(x.minor + 1, n.minor)
                assertEquals(0, n.patch)
                assertFalse(n.isPreRelease)
                assertTrue(n > x)
            }
        }

    @Test
    fun `property nextPatch`() =
        runBlocking {
            checkAll(versionArb) { x ->
                val n = x.nextPatch()
                assertEquals(x.major, n.major)
                assertEquals(x.minor, n.minor)
                assertEquals(if (x.isPreRelease) x.patch else x.patch + 1, n.patch)
                assertFalse(n.isPreRelease)
                assertTrue(n > x)
            }
        }

    @Test
    fun `property nextPatch twice always moves forward`() =
        runBlocking {
            checkAll(versionArb) { x ->
                val once = x.nextPatch()
                val twice = once.nextPatch()
                assertEquals(once.patch + 1, twice.patch)
            }
        }

    @Test
    fun `property nextPatch with pre-release always bumps patch`() =
        runBlocking {
            checkAll(versionArb, alphaIdentArb) { x, id ->
                val n = x.nextPatch(id)
                assertEquals(x.patch + 1, n.patch)
                assertEquals(id, n.preRelease)
                assertTrue(n > x)
            }
        }

    @Test
    fun `property next major minor with pre-release gives that pre-release`() =
        runBlocking {
            checkAll(versionArb, preReleaseArb) { x, pre ->
                assertEquals(pre, x.nextMajor(pre).preRelease)
                assertEquals(pre, x.nextMinor(pre).preRelease)
                assertEquals(pre, x.nextPatch(pre).preRelease)
                assertTrue(x.nextMajor(pre) > x)
                assertTrue(x.nextMinor(pre) > x)
            }
        }

    @Test
    fun `property nextPreRelease is greater and stays pre-release`() =
        runBlocking {
            checkAll(versionArb) { x ->
                val n = x.nextPreRelease()
                assertTrue(n.isPreRelease)
                assertTrue(n > x)
                assertNull(n.buildMetadata)
                if (x.isPreRelease) {
                    assertEquals(x.patch, n.patch)
                } else {
                    assertEquals(x.patch + 1, n.patch)
                    assertEquals("0", n.preRelease)
                }
            }
        }

    @Test
    fun `property nextPreRelease with same identity increments`() =
        runBlocking {
            checkAll(versionArb, alphaIdentArb) { x, id ->
                val first = x.nextPreRelease(id)
                assertEquals(id, first.preRelease!!.substringBefore('.'))
                val second = first.nextPreRelease(id)
                assertTrue(second > first)
                assertEquals(first.major, second.major)
                assertEquals(first.minor, second.minor)
                assertEquals(first.patch, second.patch)
                assertEquals(id, second.preRelease!!.substringBefore('.'))
            }
        }

    @Test
    fun `property nextPreRelease with different identity resets`() =
        runBlocking {
            checkAll(versionArb, alphaIdentArb) { x, id ->
                val withId = x.copy(preRelease = id)
                val other = id + "x"
                assertEquals(other, withId.nextPreRelease(other).preRelease)
            }
        }

    @Test
    fun `property inc matches next functions`() =
        runBlocking {
            checkAll(versionArb, incArb, preReleaseArb.orNull(0.5)) { x, by, pre ->
                val expected =
                    when (by) {
                        Inc.MAJOR -> x.nextMajor(pre)
                        Inc.MINOR -> x.nextMinor(pre)
                        Inc.PATCH -> x.nextPatch(pre)
                        Inc.PRE_RELEASE -> x.nextPreRelease(pre)
                    }
                assertEquals(expected.toString(), x.inc(by, pre).toString())
            }
        }

    @Test
    fun `property inc result is always strictly greater`() =
        runBlocking {
            checkAll(versionArb, incArb) { x, by ->
                assertTrue(x.inc(by) > x, "$x inc $by")
            }
        }

    @Test
    fun `property inc result round trips through parse`() =
        runBlocking {
            checkAll(versionArb, incArb) { x, by ->
                val r = x.inc(by)
                assertEquals(r.toString(), r.toString().toVersion().toString())
            }
        }
}
