package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class VersionDescriptorTest {
    private fun v(s: String) = Version.parse(s)

    @Test
    fun toStringFormats() {
        assertEquals("1", VersionDescriptor("1", null, null).toString())
        assertEquals("1.2", VersionDescriptor("1", "2", null).toString())
        assertEquals("1.2.3", VersionDescriptor("1", "2", "3").toString())
        assertEquals("1.2.3-beta", VersionDescriptor("1", "2", "3", "beta").toString())
        assertEquals("1.2.3+b1", VersionDescriptor("1", "2", "3", null, "b1").toString())
        assertEquals("1.2.3-beta+b1", VersionDescriptor("1", "2", "3", "beta", "b1").toString())
    }

    @Test
    fun wildcardFlags() {
        for (w in listOf("*", "x", "X")) {
            assertTrue(VersionDescriptor(w, null, null).isMajorWildcard)
            assertTrue(VersionDescriptor(w, null, null).isWildcard)
            assertTrue(VersionDescriptor("1", w, null).isMinorWildcard)
            assertTrue(VersionDescriptor("1", "2", w).isPatchWildcard)
            assertTrue(VersionDescriptor("1", "2", w).isWildcard)
        }
        val full = VersionDescriptor("1", "2", "3")
        assertFalse(full.isMajorWildcard)
        assertFalse(full.isMinorWildcard)
        assertFalse(full.isPatchWildcard)
        assertFalse(full.isWildcard)
        // missing parts count as wildcards
        assertTrue(VersionDescriptor("1", null, null).isMinorWildcard)
        assertTrue(VersionDescriptor("1", "2", null).isPatchWildcard)
        assertFalse(VersionDescriptor("1", "2", null).isMinorWildcard)
    }

    @Test
    fun numberAccessors() {
        val d = VersionDescriptor("1", "2", "3")
        assertEquals(1, d.major)
        assertEquals(2, d.minor)
        assertEquals(3, d.patch)
    }

    @Test
    fun numberAccessorsThrowOnInvalid() {
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("x", "2", "3").major }
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", null, "3").minor }
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "x", "3").minor }
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "2", null).patch }
        val e = assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "2", "*").patch }
        assertEquals("Invalid PATCH number in: 1.2.*", e.message)
        assertEquals("Invalid MAJOR number in: *", assertFailsWith<ConstraintFormatException> { VersionDescriptor("*", null, null).major }.message)
        assertEquals("Invalid MINOR number in: 1", assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", null, null).minor }.message)
    }

    @Test
    fun majorWildcardConditions() {
        for (op in listOf(LowerBoundOp.GREATER_THAN, UpperBoundOp.LESS_THAN, EqualityOp.NOT_EQUAL)) {
            val c = VersionDescriptor("*", null, null).toCondition(op)
            assertIs<UpperBoundCondition>(c)
            assertEquals(UpperBoundOp.LESS_THAN, c.operator)
            assertEquals("0.0.0-0", c.version.toString())
        }
        for (op in listOf(EqualityOp.EQUAL, LowerBoundOp.GREATER_THAN_OR_EQUAL, UpperBoundOp.LESS_THAN_OR_EQUAL)) {
            val c = VersionDescriptor("x", null, null).toCondition(op)
            assertEquals(Condition.greaterThanMin, c)
        }
        assertEquals(Condition.greaterThanMin, VersionDescriptor("X", null, null).toCondition())
    }

    @Test
    fun minorWildcardCondition() {
        val c = VersionDescriptor("1", "x", null).toCondition()
        assertIs<RangeCondition>(c)
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.start.operator)
        assertEquals(v("1.0.0"), c.start.version)
        assertEquals(UpperBoundOp.LESS_THAN, c.end.operator)
        assertEquals("2.0.0-0", c.end.version.toString())
        val c2 = VersionDescriptor("1", null, null).toCondition(LowerBoundOp.GREATER_THAN)
        assertIs<RangeCondition>(c2)
    }

    @Test
    fun patchWildcardCondition() {
        val c = VersionDescriptor("1", "2", "*").toCondition()
        assertIs<RangeCondition>(c)
        assertEquals(v("1.2.0"), c.start.version)
        assertEquals("1.3.0-0", c.end.version.toString())
        val c2 = VersionDescriptor("1", "2", null).toCondition()
        assertIs<RangeCondition>(c2)
        assertEquals("1.3.0-0", c2.end.version.toString())
    }

    @Test
    fun wildcardKeepsPreReleaseAndBuild() {
        val c = VersionDescriptor("1", "x", null, "beta", "b1").toCondition()
        assertIs<RangeCondition>(c)
        assertEquals("1.0.0-beta+b1", c.start.version.toString())
    }

    @Test
    fun exactConditionsByOperatorType() {
        val d = VersionDescriptor("1", "2", "3", "rc", "b")
        val eq = d.toCondition()
        assertIs<EqualityCondition>(eq)
        assertEquals(EqualityOp.EQUAL, eq.operator)
        assertEquals("1.2.3-rc+b", eq.version.toString())

        val ne = d.toCondition(EqualityOp.NOT_EQUAL)
        assertIs<EqualityCondition>(ne)
        assertEquals(EqualityOp.NOT_EQUAL, ne.operator)

        val lb = d.toCondition(LowerBoundOp.GREATER_THAN)
        assertIs<LowerBoundCondition>(lb)
        assertEquals(LowerBoundOp.GREATER_THAN, lb.operator)
        assertEquals("1.2.3-rc+b", lb.version.toString())

        val ub = d.toCondition(UpperBoundOp.LESS_THAN_OR_EQUAL)
        assertIs<UpperBoundCondition>(ub)
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, ub.operator)
    }

    @Test
    fun unknownOperatorTypeThrows() {
        val custom = object : Operator {}
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "2", "3").toCondition(custom) }
    }

    @Test
    fun dataClassBehaviour() {
        val a = VersionDescriptor("1", "2", "3")
        assertEquals(a, a.copy())
        assertEquals(a.hashCode(), a.copy().hashCode())
        assertEquals("1", a.component1())
    }
}
