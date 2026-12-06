package io.github.z4kn4fein.semver.constraints

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertSame

class OpTest {
    @Test
    fun `toString gives the symbol`() {
        assertEquals("=", EqualityOp.EQUAL.toString())
        assertEquals("!=", EqualityOp.NOT_EQUAL.toString())
        assertEquals(">", LowerBoundOp.GREATER_THAN.toString())
        assertEquals(">=", LowerBoundOp.GREATER_THAN_OR_EQUAL.toString())
        assertEquals("<", UpperBoundOp.LESS_THAN.toString())
        assertEquals("<=", UpperBoundOp.LESS_THAN_OR_EQUAL.toString())
    }

    @Test
    fun `enums have the expected entries`() {
        assertEquals(listOf(EqualityOp.EQUAL, EqualityOp.NOT_EQUAL), EqualityOp.entries)
        assertEquals(listOf(LowerBoundOp.GREATER_THAN, LowerBoundOp.GREATER_THAN_OR_EQUAL), LowerBoundOp.entries)
        assertEquals(listOf(UpperBoundOp.LESS_THAN, UpperBoundOp.LESS_THAN_OR_EQUAL), UpperBoundOp.entries)
        assertSame(EqualityOp.EQUAL, EqualityOp.valueOf("EQUAL"))
    }

    @Test
    fun `all ops implement Operator`() {
        val ops: List<Operator> = EqualityOp.entries + LowerBoundOp.entries + UpperBoundOp.entries
        assertEquals(6, ops.size)
        assertEquals(6, ops.map { it.toString() }.toSet().size)
    }

    @ParameterizedTest
    @CsvSource(
        "'', EQUAL",
        "=, EQUAL",
        "!=, NOT_EQUAL",
        ">, GREATER_THAN",
        ">=, GREATER_THAN_OR_EQUAL",
        "=>, GREATER_THAN_OR_EQUAL",
        "<, LESS_THAN",
        "<=, LESS_THAN_OR_EQUAL",
        "=<, LESS_THAN_OR_EQUAL",
    )
    fun `string to operator`(text: String, expected: String) {
        assertEquals(expected, (text.toOperator() as Enum<*>).name)
    }

    @Test
    fun `string to operator returns the right enum type`() {
        assertSame(EqualityOp.EQUAL, "=".toOperator())
        assertSame(EqualityOp.NOT_EQUAL, "!=".toOperator())
        assertSame(LowerBoundOp.GREATER_THAN, ">".toOperator())
        assertSame(LowerBoundOp.GREATER_THAN_OR_EQUAL, ">=".toOperator())
        assertSame(UpperBoundOp.LESS_THAN, "<".toOperator())
        assertSame(UpperBoundOp.LESS_THAN_OR_EQUAL, "<=".toOperator())
    }

    @ParameterizedTest
    @ValueSource(strings = ["==", "<>", "=!", "~", "^", "!", " ", "> ", "=>=", "gt", "=="])
    fun `unknown operators throw`(text: String) {
        val ex = assertThrows<ConstraintFormatException> { text.toOperator() }
        assertEquals("Invalid operator: $text", ex.message)
    }
}
