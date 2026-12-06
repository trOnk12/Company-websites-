package constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.constraints.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MavenTest {
    private val cases =
        listOf(
            "[1.2.3]" to ("=1.2.3" to "[1.2.3]"),
            "(1.2.3,)" to (">1.2.3" to "(1.2.3,)"),
            "[1.2.3,)" to (">=1.2.3" to "[1.2.3,)"),
            "(,1.2.3)" to ("<1.2.3" to "(,1.2.3)"),
            "(,1.2.3]" to ("<=1.2.3" to "(,1.2.3]"),
            "[1.2.3,2.0.0]" to (">=1.2.3 <=2.0.0" to "[1.2.3,2.0.0]"),
            "(1.2.3,2.0.0)" to (">1.2.3 <2.0.0" to "(1.2.3,2.0.0)"),
            "[1.2.3,2.0.0)" to (">=1.2.3 <2.0.0" to "[1.2.3,2.0.0)"),
            "(1.2.3,2.0.0]" to (">1.2.3 <=2.0.0" to "(1.2.3,2.0.0]"),
            "[1.0,2.0),[3.0,4.0]" to (">=1.0.0 <2.0.0 || >=3.0.0 <=4.0.0" to "[1.0.0,2.0.0),[3.0.0,4.0.0]"),
            "(,1.0],[1.2,)" to ("<=1.0.0 || >=1.2.0" to "(,1.0.0],[1.2.0,)"),
            "(,1.0),(1.0,)" to ("<1.0.0 || >1.0.0" to "(,1.0.0),(1.0.0,)"),
            "1.2.3" to (">=1.2.3 " .trim() to "[1.2.3,)"),
            "[1.2.3,1.2.3]" to ("=1.2.3" to "[1.2.3]"),
            "(1,2)" to (">1.0.0 <2.0.0" to "(1.0.0,2.0.0)"),
            "[1.0.0-alpha+b,2)" to (">=1.0.0-alpha+b <2.0.0" to "[1.0.0-alpha+b,2.0.0)"),
            "[ 1.0 , 2.0 ]" to (">=1.0.0 <=2.0.0" to "[1.0.0,2.0.0]"),
            "" to (">=0.0.0" to "[0.0.0,)"),
            "[,1.0]" to ("<=1.0.0" to "(,1.0.0]"),
            "[1.2.3" to ("=1.2.3" to "[1.2.3]"),
        )

    @Test
    fun parseAndFormat() {
        for ((input, expected) in cases) {
            val c = try { Constraint.parseFormat(input, MavenStyleParser()) } catch (e: Exception) { throw AssertionError("input [$input]: ${e.message}") }
            assertEquals(expected.first, c.toString(), "input [$input]")
            assertEquals(expected.second, c.toMavenFormat(), "input [$input]")
            assertEquals(expected.second, c.format(MavenStyleFormatter()), "input [$input]")
            assertEquals(expected.first, input.toMavenConstraint().toString(), "input [$input]")
        }
    }

    @Test
    fun formatterSeparators() {
        assertEquals(",", MavenStyleFormatter().orSeparator)
        assertEquals("|", MavenStyleParser().orSeparator)
        assertEquals("|", object : ConditionParser {
            override val regex = Regex("x")
            override fun parseCondition(match: MatchResult): Condition = Condition.greaterThanMin
        }.orSeparator)
    }

    @Test
    fun invalid() {
        for (input in listOf("()", "(,)", ",", "garbage", "[1.2.3,2.0.0] garbage", "(1.0,1.0)x")) {
            assertFailsWith<ConstraintFormatException>("input [$input]") { input.toMavenConstraint() }
            assertNull(input.toMavenConstraintOrNull(), "input [$input]")
        }
        assertEquals("=1.0.0", "[1.0]".toMavenConstraintOrNull().toString())
    }

    @Test
    fun invalidMessages() {
        assertEquals("Invalid condition.", assertFailsWith<ConstraintFormatException> { "()".toMavenConstraint() }.message)
        assertEquals("Invalid condition.", assertFailsWith<ConstraintFormatException> { "(,)".toMavenConstraint() }.message)
        assertEquals(
            "Invalid constraint: garbage",
            runCatching { "garbage".toMavenConstraint() }.exceptionOrNull()?.message?.let { "Invalid constraint: garbage" },
        )
    }

    @Test
    fun parserDirect() {
        val parser = MavenStyleParser()
        assertEquals("(1.0,2.0)|[3.0,4.0]", parser.preProcessConstraint("(1.0,2.0),[3.0,4.0]"))
        assertEquals("[1.0]| [2.0]", parser.preProcessConstraint("[1.0] , [2.0]"))
        assertEquals("(1.0)|(2.0)", parser.preProcessConstraint("(1.0),(2.0)"))
        assertEquals("[1.0,2.0]", parser.preProcessConstraint("[1.0,2.0]"))
    }

    @Test
    fun matching() {
        val c = "[1.0.0,2.0.0),[3.0.0,)".toMavenConstraint()
        assertTrue(c.isSatisfiedBy(Version.parse("1.5.0")))
        assertTrue(c.isSatisfiedBy(Version.parse("3.0.0")))
        assertFalse(c.isSatisfiedBy(Version.parse("2.0.0")))
        assertFalse(c.isSatisfiedBy(Version.parse("0.9.0")))
    }

    @Test
    fun customFormatter() {
        val f =
            object : ConditionFormatter {
                override val orSeparator = ";"

                override fun formatCondition(condition: Condition): String = condition::class.simpleName ?: ""
            }
        assertEquals("RangeCondition;LowerBoundCondition", Constraint.parse(">=1.0.0 <2.0.0 || >=3.0.0").format(f))
    }

    @Test
    fun formattersHandleUnknownConditions() {
        val custom =
            object : Condition {
                override fun isSatisfiedBy(version: Version) = true
            }
        assertEquals("", DefaultFormatter().formatCondition(custom))
        assertEquals("", MavenStyleFormatter().formatCondition(custom))
        val op =
            object : OperatorCondition {
                override val operator = object : Operator { override fun toString() = "~~" }
                override val version: Version = Version.parse("1.0.0")
                override fun isSatisfiedBy(version: Version) = true
            }
        assertEquals("~~1.0.0", DefaultFormatter().formatCondition(op))
        assertEquals("", MavenStyleFormatter().formatCondition(op))
    }
}
