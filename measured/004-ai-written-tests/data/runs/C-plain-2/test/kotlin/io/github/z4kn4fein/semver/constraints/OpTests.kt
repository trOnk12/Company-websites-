package io.github.z4kn4fein.semver.constraints

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class OpTests {
    @Test
    fun `operators render their symbols`() {
        assertEquals("=", EqualityOp.EQUAL.toString())
        assertEquals("!=", EqualityOp.NOT_EQUAL.toString())
        assertEquals(">", LowerBoundOp.GREATER_THAN.toString())
        assertEquals(">=", LowerBoundOp.GREATER_THAN_OR_EQUAL.toString())
        assertEquals("<", UpperBoundOp.LESS_THAN.toString())
        assertEquals("<=", UpperBoundOp.LESS_THAN_OR_EQUAL.toString())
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
    fun `string converts to operator`(
        input: String,
        expectedName: String,
    ) {
        val op = input.toOperator()
        assertEquals(expectedName, (op as Enum<*>).name)
    }

    @Test
    fun `string converts to the right operator family`() {
        assertIs<EqualityOp>("=".toOperator())
        assertIs<EqualityOp>("!=".toOperator())
        assertIs<LowerBoundOp>(">".toOperator())
        assertIs<LowerBoundOp>("=>".toOperator())
        assertIs<UpperBoundOp>("<".toOperator())
        assertIs<UpperBoundOp>("=<".toOperator())
    }

    @ParameterizedTest
    @CsvSource("==", "~", "^", "!", "<>", "> =", "=!", "x")
    fun `invalid operator string throws`(input: String) {
        val ex = assertFailsWith<ConstraintFormatException> { input.toOperator() }
        assertEquals("Invalid operator: $input", ex.message)
    }
}
