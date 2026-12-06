package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.toVersion
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class VersionDescriptorTests {
    @Test
    fun `toString joins the present parts`() {
        assertEquals("1", VersionDescriptor("1", null, null).toString())
        assertEquals("1.2", VersionDescriptor("1", "2", null).toString())
        assertEquals("1.2.3", VersionDescriptor("1", "2", "3").toString())
        assertEquals("1.2.3-beta.1", VersionDescriptor("1", "2", "3", "beta.1").toString())
        assertEquals("1.2.3+build", VersionDescriptor("1", "2", "3", null, "build").toString())
        assertEquals("1.2.3-rc+b1", VersionDescriptor("1", "2", "3", "rc", "b1").toString())
        assertEquals("1.x.x", VersionDescriptor("1", "x", "x").toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["*", "x", "X"])
    fun `wildcard characters are recognised`(w: String) {
        assertTrue(VersionDescriptor(w, null, null).isMajorWildcard)
        assertTrue(VersionDescriptor("1", w, null).isMinorWildcard)
        assertTrue(VersionDescriptor("1", "2", w).isPatchWildcard)
        assertTrue(VersionDescriptor("1", "2", w).isWildcard)
    }

    @Test
    fun `numbers and other letters are not wildcards`() {
        val d = VersionDescriptor("1", "2", "3")
        assertFalse(d.isMajorWildcard)
        assertFalse(d.isMinorWildcard)
        assertFalse(d.isPatchWildcard)
        assertFalse(d.isWildcard)
        assertFalse(VersionDescriptor("y", "2", "3").isMajorWildcard)
    }

    @Test
    fun `missing minor and patch count as wildcards`() {
        val d = VersionDescriptor("1", null, null)
        assertTrue(d.isMinorWildcard)
        assertTrue(d.isPatchWildcard)
        assertTrue(d.isWildcard)
        assertFalse(d.isMajorWildcard)
        assertTrue(VersionDescriptor("1", "2", null).isPatchWildcard)
        assertFalse(VersionDescriptor("1", "2", null).isMinorWildcard)
    }

    @Test
    fun `numeric accessors parse the strings`() {
        val d = VersionDescriptor("10", "20", "30")
        assertEquals(10, d.major)
        assertEquals(20, d.minor)
        assertEquals(30, d.patch)
    }

    @Test
    fun `non numeric accessors throw with the descriptor in the message`() {
        val d = VersionDescriptor("x", "y", "z")
        assertEquals("Invalid MAJOR number in: x.y.z", assertFailsWith<ConstraintFormatException> { d.major }.message)
        assertEquals("Invalid MINOR number in: x.y.z", assertFailsWith<ConstraintFormatException> { d.minor }.message)
        assertEquals("Invalid PATCH number in: x.y.z", assertFailsWith<ConstraintFormatException> { d.patch }.message)
    }

    @Test
    fun `missing minor or patch throws`() {
        val d = VersionDescriptor("1", null, null)
        assertFailsWith<ConstraintFormatException> { d.minor }
        assertFailsWith<ConstraintFormatException> { d.patch }
    }

    @Test
    fun `overflowing numbers throw`() {
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("99999999999", "0", "0").major }
    }

    @Test
    fun `data class equality`() {
        assertEquals(VersionDescriptor("1", "2", "3"), VersionDescriptor("1", "2", "3"))
        assertEquals(VersionDescriptor("1", "2", "3", "a", "b").hashCode(), VersionDescriptor("1", "2", "3", "a", "b").hashCode())
        assertTrue(VersionDescriptor("1", "2", "3") != VersionDescriptor("1", "2", "4"))
    }

    @ParameterizedTest
    @CsvSource("=", "!=", ">", ">=", "<", "<=")
    fun `full version builds a condition for each operator`(op: String) {
        val operator = op.toOperator()
        val cond = VersionDescriptor("1", "2", "3", "rc.1", "b").toCondition(operator)
        val oc = assertIs<OperatorCondition>(cond)
        assertEquals(operator, oc.operator)
        assertEquals("1.2.3-rc.1+b", oc.version.toString())
        when (operator) {
            is EqualityOp -> assertIs<EqualityCondition>(cond)
            is LowerBoundOp -> assertIs<LowerBoundCondition>(cond)
            is UpperBoundOp -> assertIs<UpperBoundCondition>(cond)
        }
    }

    @Test
    fun `default operator is equal`() {
        val c = assertIs<EqualityCondition>(VersionDescriptor("1", "2", "3").toCondition())
        assertEquals(EqualityOp.EQUAL, c.operator)
    }

    @Test
    fun `unknown operator implementation is rejected`() {
        val custom = object : Operator {}
        val ex = assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "2", "3").toCondition(custom) }
        assertTrue(ex.message!!.startsWith("Invalid operator: "))
    }

    @Test
    fun `patch wildcard builds a minor range`() {
        val r = assertIs<RangeCondition>(VersionDescriptor("1", "2", "x").toCondition())
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, r.start.operator)
        assertEquals("1.2.0", r.start.version.toString())
        assertEquals(UpperBoundOp.LESS_THAN, r.end.operator)
        assertEquals("1.3.0-0", r.end.version.toString())
    }

    @Test
    fun `missing patch builds a minor range`() {
        val r = assertIs<RangeCondition>(VersionDescriptor("1", "2", null).toCondition())
        assertEquals("1.2.0", r.start.version.toString())
        assertEquals("1.3.0-0", r.end.version.toString())
    }

    @Test
    fun `minor wildcard builds a major range`() {
        val r = assertIs<RangeCondition>(VersionDescriptor("1", "x", "x").toCondition())
        assertEquals("1.0.0", r.start.version.toString())
        assertEquals("2.0.0-0", r.end.version.toString())
    }

    @Test
    fun `missing minor builds a major range`() {
        val r = assertIs<RangeCondition>(VersionDescriptor("3", null, null).toCondition())
        assertEquals("3.0.0", r.start.version.toString())
        assertEquals("4.0.0-0", r.end.version.toString())
    }

    @Test
    fun `wildcard range keeps pre-release and build on the start`() {
        val r = assertIs<RangeCondition>(VersionDescriptor("1", "2", "x", "beta", "meta").toCondition())
        assertEquals("1.2.0-beta+meta", r.start.version.toString())
    }

    @ParameterizedTest
    @CsvSource("=", ">=", "<=")
    fun `major wildcard with permissive operators matches everything`(op: String) {
        val c = VersionDescriptor("*", null, null).toCondition(op.toOperator())
        assertTrue(c === Condition.greaterThanMin)
    }

    @ParameterizedTest
    @CsvSource("!=", ">", "<")
    fun `major wildcard with exclusive operators matches nothing`(op: String) {
        val c = VersionDescriptor("x", null, null).toCondition(op.toOperator())
        val u = assertIs<UpperBoundCondition>(c)
        assertEquals(UpperBoundOp.LESS_THAN, u.operator)
        assertEquals("0.0.0-0", u.version.toString())
        listOf("0.0.0", "0.0.0-alpha", "1.0.0").forEach { assertFalse(c.isSatisfiedBy(it.toVersion())) }
    }

    @Test
    fun `non numeric major throws when building`() {
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("a", "1", "1").toCondition() }
    }

    @Test
    fun `wildcard condition matches versions inside the range only`() {
        val c = VersionDescriptor("1", "2", "x").toCondition()
        assertTrue(c.isSatisfiedBy(Version.parse("1.2.9")))
        assertFalse(c.isSatisfiedBy(Version.parse("1.3.0")))
        assertFalse(c.isSatisfiedBy(Version.parse("1.1.9")))
        assertFalse(c.isSatisfiedBy(Version.parse("1.3.0-0")))
    }
}
