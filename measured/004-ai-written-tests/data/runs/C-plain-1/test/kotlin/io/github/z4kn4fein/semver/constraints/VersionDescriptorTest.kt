package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.toVersion
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class VersionDescriptorTest {
    private fun d(
        major: String,
        minor: String? = null,
        patch: String? = null,
        pre: String? = null,
        build: String? = null,
    ) = VersionDescriptor(major, minor, patch, pre, build)

    private fun v(s: String) = s.toVersion()

    @Test
    fun `toString joins the parts`() {
        assertEquals("1", d("1").toString())
        assertEquals("1.2", d("1", "2").toString())
        assertEquals("1.2.3", d("1", "2", "3").toString())
        assertEquals("1.2.3-alpha", d("1", "2", "3", "alpha").toString())
        assertEquals("1.2.3+build", d("1", "2", "3", null, "build").toString())
        assertEquals("1.2.3-alpha+build", d("1", "2", "3", "alpha", "build").toString())
        assertEquals("1.x.*", d("1", "x", "*").toString())
    }

    @Test
    fun `wildcard flags`() {
        d("1", "2", "3").let {
            assertFalse(it.isMajorWildcard)
            assertFalse(it.isMinorWildcard)
            assertFalse(it.isPatchWildcard)
            assertFalse(it.isWildcard)
        }
        d("*", "2", "3").let {
            assertTrue(it.isMajorWildcard)
            assertTrue(it.isWildcard)
        }
        listOf("x", "X", "*").forEach {
            assertTrue(d(it).isMajorWildcard, it)
            assertTrue(d("1", it).isMinorWildcard, it)
            assertTrue(d("1", "2", it).isPatchWildcard, it)
            assertTrue(d("1", "2", it).isWildcard, it)
            assertFalse(d("1", "2", it).isMinorWildcard, it)
        }
        assertFalse(d("y").isMajorWildcard)
    }

    @Test
    fun `missing minor or patch counts as wildcard`() {
        assertTrue(d("1").isMinorWildcard)
        assertTrue(d("1").isPatchWildcard)
        assertTrue(d("1").isWildcard)
        assertFalse(d("1", "2").isMinorWildcard)
        assertTrue(d("1", "2").isPatchWildcard)
        assertTrue(d("1", "2").isWildcard)
    }

    @Test
    fun `numeric accessors`() {
        val x = d("10", "20", "30")
        assertEquals(10, x.major)
        assertEquals(20, x.minor)
        assertEquals(30, x.patch)
    }

    @Test
    fun `numeric accessors throw for wildcards and missing parts`() {
        assertEquals("Invalid MAJOR number in: x.2.3", assertThrows<ConstraintFormatException> { d("x", "2", "3").major }.message)
        assertEquals("Invalid MINOR number in: 1.x.3", assertThrows<ConstraintFormatException> { d("1", "x", "3").minor }.message)
        assertEquals("Invalid PATCH number in: 1.2.*", assertThrows<ConstraintFormatException> { d("1", "2", "*").patch }.message)
        assertThrows<ConstraintFormatException> { d("1").minor }
        assertThrows<ConstraintFormatException> { d("1", "2").patch }
    }

    @Test
    fun `data class equality`() {
        assertEquals(d("1", "2", "3"), d("1", "2", "3"))
        assertEquals(d("1", "2", "3").hashCode(), d("1", "2", "3").hashCode())
        assertFalse(d("1", "2", "3") == d("1", "2", "4"))
        assertEquals("1.2.4", d("1", "2", "3").copy(patchString = "4").toString())
    }

    // ---------- toCondition ----------

    @Test
    fun `full version yields equality for default operator`() {
        val c = assertIs<EqualityCondition>(d("1", "2", "3").toCondition())
        assertEquals(EqualityOp.EQUAL, c.operator)
        assertEquals(v("1.2.3"), c.version)
    }

    @Test
    fun `full version keeps pre release and build metadata`() {
        val c = assertIs<EqualityCondition>(d("1", "2", "3", "beta.1", "b5").toCondition())
        assertEquals("beta.1", c.version.preRelease)
        assertEquals("b5", c.version.buildMetadata)
    }

    @Test
    fun `full version with every operator`() {
        assertIs<EqualityCondition>(d("1", "2", "3").toCondition(EqualityOp.NOT_EQUAL)).let {
            assertEquals(EqualityOp.NOT_EQUAL, it.operator)
            assertEquals(v("1.2.3"), it.version)
        }
        LowerBoundOp.entries.forEach { op ->
            val c = assertIs<LowerBoundCondition>(d("1", "2", "3").toCondition(op))
            assertEquals(op, c.operator)
            assertEquals(v("1.2.3"), c.version)
        }
        UpperBoundOp.entries.forEach { op ->
            val c = assertIs<UpperBoundCondition>(d("1", "2", "3").toCondition(op))
            assertEquals(op, c.operator)
            assertEquals(v("1.2.3"), c.version)
        }
    }

    @Test
    fun `unknown operator type is rejected for a full version`() {
        val custom = object : Operator {}
        assertThrows<ConstraintFormatException> { d("1", "2", "3").toCondition(custom) }
    }

    @Test
    fun `major wildcard`() {
        listOf(LowerBoundOp.GREATER_THAN_OR_EQUAL, UpperBoundOp.LESS_THAN_OR_EQUAL, EqualityOp.EQUAL).forEach {
            assertEquals(Condition.greaterThanMin, d("*").toCondition(it))
        }
        listOf(LowerBoundOp.GREATER_THAN, UpperBoundOp.LESS_THAN, EqualityOp.NOT_EQUAL).forEach {
            val c = assertIs<UpperBoundCondition>(d("x").toCondition(it))
            assertEquals(UpperBoundOp.LESS_THAN, c.operator)
            assertEquals("0.0.0-", c.version.toString().take(6))
            assertFalse(c.isSatisfiedBy(v("0.0.0")))
            assertFalse(c.isSatisfiedBy(v("1.0.0")))
        }
    }

    @Test
    fun `major wildcard default operator is greater than min`() {
        val c = d("X").toCondition()
        assertEquals(Condition.greaterThanMin.operator, assertIs<LowerBoundCondition>(c).operator)
        assertEquals(Version.min, c.version)
    }

    @Test
    fun `minor wildcard yields a major range`() {
        val c = assertIs<RangeCondition>(d("1").toCondition())
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.start.operator)
        assertEquals(v("1.0.0"), c.start.version)
        assertEquals(UpperBoundOp.LESS_THAN, c.end.operator)
        assertEquals("2.0.0-0", c.end.version.toString())
        assertEquals(c.start.version, assertIs<RangeCondition>(d("1", "x").toCondition()).start.version)
        assertEquals("2.0.0-0", assertIs<RangeCondition>(d("1", "*", "*").toCondition()).end.version.toString())
    }

    @Test
    fun `minor wildcard carries pre release and build metadata into the lower bound`() {
        val c = assertIs<RangeCondition>(d("1", "x", "x", "rc", "b").toCondition())
        assertEquals("rc", c.start.version.preRelease)
        assertEquals("b", c.start.version.buildMetadata)
    }

    @Test
    fun `patch wildcard yields a minor range`() {
        val c = assertIs<RangeCondition>(d("1", "2").toCondition())
        assertEquals(v("1.2.0"), c.start.version)
        assertEquals("1.3.0-0", c.end.version.toString())
        assertEquals(UpperBoundOp.LESS_THAN, c.end.operator)
        assertEquals("1.3.0-0", assertIs<RangeCondition>(d("1", "2", "x").toCondition()).end.version.toString())
        assertEquals(v("1.2.0"), assertIs<RangeCondition>(d("1", "2", "*").toCondition()).start.version)
    }

    @Test
    fun `wildcard ranges ignore the operator`() {
        val e = assertIs<RangeCondition>(d("1", "2").toCondition(UpperBoundOp.LESS_THAN))
        assertEquals(v("1.2.0"), e.start.version)
        assertEquals("1.3.0-0", e.end.version.toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.0.0", "1.2.5", "1.2.999"])
    fun `patch wildcard range matches only within the minor`(candidate: String) {
        assertTrue(d("1", "2").toCondition().isSatisfiedBy(v(candidate)) == (candidate.startsWith("1.2.")))
    }

    @Test
    fun `patch wildcard range excludes neighbours`() {
        val c = d("1", "2").toCondition()
        assertFalse(c.isSatisfiedBy(v("1.1.9")))
        assertFalse(c.isSatisfiedBy(v("1.3.0")))
        assertFalse(c.isSatisfiedBy(v("1.3.0-alpha")))
        assertTrue(c.isSatisfiedBy(v("1.2.0")))
    }

    @Test
    fun `non numeric major with no wildcard throws on toCondition`() {
        assertThrows<ConstraintFormatException> { d("abc", "1", "2").toCondition() }
        assertThrows<ConstraintFormatException> { d("abc").toCondition() }
        assertThrows<ConstraintFormatException> { d("1", "abc").toCondition() }
    }
}
