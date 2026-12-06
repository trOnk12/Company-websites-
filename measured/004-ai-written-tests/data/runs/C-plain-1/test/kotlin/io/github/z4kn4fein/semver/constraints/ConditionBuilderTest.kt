package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.toVersion
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ConditionBuilderTest {
    private val operator = OperatorConditionBuilder()
    private val tilde = TildeConditionBuilder()
    private val caret = CaretConditionBuilder()

    private fun d(
        major: String,
        minor: String? = null,
        patch: String? = null,
        pre: String? = null,
        build: String? = null,
    ) = VersionDescriptor(major, minor, patch, pre, build)

    private fun v(s: String) = s.toVersion()

    private fun Condition.fmt(): String = DefaultFormatter().formatCondition(this)

    @Test
    fun `accepted operators`() {
        assertContentEquals(arrayOf("=", "!=", "", ">", ">=", "=>", "<", "<=", "=<"), operator.acceptedOperators)
        assertContentEquals(arrayOf("~>", "~"), tilde.acceptedOperators)
        assertContentEquals(arrayOf("^"), caret.acceptedOperators)
    }

    // ---------- Operator builder ----------

    @Test
    fun `operator builder with full versions`() {
        // equality becomes a [>=, <=] range that Constraint.parse turns back into an equality
        val r = assertIs<RangeCondition>(operator.buildCondition("", d("1", "2", "3")))
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, r.start.operator)
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, r.end.operator)
        assertEquals(v("1.2.3"), r.start.version)
        assertEquals(v("1.2.3"), r.end.version)
        assertIs<RangeCondition>(operator.buildCondition("=", d("1", "2", "3")))
        val ne = assertIs<NonIntersectingRangeCondition>(operator.buildCondition("!=", d("1", "2", "3")))
        assertEquals(LowerBoundOp.GREATER_THAN, ne.lower.operator)
        assertEquals(UpperBoundOp.LESS_THAN, ne.upper.operator)
        assertEquals(v("1.2.3"), ne.lower.version)
        assertEquals(v("1.2.3"), ne.upper.version)
    }

    @ParameterizedTest
    @CsvSource(
        ">, GreaterThan, '>1.2.3'",
        ">=, GreaterThanOrEqual, '>=1.2.3'",
        "=>, GreaterThanOrEqual, '>=1.2.3'",
        "<, LessThan, '<1.2.3'",
        "<=, LessThanOrEqual, '<=1.2.3'",
        "=<, LessThanOrEqual, '<=1.2.3'",
    )
    fun `operator builder with comparison operators and full versions`(op: String, name: String, expected: String) {
        val c = operator.buildCondition(op, d("1", "2", "3"))
        assertIs<BoundCondition>(c)
        assertEquals(expected, c.fmt(), name)
    }

    @Test
    fun `operator builder with patch wildcard`() {
        val x = d("1", "2")
        assertEquals(">=1.2.0 <1.3.0-0", operator.buildCondition("", x).fmt())
        assertEquals(">=1.2.0 <1.3.0-0", operator.buildCondition("=", x).fmt())
        assertEquals(">=1.2.0", operator.buildCondition(">=", x).fmt())
        assertEquals(">=1.3.0-0", operator.buildCondition(">", x).fmt())
        assertEquals("<1.2.0", operator.buildCondition("<", x).fmt())
        assertEquals("<1.3.0-0", operator.buildCondition("<=", x).fmt())
        val ne = assertIs<NonIntersectingRangeCondition>(operator.buildCondition("!=", x))
        assertEquals(">=1.3.0-0", ne.lower.let { "${it.operator}${it.version}" })
        assertEquals("<1.2.0", ne.upper.let { "${it.operator}${it.version}" })
    }

    @Test
    fun `operator builder with minor wildcard`() {
        val x = d("1")
        assertEquals(">=1.0.0 <2.0.0-0", operator.buildCondition("", x).fmt())
        assertEquals(">=1.0.0", operator.buildCondition(">=", x).fmt())
        assertEquals(">=2.0.0-0", operator.buildCondition(">", x).fmt())
        assertEquals("<1.0.0", operator.buildCondition("<", x).fmt())
        assertEquals("<2.0.0-0", operator.buildCondition("<=", x).fmt())
        assertIs<NonIntersectingRangeCondition>(operator.buildCondition("!=", x))
    }

    @Test
    fun `operator builder with major wildcard`() {
        assertEquals(">=0.0.0", operator.buildCondition("", d("*")).fmt())
        assertEquals(">=0.0.0", operator.buildCondition(">=", d("x")).fmt())
        assertEquals(">=0.0.0", operator.buildCondition("<=", d("X")).fmt())
        listOf(">", "<", "!=").forEach {
            val c = operator.buildCondition(it, d("*"))
            val u = assertIs<UpperBoundCondition>(c)
            assertEquals(UpperBoundOp.LESS_THAN, u.operator)
            assertFalse(u.isSatisfiedBy(v("0.0.0")))
        }
    }

    @Test
    fun `operator builder rejects unknown operators`() {
        assertThrows<ConstraintFormatException> { operator.buildCondition("==", d("1", "2", "3")) }
        assertThrows<ConstraintFormatException> { operator.buildCondition("~", d("1", "2", "3")) }
    }

    @Test
    fun `operator builder keeps pre release and metadata`() {
        val c = assertIs<LowerBoundCondition>(operator.buildCondition(">=", d("1", "2", "3", "alpha", "m")))
        assertEquals("alpha", c.version.preRelease)
        assertEquals("m", c.version.buildMetadata)
    }

    // ---------- Tilde builder ----------

    @Test
    fun `tilde full version`() {
        assertEquals(">=1.2.3 <1.3.0-0", tilde.buildCondition("~", d("1", "2", "3")).fmt())
        assertEquals(">=1.2.3 <1.3.0-0", tilde.buildCondition("~>", d("1", "2", "3")).fmt())
        assertEquals(">=0.0.3 <0.1.0-0", tilde.buildCondition("~", d("0", "0", "3")).fmt())
        assertEquals(">=1.2.3-beta.2 <1.3.0-0", tilde.buildCondition("~", d("1", "2", "3", "beta.2")).fmt())
    }

    @Test
    fun `tilde with wildcards uses the wildcard range`() {
        assertEquals(">=1.2.0 <1.3.0-0", tilde.buildCondition("~", d("1", "2")).fmt())
        assertEquals(">=1.2.0 <1.3.0-0", tilde.buildCondition("~", d("1", "2", "x")).fmt())
        assertEquals(">=1.0.0 <2.0.0-0", tilde.buildCondition("~", d("1")).fmt())
        assertEquals(">=1.0.0 <2.0.0-0", tilde.buildCondition("~", d("1", "*", "*")).fmt())
        assertEquals(">=0.0.0", tilde.buildCondition("~", d("*")).fmt())
    }

    @ParameterizedTest
    @CsvSource("1.2.3, 1.2.3", "1.2.3, 1.2.99", "1.2.3, 1.2.4-alpha")
    fun `tilde includes patch increases`(base: String, candidate: String) {
        val parts = base.split(".")
        val c = tilde.buildCondition("~", d(parts[0], parts[1], parts[2]))
        assertTrue(c.isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `tilde excludes next minor prereleases`() {
        val c = tilde.buildCondition("~", d("1", "2", "3"))
        assertFalse(c.isSatisfiedBy(v("1.3.0-alpha")))
        assertFalse(c.isSatisfiedBy(v("1.3.0")))
        assertFalse(c.isSatisfiedBy(v("1.2.2")))
    }

    // ---------- Caret builder ----------

    @ParameterizedTest
    @CsvSource(
        "1, 2, 3, '>=1.2.3 <2.0.0-0'",
        "1, 0, 0, '>=1.0.0 <2.0.0-0'",
        "0, 2, 3, '>=0.2.3 <0.3.0-0'",
        "0, 2, 0, '>=0.2.0 <0.3.0-0'",
        "0, 0, 3, '>=0.0.3 <0.0.4-0'",
        "0, 0, 0, '>=0.0.0 <0.0.1-0'",
    )
    fun `caret full versions`(major: String, minor: String, patch: String, expected: String) {
        assertEquals(expected, caret.buildCondition("^", d(major, minor, patch)).fmt())
    }

    @Test
    fun `caret with pre release`() {
        assertEquals(">=1.2.3-beta.2 <2.0.0-0", caret.buildCondition("^", d("1", "2", "3", "beta.2")).fmt())
    }

    @Test
    fun `caret with wildcards`() {
        assertEquals(">=0.0.0", caret.buildCondition("^", d("*")).fmt())
        assertEquals(">=0.0.0 <1.0.0-0", caret.buildCondition("^", d("0")).fmt())
        assertEquals(">=0.0.0 <1.0.0-0", caret.buildCondition("^", d("0", "x")).fmt())
        assertEquals(">=1.0.0 <2.0.0-0", caret.buildCondition("^", d("1")).fmt())
        assertEquals(">=1.0.0 <2.0.0-0", caret.buildCondition("^", d("1", "x", "x")).fmt())
        assertEquals(">=0.0.0 <0.1.0-0", caret.buildCondition("^", d("0", "0")).fmt())
        assertEquals(">=0.0.0 <0.1.0-0", caret.buildCondition("^", d("0", "0", "x")).fmt())
        assertEquals(">=0.2.0 <0.3.0-0", caret.buildCondition("^", d("0", "2")).fmt())
        assertEquals(">=0.2.0 <0.3.0-0", caret.buildCondition("^", d("0", "2", "*")).fmt())
        assertEquals(">=1.2.0 <2.0.0-0", caret.buildCondition("^", d("1", "2")).fmt())
        assertEquals(">=1.2.0 <2.0.0-0", caret.buildCondition("^", d("1", "2", "x")).fmt())
    }

    @Test
    fun `caret behaviour near boundaries`() {
        val c = caret.buildCondition("^", d("1", "2", "3"))
        assertTrue(c.isSatisfiedBy(v("1.2.3")))
        assertTrue(c.isSatisfiedBy(v("1.99.0")))
        assertFalse(c.isSatisfiedBy(v("2.0.0-alpha")))
        assertFalse(c.isSatisfiedBy(v("2.0.0")))
        assertFalse(c.isSatisfiedBy(v("1.2.2")))
        val zero = caret.buildCondition("^", d("0", "0", "3"))
        assertTrue(zero.isSatisfiedBy(v("0.0.3")))
        assertFalse(zero.isSatisfiedBy(v("0.0.4")))
        assertFalse(zero.isSatisfiedBy(v("0.1.0")))
    }
}
