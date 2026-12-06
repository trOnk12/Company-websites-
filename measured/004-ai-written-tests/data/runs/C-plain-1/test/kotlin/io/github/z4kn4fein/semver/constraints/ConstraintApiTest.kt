package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.toVersion
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ConstraintApiTest {
    @ParameterizedTest
    @CsvSource(
        "'', '>=0.0.0'",
        "1.2.3, '=1.2.3'",
        "=1.2.3, '=1.2.3'",
        "v1.2.3, '=1.2.3'",
        "'!=1.2.3', '!=1.2.3'",
        ">1.2.3, '>1.2.3'",
        ">=1.2.3, '>=1.2.3'",
        "=>1.2.3, '>=1.2.3'",
        "<1.2.3, '<1.2.3'",
        "<=1.2.3, '<=1.2.3'",
        "=<1.2.3, '<=1.2.3'",
        "~1.2.3, '>=1.2.3 <1.3.0-0'",
        "^1.2.3, '>=1.2.3 <2.0.0-0'",
        "^0.2.3, '>=0.2.3 <0.3.0-0'",
        "^0.0.3, '>=0.0.3 <0.0.4-0'",
        "1.x, '>=1.0.0 <2.0.0-0'",
        "1.2.x, '>=1.2.0 <1.3.0-0'",
        "1.2.3 - 2.3.4, '>=1.2.3 <=2.3.4'",
        "1.2.3 - 2, '>=1.2.3 <3.0.0-0'",
        "'>=1.0.0 <2.0.0 || >=3.0.0', '>=1.0.0 <2.0.0 || >=3.0.0'",
        "'1.0.0 || 2.0.0', '=1.0.0 || =2.0.0'",
        "'>=1.0.0 !=1.5.0', '>=1.0.0 <1.5.0 || >1.5.0'",
    )
    fun `toString uses the default formatter`(input: String, expected: String) {
        assertEquals(expected, Constraint.parse(input).toString())
    }

    @Test
    fun `x range keeps wildcard version prefix`() {
        assertEquals(">=1.0.0 <2.0.0-0", Constraint.parse("1.x").toString())
        assertEquals(">=1.0.0 <2.0.0-0", Constraint.parse("1").toString())
    }

    @Test
    fun `toString output can be parsed back to an equal constraint`() {
        listOf(
            "1.2.3", "~1.2.3", "^1.2.3", "^0.0.3", "1.x", "1.2.x", "1.2.3 - 2.3.4", ">=1.0.0 !=1.5.0",
            ">=1.0.0 <2.0.0 || >=3.0.0", "!=1.0.0", "*", "",
        ).forEach {
            val c = Constraint.parse(it)
            assertEquals(c, Constraint.parse(c.toString()), it)
        }
    }

    @Test
    fun `equals compares by value`() {
        assertEquals(Constraint.parse("^1.2.3"), Constraint.parse(">=1.2.3 <2.0.0-0"))
        assertEquals(Constraint.parse("~1.2.3"), Constraint.parse("1.2.x").let { Constraint.parse(">=1.2.3 <1.3.0-0") })
        assertEquals(Constraint.parse("1.2.3"), Constraint.parse("=1.2.3"))
        assertNotEquals(Constraint.parse("1.2.3"), Constraint.parse("1.2.4"))
        assertNotEquals(Constraint.parse(">=1.2.3"), Constraint.parse(">1.2.3"))
        assertNotEquals<Any?>(Constraint.parse("1.2.3"), "=1.2.3")
        assertNotEquals<Any?>(Constraint.parse("1.2.3"), null)
    }

    @Test
    fun `equals is reflexive and symmetric and hashCode agrees`() {
        val a = Constraint.parse("^1.2.3")
        val b = Constraint.parse(">=1.2.3 <2.0.0-0")
        assertEquals(a, a)
        assertEquals(a, b)
        assertEquals(b, a)
        assertEquals(a.hashCode(), b.hashCode())
        assertEquals(Constraint.parse("").hashCode(), Constraint.parse("*").hashCode())
    }

    @Test
    fun `different or order gives a different constraint`() {
        assertNotEquals(Constraint.parse("1.0.0 || 2.0.0"), Constraint.parse("2.0.0 || 1.0.0"))
    }

    @Test
    fun `default formatter is a DefaultFormatter`() {
        assertTrue(Constraint.defaultFormatter is DefaultFormatter)
        assertEquals(" || ", Constraint.defaultFormatter.orSeparator)
    }

    @Test
    fun `format uses a custom formatter`() {
        val formatter =
            object : ConditionFormatter {
                override val orSeparator: String = " OR "

                override fun formatCondition(condition: Condition): String = "<c>"
            }
        assertEquals("<c> OR <c>", Constraint.parse("1.0.0 || 2.0.0").format(formatter))
        assertEquals("<c>", Constraint.parse("1.0.0").format(formatter))
    }

    @Test
    fun `satisfiedBy infix works`() {
        val c = Constraint.parse("^1.0.0")
        assertTrue(c satisfiedBy "1.5.0".toVersion())
        assertFalse(c satisfiedBy "2.0.0".toVersion())
    }

    @Test
    fun `satisfiedByAll requires every version`() {
        val c = Constraint.parse("^1.0.0")
        assertTrue(c satisfiedByAll listOf("1.0.0".toVersion(), "1.5.0".toVersion()))
        assertFalse(c satisfiedByAll listOf("1.0.0".toVersion(), "2.0.0".toVersion()))
        assertTrue(c satisfiedByAll emptyList())
    }

    @Test
    fun `satisfiedByAny requires at least one version`() {
        val c = Constraint.parse("^1.0.0")
        assertTrue(c satisfiedByAny listOf("0.1.0".toVersion(), "1.5.0".toVersion()))
        assertFalse(c satisfiedByAny listOf("0.1.0".toVersion(), "2.0.0".toVersion()))
        assertFalse(c satisfiedByAny emptyList())
    }

    @Test
    fun `String toConstraint parses and throws`() {
        assertEquals(Constraint.parse("^1.0.0"), "^1.0.0".toConstraint())
        assertThrows<ConstraintFormatException> { "nope".toConstraint() }
    }

    @Test
    fun `toConstraintOrNull null on invalid`() {
        assertNull("nope".toConstraintOrNull())
    }

    @Test
    fun `ConstraintFormatException keeps its message`() {
        assertEquals("boom", ConstraintFormatException("boom").message)
    }

    // ---------- Maven ----------

    @ParameterizedTest
    @CsvSource(
        "'[1.0.0]', 1.0.0, true",
        "'[1.0.0]', 1.0.1, false",
        "'1.0.0', 1.0.0, true",
        "'1.0.0', 5.0.0, true",
        "'1.0.0', 0.9.0, false",
        "'[1.0.0,2.0.0]', 1.0.0, true",
        "'[1.0.0,2.0.0]', 2.0.0, true",
        "'[1.0.0,2.0.0]', 2.0.1, false",
        "'[1.0.0,2.0.0)', 2.0.0, false",
        "'[1.0.0,2.0.0)', 1.9.9, true",
        "'(1.0.0,2.0.0)', 1.0.0, false",
        "'(1.0.0,2.0.0)', 1.0.1, true",
        "'(1.0.0,2.0.0]', 2.0.0, true",
        "'[1.0.0,)', 100.0.0, true",
        "'[1.0.0,)', 0.9.0, false",
        "'(1.0.0,)', 1.0.0, false",
        "'(,2.0.0)', 1.9.9, true",
        "'(,2.0.0)', 2.0.0, false",
        "'(,2.0.0]', 2.0.0, true",
        "'(,2.0.0]', 2.0.1, false",
        "'[1.0,2.0)', 1.0.0, true",
        "'[1.0,2.0)', 2.0.0, false",
        "'[1,2)', 1.5.0, true",
        "'[1.0.0,2.0.0),[3.0.0,4.0.0)', 1.5.0, true",
        "'[1.0.0,2.0.0),[3.0.0,4.0.0)', 2.5.0, false",
        "'[1.0.0,2.0.0),[3.0.0,4.0.0)', 3.5.0, true",
        "'[1.0.0],[2.0.0]', 2.0.0, true",
        "'[1.0.0],[2.0.0]', 1.5.0, false",
        "'(,1.0.0),(1.0.0,)', 1.0.0, false",
        "'(,1.0.0),(1.0.0,)', 2.0.0, true",
        "'(,1.0.0),(1.0.0,)', 0.5.0, true",
        "'[1.0.0-alpha,2.0.0)', 1.0.0-beta, true",
    )
    fun `maven constraints`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, constraint.toMavenConstraint().isSatisfiedBy(version.toVersion()))
    }

    @Test
    fun `maven blank is the default constraint`() {
        assertEquals(Constraint.parse(""), "".toMavenConstraint())
        assertEquals(">=0.0.0", " ".toMavenConstraint().toString())
    }

    @Test
    fun `maven parsing normalises partial versions`() {
        assertEquals(">=1.0.0 <2.0.0", "[1,2)".toMavenConstraint().toString())
        assertEquals(">1.2.0 <=2.3.0", "(1.2,2.3]".toMavenConstraint().toString())
    }

    @Test
    fun `maven invalid constraints throw`() {
        listOf("(,)", "[a,b]", "garbage", ",", "[,]").forEach {
            assertThrows<ConstraintFormatException>(it) { it.toMavenConstraint() }
            assertNull(it.toMavenConstraintOrNull(), it)
        }
    }

    @Test
    fun `toMavenConstraintOrNull parses valid input`() {
        assertEquals("[1.0.0,2.0.0)".toMavenConstraint(), "[1.0.0,2.0.0)".toMavenConstraintOrNull())
    }

    @Test
    fun `parseFormat uses the provided parser`() {
        assertEquals("[1.0.0]".toMavenConstraint(), Constraint.parseFormat("[1.0.0]", MavenStyleParser()))
    }

    @Test
    fun `parseFormat returns default for blank`() {
        val parser = MavenStyleParser()
        assertEquals(Constraint.parse(""), Constraint.parseFormat("", parser))
    }

    @Test
    fun `parseFormat works with a custom parser`() {
        val parser =
            object : ConditionParser {
                override val regex: Regex = Regex("(\\d+\\.\\d+\\.\\d+)")
                override val orSeparator: String = ";"

                override fun parseCondition(match: MatchResult): Condition =
                    EqualityCondition(EqualityOp.EQUAL, Version.parse(match.groupValues[1]))
            }
        val c = Constraint.parseFormat("1.0.0;2.0.0", parser)
        assertTrue(c.isSatisfiedBy("1.0.0".toVersion()))
        assertTrue(c.isSatisfiedBy("2.0.0".toVersion()))
        assertFalse(c.isSatisfiedBy("3.0.0".toVersion()))
        assertEquals("=1.0.0 || =2.0.0", c.toString())
        assertThrows<ConstraintFormatException> { Constraint.parseFormat("1.0.0;abc", parser) }
        assertThrows<ConstraintFormatException> { Constraint.parseFormat(";", parser) }
    }

    @Test
    fun `parseFormat applies pre processing`() {
        val parser =
            object : PreProcessingConditionParser {
                override val regex: Regex = Regex("(\\d+\\.\\d+\\.\\d+)")

                override fun preProcessConstraint(constraint: String): String = constraint.replace("and", "|")

                override fun parseCondition(match: MatchResult): Condition =
                    EqualityCondition(EqualityOp.EQUAL, Version.parse(match.groupValues[1]))
            }
        val c = Constraint.parseFormat("1.0.0and2.0.0", parser)
        assertEquals("=1.0.0 || =2.0.0", c.toString())
    }

    // ---------- Formatters ----------

    @Test
    fun `toMavenFormat formats conditions`() {
        mapOf(
            "1.2.3" to "[1.2.3]",
            ">1.2.3" to "(1.2.3,)",
            ">=1.2.3" to "[1.2.3,)",
            "<1.2.3" to "(,1.2.3)",
            "<=1.2.3" to "(,1.2.3]",
            "!=1.2.3" to "(,1.2.3),(1.2.3,)",
            "^1.2.3" to "[1.2.3,2.0.0-0)",
            ">1.0.0 <=2.0.0" to "(1.0.0,2.0.0]",
            "1.0.0 || 2.0.0" to "[1.0.0],[2.0.0]",
            "" to "[0.0.0,)",
        ).forEach { (input, expected) -> assertEquals(expected, Constraint.parse(input).toMavenFormat(), input) }
    }

    @Test
    fun `maven round trip`() {
        listOf("^1.2.3", ">=1.0.0 <2.0.0 || >=3.0.0", "1.0.0", "~1.2.3").forEach {
            val c = Constraint.parse(it)
            assertEquals(c, c.toMavenFormat().toMavenConstraint(), it)
        }
    }

    @Test
    fun `MavenStyleFormatter formats directly`() {
        val f = MavenStyleFormatter()
        assertEquals(",", f.orSeparator)
        assertEquals("[1.0.0]", f.formatCondition(EqualityCondition(EqualityOp.EQUAL, "1.0.0".toVersion())))
        assertEquals(
            "[1.0.0,2.0.0)",
            f.formatCondition(
                RangeCondition(
                    LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0".toVersion()),
                    UpperBoundCondition(UpperBoundOp.LESS_THAN, "2.0.0".toVersion()),
                ),
            ),
        )
        val nonIntersecting =
            NonIntersectingRangeCondition(
                LowerBoundCondition(LowerBoundOp.GREATER_THAN, "2.0.0".toVersion()),
                UpperBoundCondition(UpperBoundOp.LESS_THAN, "1.0.0".toVersion()),
            )
        assertEquals("", f.formatCondition(nonIntersecting))
    }

    @Test
    fun `DefaultFormatter formats directly`() {
        val f = DefaultFormatter()
        assertEquals(" || ", f.orSeparator)
        assertEquals("!=1.0.0", f.formatCondition(EqualityCondition(EqualityOp.NOT_EQUAL, "1.0.0".toVersion())))
        assertEquals(">=0.0.0", f.formatCondition(Condition.greaterThanMin))
        assertEquals(
            ">1.0.0 <=2.0.0",
            f.formatCondition(
                RangeCondition(
                    LowerBoundCondition(LowerBoundOp.GREATER_THAN, "1.0.0".toVersion()),
                    UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0".toVersion()),
                ),
            ),
        )
        assertEquals(
            "",
            f.formatCondition(
                NonIntersectingRangeCondition(
                    LowerBoundCondition(LowerBoundOp.GREATER_THAN, "2.0.0".toVersion()),
                    UpperBoundCondition(UpperBoundOp.LESS_THAN, "1.0.0".toVersion()),
                ),
            ),
        )
    }

    @Test
    fun `greaterThanMin is shared and well formed`() {
        assertSame(Condition.greaterThanMin, Condition.greaterThanMin)
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, Condition.greaterThanMin.operator)
        assertEquals(Version.min, Condition.greaterThanMin.version)
    }
}
