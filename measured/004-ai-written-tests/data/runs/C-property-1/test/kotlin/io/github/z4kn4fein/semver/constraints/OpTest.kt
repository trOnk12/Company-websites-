package io.github.z4kn4fein.semver.constraints

import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class OpTest {
    @Test
    fun equalityOpStrings() {
        assertEquals("=", EqualityOp.EQUAL.toString())
        assertEquals("!=", EqualityOp.NOT_EQUAL.toString())
    }

    @Test
    fun lowerBoundOpStrings() {
        assertEquals(">", LowerBoundOp.GREATER_THAN.toString())
        assertEquals(">=", LowerBoundOp.GREATER_THAN_OR_EQUAL.toString())
    }

    @Test
    fun upperBoundOpStrings() {
        assertEquals("<", UpperBoundOp.LESS_THAN.toString())
        assertEquals("<=", UpperBoundOp.LESS_THAN_OR_EQUAL.toString())
    }

    @Test
    fun enumsHaveExpectedEntries() {
        assertEquals(2, EqualityOp.entries.size)
        assertEquals(2, LowerBoundOp.entries.size)
        assertEquals(2, UpperBoundOp.entries.size)
    }

    @ParameterizedTest
    @CsvSource(
        "=,EQUAL",
        "'',EQUAL",
        "!=,NOT_EQUAL",
    )
    fun equalityOperatorsAreParsed(
        text: String,
        expected: EqualityOp,
    ) {
        assertEquals(expected, text.toOperator())
    }

    @ParameterizedTest
    @CsvSource(
        ">,GREATER_THAN",
        ">=,GREATER_THAN_OR_EQUAL",
        "=>,GREATER_THAN_OR_EQUAL",
    )
    fun lowerOperatorsAreParsed(
        text: String,
        expected: LowerBoundOp,
    ) {
        assertEquals(expected, text.toOperator())
    }

    @ParameterizedTest
    @CsvSource(
        "<,LESS_THAN",
        "<=,LESS_THAN_OR_EQUAL",
        "=<,LESS_THAN_OR_EQUAL",
    )
    fun upperOperatorsAreParsed(
        text: String,
        expected: UpperBoundOp,
    ) {
        assertEquals(expected, text.toOperator())
    }

    @ParameterizedTest
    @ValueSource(strings = ["==", "~", "^", "<>", " ", "=>=", "!", "> ", "x", "<<"])
    fun invalidOperatorsThrow(text: String) {
        val ex = assertFailsWith<ConstraintFormatException> { text.toOperator() }
        assertEquals("Invalid operator: $text", ex.message)
    }

    @Test
    fun operatorStringRoundTripsForEveryEnumEntry() {
        val all: List<Operator> = EqualityOp.entries + LowerBoundOp.entries + UpperBoundOp.entries
        for (op in all) {
            assertEquals(op, op.toString().toOperator())
        }
    }

    @Test
    fun operatorKinds() {
        assertIs<EqualityOp>("!=".toOperator())
        assertIs<LowerBoundOp>(">".toOperator())
        assertIs<UpperBoundOp>("<".toOperator())
    }

    @Test
    fun anyStringOutsideTheKnownSetIsRejected() =
        runBlocking {
            val known = setOf("=", "", "!=", ">", "<", ">=", "=>", "<=", "=<")
            checkAll(Arb.string(0..6)) { text ->
                if (text in known) {
                    text.toOperator() // must not throw
                } else {
                    val ex = runCatching { text.toOperator() }.exceptionOrNull()
                    (ex is ConstraintFormatException) shouldBe true
                }
            }
        }
}
