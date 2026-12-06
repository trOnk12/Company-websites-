package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.toVersion
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ConditionBuilderTests {
    private val operatorBuilder = OperatorConditionBuilder()
    private val tilde = TildeConditionBuilder()
    private val caret = CaretConditionBuilder()

    private fun d(
        major: String,
        minor: String? = null,
        patch: String? = null,
        pre: String? = null,
        build: String? = null,
    ) = VersionDescriptor(major, minor, patch, pre, build)

    // Renders a condition the way Constraint would print it.
    private fun show(c: Condition): String = DefaultFormatter().formatCondition(c)

    @Test
    fun `accepted operators`() {
        assertContentEquals(arrayOf("=", "!=", "", ">", ">=", "=>", "<", "<=", "=<"), operatorBuilder.acceptedOperators)
        assertContentEquals(arrayOf("~>", "~"), tilde.acceptedOperators)
        assertContentEquals(arrayOf("^"), caret.acceptedOperators)
    }

    // ---- operator builder ----

    @Test
    fun `operator builder equal on a full version gives an inclusive point range`() {
        val r = assertIs<RangeCondition>(operatorBuilder.buildCondition("=", d("1", "2", "3")))
        assertEquals(">=1.2.3 <=1.2.3", show(r))
        assertEquals(">=1.2.3 <=1.2.3", show(operatorBuilder.buildCondition("", d("1", "2", "3"))))
    }

    @Test
    fun `operator builder not equal on a full version gives a split`() {
        val n = assertIs<NonIntersectingRangeCondition>(operatorBuilder.buildCondition("!=", d("1", "2", "3")))
        assertEquals(LowerBoundOp.GREATER_THAN, n.lower.operator)
        assertEquals(UpperBoundOp.LESS_THAN, n.upper.operator)
        assertEquals("1.2.3", n.lower.version.toString())
        assertEquals("1.2.3", n.upper.version.toString())
    }

    @ParameterizedTest
    @CsvSource(
        ">, >1.2.3",
        ">=, >=1.2.3",
        "=>, >=1.2.3",
        "<, <1.2.3",
        "<=, <=1.2.3",
        "=<, <=1.2.3",
    )
    fun `operator builder bound operators on a full version`(
        op: String,
        expected: String,
    ) {
        assertEquals(expected, show(operatorBuilder.buildCondition(op, d("1", "2", "3"))))
    }

    @ParameterizedTest
    @CsvSource(
        "=, '>=1.2.0 <1.3.0-0'",
        ">, '>=1.3.0-0'",
        ">=, '>=1.2.0'",
        "<, '<1.2.0'",
        "<=, '<1.3.0-0'",
    )
    fun `operator builder with a patch wildcard`(
        op: String,
        expected: String,
    ) {
        assertEquals(expected, show(operatorBuilder.buildCondition(op, d("1", "2", "x"))))
    }

    @Test
    fun `operator builder not equal with a patch wildcard`() {
        val n = assertIs<NonIntersectingRangeCondition>(operatorBuilder.buildCondition("!=", d("1", "2", "x")))
        assertEquals("1.3.0-0", n.lower.version.toString())
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, n.lower.operator)
        assertEquals("1.2.0", n.upper.version.toString())
        assertEquals(UpperBoundOp.LESS_THAN, n.upper.operator)
        assertTrue(n.isSatisfiedBy("1.1.9".toVersion()))
        assertTrue(n.isSatisfiedBy("1.3.0".toVersion()))
        assertFalse(n.isSatisfiedBy("1.2.5".toVersion()))
    }

    @ParameterizedTest
    @CsvSource(
        "=, '>=1.0.0 <2.0.0-0'",
        ">=, '>=1.0.0'",
        "<, '<1.0.0'",
        "<=, '<2.0.0-0'",
        ">, '>=2.0.0-0'",
    )
    fun `operator builder with a minor wildcard`(
        op: String,
        expected: String,
    ) {
        assertEquals(expected, show(operatorBuilder.buildCondition(op, d("1", "x", "x"))))
    }

    @Test
    fun `operator builder with a major wildcard`() {
        assertTrue(operatorBuilder.buildCondition("=", d("*")) === Condition.greaterThanMin)
        assertTrue(operatorBuilder.buildCondition(">=", d("*")) === Condition.greaterThanMin)
        assertTrue(operatorBuilder.buildCondition("<=", d("x")) === Condition.greaterThanMin)
        assertEquals("<0.0.0-0", show(operatorBuilder.buildCondition("<", d("*"))))
        assertEquals("<0.0.0-0", show(operatorBuilder.buildCondition(">", d("*"))))
    }

    @Test
    fun `operator builder rejects unknown operator`() {
        assertFailsWith<ConstraintFormatException> { operatorBuilder.buildCondition("~", d("1", "2", "3")) }
    }

    // ---- tilde builder ----

    @ParameterizedTest
    @CsvSource(
        "1, 2, 3, '>=1.2.3 <1.3.0-0'",
        "1, 2, 0, '>=1.2.0 <1.3.0-0'",
        "0, 2, 3, '>=0.2.3 <0.3.0-0'",
        "0, 0, 3, '>=0.0.3 <0.1.0-0'",
        "0, 0, 0, '>=0.0.0 <0.1.0-0'",
    )
    fun `tilde on a full version allows patch changes`(
        major: String,
        minor: String,
        patch: String,
        expected: String,
    ) {
        assertEquals(expected, show(tilde.buildCondition("~", d(major, minor, patch))))
        assertEquals(expected, show(tilde.buildCondition("~>", d(major, minor, patch))))
    }

    @Test
    fun `tilde keeps pre-release and build metadata on the start`() {
        val r = assertIs<RangeCondition>(tilde.buildCondition("~", d("1", "2", "3", "beta.1", "b5")))
        assertEquals("1.2.3-beta.1+b5", r.start.version.toString())
        assertEquals("1.3.0-0", r.end.version.toString())
    }

    @Test
    fun `tilde with wildcards behaves like the plain wildcard`() {
        assertEquals(">=1.2.0 <1.3.0-0", show(tilde.buildCondition("~", d("1", "2", "x"))))
        assertEquals(">=1.2.0 <1.3.0-0", show(tilde.buildCondition("~", d("1", "2"))))
        assertEquals(">=1.0.0 <2.0.0-0", show(tilde.buildCondition("~", d("1", "x", "x"))))
        assertEquals(">=1.0.0 <2.0.0-0", show(tilde.buildCondition("~>", d("1"))))
        assertTrue(tilde.buildCondition("~", d("*")) === Condition.greaterThanMin)
    }

    @Test
    fun `tilde range edges`() {
        val c = tilde.buildCondition("~", d("1", "2", "3"))
        assertFalse(c.isSatisfiedBy("1.2.2".toVersion()))
        assertTrue(c.isSatisfiedBy("1.2.3".toVersion()))
        assertTrue(c.isSatisfiedBy("1.2.99".toVersion()))
        assertFalse(c.isSatisfiedBy("1.3.0".toVersion()))
        assertFalse(c.isSatisfiedBy("1.3.0-alpha".toVersion()))
    }

    // ---- caret builder ----

    @ParameterizedTest
    @CsvSource(
        "1, 2, 3, '>=1.2.3 <2.0.0-0'",
        "1, 0, 0, '>=1.0.0 <2.0.0-0'",
        "0, 2, 3, '>=0.2.3 <0.3.0-0'",
        "0, 0, 3, '>=0.0.3 <0.0.4-0'",
        "0, 0, 0, '>=0.0.0 <0.0.1-0'",
        "0, 1, 0, '>=0.1.0 <0.2.0-0'",
    )
    fun `caret on a full version`(
        major: String,
        minor: String,
        patch: String,
        expected: String,
    ) {
        assertEquals(expected, show(caret.buildCondition("^", d(major, minor, patch))))
    }

    @Test
    fun `caret keeps pre-release and build metadata on the start`() {
        val r = assertIs<RangeCondition>(caret.buildCondition("^", d("1", "2", "3", "rc.1", "b")))
        assertEquals("1.2.3-rc.1+b", r.start.version.toString())
        assertEquals("2.0.0-0", r.end.version.toString())
    }

    @Test
    fun `caret with major wildcard matches everything`() {
        assertTrue(caret.buildCondition("^", d("*")) === Condition.greaterThanMin)
        assertTrue(caret.buildCondition("^", d("x", "1", "1")) === Condition.greaterThanMin)
    }

    @Test
    fun `caret with a minor wildcard`() {
        assertEquals(">=0.0.0 <1.0.0-0", show(caret.buildCondition("^", d("0", "x", "x"))))
        assertEquals(">=0.0.0 <1.0.0-0", show(caret.buildCondition("^", d("0"))))
        assertEquals(">=1.0.0 <2.0.0-0", show(caret.buildCondition("^", d("1", "x", "x"))))
        assertEquals(">=5.0.0 <6.0.0-0", show(caret.buildCondition("^", d("5"))))
    }

    @Test
    fun `caret with a patch wildcard`() {
        assertEquals(">=0.0.0 <0.1.0-0", show(caret.buildCondition("^", d("0", "0", "x"))))
        assertEquals(">=0.0.0 <0.1.0-0", show(caret.buildCondition("^", d("0", "0"))))
        assertEquals(">=1.2.0 <2.0.0-0", show(caret.buildCondition("^", d("1", "2", "x"))))
        assertEquals(">=0.2.0 <0.3.0-0", show(caret.buildCondition("^", d("0", "2", "x"))))
    }

    @Test
    fun `caret range edges for 0 0 x versions`() {
        val c = caret.buildCondition("^", d("0", "0", "3"))
        assertTrue(c.isSatisfiedBy("0.0.3".toVersion()))
        assertFalse(c.isSatisfiedBy("0.0.4".toVersion()))
        assertFalse(c.isSatisfiedBy("0.0.2".toVersion()))
    }
}
