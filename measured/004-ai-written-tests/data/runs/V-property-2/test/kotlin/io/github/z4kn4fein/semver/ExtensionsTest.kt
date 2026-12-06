package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExtensionsTest {
    @Test
    fun `satisfies single constraint`() {
        val c = ">=1.0.0 <2.0.0".toConstraint()
        assertTrue("1.5.0".toVersion() satisfies c)
        assertFalse("2.0.0".toVersion() satisfies c)
        assertFalse("0.9.9".toVersion() satisfies c)
    }

    @Test
    fun `satisfiesAll and satisfiesAny`() {
        val cs = listOf(">=1.0.0".toConstraint(), "<1.5.0".toConstraint())
        assertTrue("1.2.0".toVersion() satisfiesAll cs)
        assertFalse("1.6.0".toVersion() satisfiesAll cs)
        assertTrue("1.6.0".toVersion() satisfiesAny cs)
        assertFalse("0.1.0".toVersion().let { it satisfiesAll cs })
        assertTrue("0.1.0".toVersion() satisfiesAny cs)
        assertTrue("1.0.0".toVersion() satisfiesAll emptyList())
        assertFalse("1.0.0".toVersion() satisfiesAny emptyList())
    }

    @Test
    fun `property exact constraint matches only equal version`() =
        runBlocking {
            checkAll(versionArb, versionArb) { a, b ->
                val c = "=${a.withoutSuffixes()}".toConstraint()
                assertTrue(a.withoutSuffixes() satisfies c)
                assertEquals(a.withoutSuffixes() == b.withoutSuffixes(), b.withoutSuffixes() satisfies c)
            }
        }

    @Test
    fun `toVersionOrNull and toVersion on strings`() {
        assertEquals(Version(1, 2, 3), "1.2.3".toVersionOrNull())
        assertEquals(null, "1.2".toVersionOrNull())
        assertEquals(Version(1, 2, 0), "1.2".toVersionOrNull(strict = false))
    }
}
