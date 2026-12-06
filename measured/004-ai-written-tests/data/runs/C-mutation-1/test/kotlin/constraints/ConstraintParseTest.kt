package constraints

import io.github.z4kn4fein.semver.constraints.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ConstraintParseTest {
    private val parseCases =
        listOf(
            "" to ">=0.0.0",
            "   " to ">=0.0.0",
            "*" to ">=0.0.0",
            "1.2.3" to "=1.2.3",
            "=1.2.3" to "=1.2.3",
            "!=1.2.3" to "!=1.2.3",
            ">1.2.3" to ">1.2.3",
            ">=1.2.3" to ">=1.2.3",
            "<1.2.3" to "<1.2.3",
            "<=1.2.3" to "<=1.2.3",
            "=>1.2.3" to ">=1.2.3",
            "=<1.2.3" to "<=1.2.3",
            "1.2" to ">=1.2.0 <1.3.0-0",
            "1" to ">=1.0.0 <2.0.0-0",
            "1.x" to ">=1.0.0 <2.0.0-0",
            "1.X" to ">=1.0.0 <2.0.0-0",
            "1.*" to ">=1.0.0 <2.0.0-0",
            "1.2.x" to ">=1.2.0 <1.3.0-0",
            "1.2.X" to ">=1.2.0 <1.3.0-0",
            "1.2.*" to ">=1.2.0 <1.3.0-0",
            "x" to ">=0.0.0",
            "X" to ">=0.0.0",
            ">1" to ">=2.0.0-0",
            ">1.2" to ">=1.3.0-0",
            "<1" to "<1.0.0",
            "<1.2" to "<1.2.0",
            ">=1" to ">=1.0.0",
            ">=1.2" to ">=1.2.0",
            "<=1" to "<2.0.0-0",
            "<=1.2" to "<1.3.0-0",
            "!=1" to ">=2.0.0-0 || <1.0.0",
            "!=1.2" to ">=1.3.0-0 || <1.2.0",
            "!=1.2.x" to ">=1.3.0-0 || <1.2.0",
            "!=1.x" to ">=2.0.0-0 || <1.0.0",
            "!=*" to "<0.0.0-0",
            ">*" to "<0.0.0-0",
            "<*" to "<0.0.0-0",
            ">=*" to ">=0.0.0",
            "<=*" to ">=0.0.0",
            "=*" to ">=0.0.0",
            "~1.2.3" to ">=1.2.3 <1.3.0-0",
            "~>1.2.3" to ">=1.2.3 <1.3.0-0",
            "~1.2" to ">=1.2.0 <1.3.0-0",
            "~1" to ">=1.0.0 <2.0.0-0",
            "~*" to ">=0.0.0",
            "~1.x" to ">=1.0.0 <2.0.0-0",
            "~1.2.3-beta" to ">=1.2.3-beta <1.3.0-0",
            "^1.2.3" to ">=1.2.3 <2.0.0-0",
            "^0.2.3" to ">=0.2.3 <0.3.0-0",
            "^0.0.3" to ">=0.0.3 <0.0.4-0",
            "^0.0.0" to ">=0.0.0 <0.0.1-0",
            "^1.2" to ">=1.2.0 <2.0.0-0",
            "^0.2" to ">=0.2.0 <0.3.0-0",
            "^0.0" to ">=0.0.0 <0.1.0-0",
            "^0" to ">=0.0.0 <1.0.0-0",
            "^1" to ">=1.0.0 <2.0.0-0",
            "^*" to ">=0.0.0",
            "^1.x" to ">=1.0.0 <2.0.0-0",
            "^0.x" to ">=0.0.0 <1.0.0-0",
            "^0.0.x" to ">=0.0.0 <0.1.0-0",
            "^1.2.3-beta" to ">=1.2.3-beta <2.0.0-0",
            "1.2.3 - 2.3.4" to ">=1.2.3 <=2.3.4",
            "1 - 2" to ">=1.0.0 <3.0.0-0",
            "1.2 - 2.3.4" to ">=1.2.0 <=2.3.4",
            "1.2.3 - 2.3" to ">=1.2.3 <2.4.0-0",
            "* - 2" to ">=0.0.0 <3.0.0-0",
            "1 - *" to ">=1.0.0",
            "1.2.3 - 2.x" to ">=1.2.3 <3.0.0-0",
            ">1.2.3 <2.0.0" to ">1.2.3 <2.0.0",
            ">=1.0.0 <2.0.0 || >=3.0.0" to ">=1.0.0 <2.0.0 || >=3.0.0",
            "1.2.3 || 1.2.4" to "=1.2.3 || =1.2.4",
            ">=1 <=1" to ">=1.0.0 <2.0.0-0",
            "!=1.2.3 >1.0.0" to ">1.0.0 <1.2.3 || >1.2.3",
            "!=1.2.3 <2.0.0" to "<1.2.3 || >1.2.3 <2.0.0",
            ">1.0.0 !=1.2.3 <2.0.0" to ">1.0.0 <1.2.3 || >1.2.3 <2.0.0",
            "1.2.3-alpha" to "=1.2.3-alpha",
            ">=1.2.3-alpha+b" to ">=1.2.3-alpha+b",
            "v1.2.3" to "=1.2.3",
            ">= 1.2.3" to ">=1.2.3",
            "1.2.3+build" to "=1.2.3+build",
            "<1.0.0-0" to "<1.0.0-0",
            ">1.0.0 <1.0.0" to "!=1.0.0",
            "x.1" to ">=0.0.0",
        )

    @Test
    fun parseProducesExpectedString() {
        for ((input, expected) in parseCases) {
            assertEquals(expected, Constraint.parse(input).toString(), "input: [$input]")
            assertEquals(expected, input.toConstraint().toString(), "input: [$input]")
        }
    }

    private val invalid =
        listOf(
            "abc",
            ">>1",
            "1.2.3.4",
            ">1.2.3 <1.0.0",
            "1.2.3 -",
            "~~1",
            "1 2",
            "|",
            "||",
            " | ",
            ">=2 <1",
            ">1 <1",
            "!=1.2.3 !=1.2.4",
            "!=1.2.3 !=1.2.3 >5 <3",
            "!=1.x >1.5.0 <1.8.0",
            "1.2.3 abc",
            "abc 1.2.3",
            "1.2.3 ; 2.0.0",
        )

    @Test
    fun parseInvalidThrows() {
        for (input in invalid) {
            assertFailsWith<ConstraintFormatException>("input: [$input]") { Constraint.parse(input) }
            assertNull(input.toConstraintOrNull(), "input: [$input]")
        }
    }

    @Test
    fun exceptionMessages() {
        assertEquals("Invalid constraint: abc", assertFailsWith<ConstraintFormatException> { Constraint.parse("abc") }.message)
        assertEquals(
            "Invalid constraint: 1.2.3 abc",
            assertFailsWith<ConstraintFormatException> { Constraint.parse("1.2.3 abc") }.message,
        )
        assertEquals("Invalid constraint: |", assertFailsWith<ConstraintFormatException> { Constraint.parse("|") }.message)
        assertEquals(
            "Condition produces an invalid range: >1.2.3 <1.0.0",
            assertFailsWith<ConstraintFormatException> { Constraint.parse(">1.2.3 <1.0.0") }.message,
        )
        assertEquals(
            "Condition produces an invalid range: >=2.0.0-0 <1.0.0",
            assertFailsWith<ConstraintFormatException> { Constraint.parse(">1 <1") }.message,
        )
        assertEquals("Invalid condition.", assertFailsWith<ConstraintFormatException> { Constraint.parse("!=1.2.3 !=1.2.4") }.message)
        assertEquals(
            "Conflicting range conditions: (>1.5.0 <1.8.0) && (>=2.0.0-0 || <1.0.0)",
            assertFailsWith<ConstraintFormatException> { Constraint.parse("!=1.x >1.5.0 <1.8.0") }.message,
        )
    }

    @Test
    fun orPartsAreSplitOnPipe() {
        assertEquals("=1.0.0 || =2.0.0", Constraint.parse("1.0.0|2.0.0").toString())
        assertEquals("=1.0.0 || =2.0.0", Constraint.parse("1.0.0 | | 2.0.0").toString())
        assertEquals("=1.0.0 || =2.0.0 || =3.0.0", Constraint.parse("1.0.0 || 2.0.0 || 3.0.0").toString())
        assertEquals("=1.0.0", Constraint.parse("1.0.0 ||").toString())
        assertEquals("=1.0.0", Constraint.parse("|| 1.0.0").toString())
    }

    @Test
    fun equalsAndHashCode() {
        val a = Constraint.parse(">=1.0.0 <2.0.0")
        val b = Constraint.parse("^1.0.0")
        assertNotEquals(a, b)
        assertEquals(Constraint.parse("^1"), Constraint.parse("1.x"))
        assertEquals(Constraint.parse("^1").hashCode(), Constraint.parse("1.x").hashCode())
        assertEquals(Constraint.parse("^1"), Constraint.parse("~1"))
        assertNotEquals(Constraint.parse("^1.2.3"), Constraint.parse("~1.2.3"))
        assertNotEquals<Any?>(Constraint.parse("1.0.0"), null)
        assertNotEquals<Any?>(Constraint.parse("1.0.0"), "=1.0.0")
        assertEquals("=1.0.0".hashCode(), Constraint.parse("1.0.0").hashCode())
    }

    @Test
    fun toConstraintOrNull() {
        assertNotNull("^1.2.3".toConstraintOrNull())
        assertEquals(">=1.2.3 <2.0.0-0", "^1.2.3".toConstraintOrNull().toString())
        assertNull("nonsense".toConstraintOrNull())
    }

    @Test
    fun defaultFormatterIsUsed() {
        val c = Constraint.parse(">=1.0.0 <2.0.0 || >=3.0.0")
        assertEquals(c.toString(), c.format(Constraint.defaultFormatter))
        assertEquals(" || ", Constraint.defaultFormatter.orSeparator)
        assertEquals(" || ", DefaultFormatter().orSeparator)
    }
}
