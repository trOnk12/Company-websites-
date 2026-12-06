package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VersionExtensionsTest {
    private val v = Version(1, 2, 3)

    @Test
    fun `satisfies checks one constraint`() {
        assertTrue(v satisfies "^1.0.0".toConstraint())
        assertTrue(v satisfies ">=1.2.3".toConstraint())
        assertFalse(v satisfies ">1.2.3".toConstraint())
        assertFalse(v satisfies "<1.0.0".toConstraint())
    }

    @Test
    fun `satisfiesAll needs every constraint`() {
        val cs = listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint())
        assertTrue(v satisfiesAll cs)
        assertFalse(v satisfiesAll cs + "<1.2.0".toConstraint())
    }

    @Test
    fun `satisfiesAll of nothing is true`() {
        assertTrue(v satisfiesAll emptyList())
    }

    @Test
    fun `satisfiesAny needs one constraint`() {
        val cs = listOf("<1.0.0".toConstraint(), "~1.2.0".toConstraint())
        assertTrue(v satisfiesAny cs)
        assertFalse(v satisfiesAny listOf("<1.0.0".toConstraint(), ">2.0.0".toConstraint()))
    }

    @Test
    fun `satisfiesAny of nothing is false`() {
        assertFalse(v satisfiesAny emptyList())
    }

    @Test
    fun `pre-release versions follow constraint rules`() {
        assertTrue(Version(1, 2, 3, "alpha") satisfies ">=1.2.3-alpha".toConstraint())
    }

    // ---------- properties ----------

    private val versions =
        Arb.list(Arb.int(0..1000), 3..3).map { (a, b, c) -> Version(a, b, c) }

    @Test
    fun `string round trip`() =
        runBlocking {
            checkAll(versions) { x -> x.toString().toVersion() shouldBe x }
        }

    @Test
    fun `nextMajor nextMinor nextPatch are always greater`() =
        runBlocking {
            checkAll(versions) { x ->
                (x.nextMajor() > x) shouldBe true
                (x.nextMinor() > x) shouldBe true
                (x.nextPatch() > x) shouldBe true
                (x.nextPreRelease() > x) shouldBe true
            }
        }

    @Test
    fun `compareTo is antisymmetric`() =
        runBlocking {
            checkAll(versions, versions) { a, b ->
                a.compareTo(b).coerceIn(-1, 1) shouldBe -b.compareTo(a).coerceIn(-1, 1)
            }
        }

    @Test
    fun `equal versions have equal hash codes`() =
        runBlocking {
            checkAll(versions) { x ->
                val copy = x.copy(buildMetadata = "meta")
                copy shouldBe x
                copy.hashCode() shouldBe x.hashCode()
            }
        }
}
