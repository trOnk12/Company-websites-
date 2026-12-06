package io.github.z4kn4fein.semver.constraints

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OpTest {
    @Test
    fun operatorStrings() {
        assertEquals("=", EqualityOp.EQUAL.toString())
        assertEquals("!=", EqualityOp.NOT_EQUAL.toString())
        assertEquals(">", LowerBoundOp.GREATER_THAN.toString())
        assertEquals(">=", LowerBoundOp.GREATER_THAN_OR_EQUAL.toString())
        assertEquals("<", UpperBoundOp.LESS_THAN.toString())
        assertEquals("<=", UpperBoundOp.LESS_THAN_OR_EQUAL.toString())
    }

    @Test
    fun enumValues() {
        assertEquals(2, EqualityOp.values().size)
        assertEquals(2, LowerBoundOp.values().size)
        assertEquals(2, UpperBoundOp.values().size)
        assertEquals(EqualityOp.EQUAL, EqualityOp.valueOf("EQUAL"))
        assertEquals(LowerBoundOp.GREATER_THAN, LowerBoundOp.valueOf("GREATER_THAN"))
        assertEquals(UpperBoundOp.LESS_THAN, UpperBoundOp.valueOf("LESS_THAN"))
    }

    @Test
    fun toOperatorMapsKnownStrings() {
        assertEquals(EqualityOp.EQUAL, "=".toOperator())
        assertEquals(EqualityOp.EQUAL, "".toOperator())
        assertEquals(EqualityOp.NOT_EQUAL, "!=".toOperator())
        assertEquals(LowerBoundOp.GREATER_THAN, ">".toOperator())
        assertEquals(UpperBoundOp.LESS_THAN, "<".toOperator())
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, ">=".toOperator())
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, "=>".toOperator())
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, "<=".toOperator())
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, "=<".toOperator())
    }

    @Test
    fun toOperatorRejectsUnknown() {
        for (s in listOf("~", "^", "==", "<>", " ", "x")) {
            val e = assertFailsWith<ConstraintFormatException> { s.toOperator() }
            assertEquals("Invalid operator: $s", e.message)
        }
    }
}
