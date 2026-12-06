package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.satisfies
import io.github.z4kn4fein.semver.satisfiesAll
import io.github.z4kn4fein.semver.satisfiesAny
import io.github.z4kn4fein.semver.toVersion
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun sat(
    constraint: String,
    version: String,
): Boolean = constraint.toConstraint().isSatisfiedBy(version.toVersion())

class ConstraintParseTests {
    @ParameterizedTest
    @ValueSource(strings = ["", " ", "   ", "\t", "\n"])
    fun `blank string parses to match-all`(s: String) {
        val c = Constraint.parse(s)
        assertEquals(">=0.0.0", c.toString())
        assertTrue(c.isSatisfiedBy("0.0.0".toVersion()))
        assertTrue(c.isSatisfiedBy("123.4.5".toVersion()))
        assertFalse(c.isSatisfiedBy("0.0.0-alpha".toVersion()))
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3, '=1.2.3'",
        "=1.2.3, '=1.2.3'",
        "v1.2.3, '=1.2.3'",
        "=v1.2.3, '=1.2.3'",
        "= 1.2.3, '=1.2.3'",
        "!=1.2.3, '!=1.2.3'",
        ">1.2.3, '>1.2.3'",
        ">=1.2.3, '>=1.2.3'",
        "=>1.2.3, '>=1.2.3'",
        "<1.2.3, '<1.2.3'",
        "<=1.2.3, '<=1.2.3'",
        "=<1.2.3, '<=1.2.3'",
        "> 1.2.3, '>1.2.3'",
        ">=1.2.3-alpha.1, '>=1.2.3-alpha.1'",
        ">=1.2.3+build, '>=1.2.3+build'",
    )
    fun `single operator constraints print canonically`(
        input: String,
        expected: String,
    ) {
        assertEquals(expected, Constraint.parse(input).toString())
    }

    @ParameterizedTest
    @CsvSource(
        "'>=1.0.0 <2.0.0', '>=1.0.0 <2.0.0'",
        "'<2.0.0 >=1.0.0', '>=1.0.0 <2.0.0'",
        "'>1.0.0 <=2.0.0', '>1.0.0 <=2.0.0'",
        "'>=1.0.0 >=1.5.0', '>=1.5.0'",
        "'>=1.0.0 >1.0.0', '>1.0.0'",
        "'<3.0.0 <2.0.0', '<2.0.0'",
        "'<=2.0.0 <2.0.0', '<2.0.0'",
        "'>=1.0.0 <=1.0.0', '=1.0.0'",
        "'>1.0.0 <1.0.0', '!=1.0.0'",
    )
    fun `and conditions are reduced`(
        input: String,
        expected: String,
    ) {
        assertEquals(expected, Constraint.parse(input).toString())
    }

    @ParameterizedTest
    @CsvSource(
        "'>=1.0.0 || <0.5.0', '>=1.0.0 || <0.5.0'",
        "'>=1.0.0 | <0.5.0', '>=1.0.0 || <0.5.0'",
        "'1.0.0 || 2.0.0', '=1.0.0 || =2.0.0'",
        "'1.0.0||2.0.0||3.0.0', '=1.0.0 || =2.0.0 || =3.0.0'",
        "'^1.0.0 || ^3.0.0', '>=1.0.0 <2.0.0-0 || >=3.0.0 <4.0.0-0'",
        "'1.0.0 || ', '=1.0.0'",
        "'|| 1.0.0', '=1.0.0'",
    )
    fun `or conditions are joined`(
        input: String,
        expected: String,
    ) {
        assertEquals(expected, Constraint.parse(input).toString())
    }

    @ParameterizedTest
    @CsvSource(
        "~1.2.3, '>=1.2.3 <1.3.0-0'",
        "~>1.2.3, '>=1.2.3 <1.3.0-0'",
        "~1.2, '>=1.2.0 <1.3.0-0'",
        "~1, '>=1.0.0 <2.0.0-0'",
        "~0, '>=0.0.0 <1.0.0-0'",
        "^1.2.3, '>=1.2.3 <2.0.0-0'",
        "^0.2.3, '>=0.2.3 <0.3.0-0'",
        "^0.0.3, '>=0.0.3 <0.0.4-0'",
        "^1.2.x, '>=1.2.0 <2.0.0-0'",
        "^0.0.x, '>=0.0.0 <0.1.0-0'",
        "^0.x, '>=0.0.0 <1.0.0-0'",
    )
    fun `tilde and caret`(
        input: String,
        expected: String,
    ) {
        assertEquals(expected, Constraint.parse(input).toString())
    }

    @ParameterizedTest
    @CsvSource(
        "'*', '>=0.0.0'",
        "'x', '>=0.0.0'",
        "'X', '>=0.0.0'",
        "'>=*', '>=0.0.0'",
        "'1.x', '>=1.0.0 <2.0.0-0'",
        "'1.*', '>=1.0.0 <2.0.0-0'",
        "'1', '>=1.0.0 <2.0.0-0'",
        "'1.2.x', '>=1.2.0 <1.3.0-0'",
        "'1.2', '>=1.2.0 <1.3.0-0'",
        "'=1.2.X', '>=1.2.0 <1.3.0-0'",
        "'>1.2', '>=1.3.0-0'",
        "'>=1.2', '>=1.2.0'",
        "'<1.2', '<1.2.0'",
        "'<=1.2', '<1.3.0-0'",
        "'>1', '>=2.0.0-0'",
        "'<=1', '<2.0.0-0'",
    )
    fun `wildcards and partial versions`(
        input: String,
        expected: String,
    ) {
        assertEquals(expected, Constraint.parse(input).toString())
    }

    @ParameterizedTest
    @CsvSource(
        "'1.2.3 - 2.3.4', '>=1.2.3 <=2.3.4'",
        "'1.2.3 - 2.3', '>=1.2.3 <2.4.0-0'",
        "'1.2.3 - 2', '>=1.2.3 <3.0.0-0'",
        "'1.2 - 2.3.4', '>=1.2.0 <=2.3.4'",
        "'1 - 2', '>=1.0.0 <3.0.0-0'",
        "'1.2.3 - 2.x', '>=1.2.3 <3.0.0-0'",
        "'1.2.3-alpha - 2.0.0-beta', '>=1.2.3-alpha <=2.0.0-beta'",
        "'1.2.3 - *', '>=1.2.3'",
    )
    fun `hyphen ranges`(
        input: String,
        expected: String,
    ) {
        assertEquals(expected, Constraint.parse(input).toString())
    }

    @Test
    fun `not equal is parsed to a single not-equal condition`() {
        assertEquals("!=1.0.0", Constraint.parse("!=1.0.0").toString())
    }

    @Test
    fun `not equal wildcard splits into two sides`() {
        assertEquals(">=1.3.0-0 || <1.2.0", Constraint.parse("!=1.2.x").toString())
        assertEquals(">=2.0.0-0 || <1.0.0", Constraint.parse("!=1.x").toString())
    }

    @Test
    fun `not equal combined with a range keeps both outer pieces`() {
        val c = Constraint.parse(">=1.0.0 <3.0.0 !=2.0.0")
        assertEquals(">=1.0.0 <2.0.0 || >2.0.0 <3.0.0", c.toString())
        assertTrue(c.isSatisfiedBy("1.5.0".toVersion()))
        assertFalse(c.isSatisfiedBy("2.0.0".toVersion()))
        assertTrue(c.isSatisfiedBy("2.5.0".toVersion()))
        assertFalse(c.isSatisfiedBy("3.0.0".toVersion()))
        assertFalse(c.isSatisfiedBy("0.9.0".toVersion()))
    }

    @Test
    fun `not equal outside a range is ignored`() {
        assertEquals(">=1.0.0 <2.0.0", Constraint.parse(">=1.0.0 <2.0.0 !=5.0.0").toString())
    }

    @Test
    fun `not equal at the edge of a range`() {
        val c = Constraint.parse(">=1.0.0 <2.0.0 !=1.0.0")
        assertFalse(c.isSatisfiedBy("1.0.0".toVersion()))
        assertTrue(c.isSatisfiedBy("1.0.1".toVersion()))
        assertTrue(c.isSatisfiedBy("1.9.9".toVersion()))
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "abc",
            "1.2.3.4",
            "1.2.3 abc",
            ">>1.2.3",
            "==1.2.3",
            "1.2.3 -",
            "- 1.2.3",
            ">=",
            "1.a.3",
            "~",
            "^",
            "!",
            "1.2.3-",
            "1.2.3+",
            ">1.0.0 <1.0.0 junk",
        ],
    )
    fun `invalid strings throw`(s: String) {
        assertFailsWith<ConstraintFormatException> { Constraint.parse(s) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["|", "||", " | ", "| |"])
    fun `only separators throw`(s: String) {
        val ex = assertFailsWith<ConstraintFormatException> { Constraint.parse(s) }
        assertEquals("Invalid constraint: $s", ex.message)
    }

    @Test
    fun `invalid part reports the offending or part`() {
        val ex = assertFailsWith<ConstraintFormatException> { Constraint.parse("1.0.0 || foo") }
        assertEquals("Invalid constraint:  foo", ex.message)
    }

    @ParameterizedTest
    @CsvSource(
        "'>2.0.0 <1.0.0'",
        "'>=2.0.0 <1.0.0'",
        "'>2.0.0 <=1.0.0'",
        "'>=1.5.0 <=1.4.0'",
    )
    fun `inverted ranges throw`(s: String) {
        val ex = assertFailsWith<ConstraintFormatException> { Constraint.parse(s) }
        assertTrue(ex.message!!.startsWith("Condition produces an invalid range: "), ex.message)
    }

    @Test
    fun `invalid range message names the operators`() {
        val ex = assertFailsWith<ConstraintFormatException> { Constraint.parse(">=2.0.0 <1.0.0") }
        assertEquals("Condition produces an invalid range: >=2.0.0 <1.0.0", ex.message)
    }

    @Test
    fun `non-numeric major throws a typed error`() {
        assertFailsWith<ConstraintFormatException> { Constraint.parse("a.b.c") }
    }

    @Test
    fun `numbers too big for int throw`() {
        assertFailsWith<ConstraintFormatException> { Constraint.parse("99999999999.0.0") }
    }

    @Test
    fun `whitespace is tolerated`() {
        assertEquals(">=1.0.0 <2.0.0", Constraint.parse("   >=1.0.0     <2.0.0   ").toString())
        assertEquals("=1.2.3 || =2.0.0", Constraint.parse("  1.2.3   ||   2.0.0  ").toString())
    }

    @Test
    fun `v prefix and operators with spaces`() {
        assertEquals(">=1.2.3", Constraint.parse(">= v1.2.3").toString())
        assertEquals("<=1.2.3", Constraint.parse("<=  1.2.3").toString())
    }
}

class ConstraintMatchingTests {
    @ParameterizedTest
    @CsvSource(
        "1.2.3, 1.2.3, true",
        "1.2.3, 1.2.4, false",
        "=1.2.3, 1.2.3, true",
        "!=1.2.3, 1.2.3, false",
        "!=1.2.3, 1.2.4, true",
        "!=1.2.3, 0.0.1, true",
        ">1.2.3, 1.2.3, false",
        ">1.2.3, 1.2.4, true",
        ">=1.2.3, 1.2.3, true",
        ">=1.2.3, 1.2.2, false",
        "<1.2.3, 1.2.2, true",
        "<1.2.3, 1.2.3, false",
        "<=1.2.3, 1.2.3, true",
        "<=1.2.3, 1.2.4, false",
    )
    fun `basic operators`(
        constraint: String,
        version: String,
        expected: Boolean,
    ) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "'>=1.0.0 <2.0.0', 0.9.9, false",
        "'>=1.0.0 <2.0.0', 1.0.0, true",
        "'>=1.0.0 <2.0.0', 1.99.99, true",
        "'>=1.0.0 <2.0.0', 2.0.0, false",
        "'>1.0.0 <=2.0.0', 1.0.0, false",
        "'>1.0.0 <=2.0.0', 2.0.0, true",
        "'1.0.0 - 2.0.0', 2.0.0, true",
        "'1.0.0 - 2.0.0', 2.0.1, false",
        "'1.0.0 - 2', 2.9.9, true",
        "'1.0.0 - 2', 3.0.0, false",
    )
    fun `ranges`(
        constraint: String,
        version: String,
        expected: Boolean,
    ) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "'<1.0.0 || >=2.0.0', 0.5.0, true",
        "'<1.0.0 || >=2.0.0', 1.5.0, false",
        "'<1.0.0 || >=2.0.0', 2.0.0, true",
        "'1.0.0 || 2.0.0 || 3.0.0', 2.0.0, true",
        "'1.0.0 || 2.0.0 || 3.0.0', 2.5.0, false",
        "'^1.0.0 || ^3.0.0', 3.5.0, true",
        "'^1.0.0 || ^3.0.0', 2.5.0, false",
    )
    fun `or alternatives`(
        constraint: String,
        version: String,
        expected: Boolean,
    ) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "~1.2.3, 1.2.3, true",
        "~1.2.3, 1.2.99, true",
        "~1.2.3, 1.3.0, false",
        "~1.2.3, 1.2.2, false",
        "^1.2.3, 1.9.9, true",
        "^1.2.3, 2.0.0, false",
        "^1.2.3, 1.2.2, false",
        "^0.2.3, 0.2.9, true",
        "^0.2.3, 0.3.0, false",
        "^0.0.3, 0.0.3, true",
        "^0.0.3, 0.0.4, false",
        "1.x, 1.0.0, true",
        "1.x, 1.9.9, true",
        "1.x, 2.0.0, false",
        "1.x, 0.9.9, false",
        "1.2.x, 1.2.0, true",
        "1.2.x, 1.3.0, false",
        "*, 0.0.0, true",
        "*, 10.20.30, true",
    )
    fun `tilde caret and wildcards`(
        constraint: String,
        version: String,
        expected: Boolean,
    ) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "'>=1.0.0', 1.0.0-alpha, false",
        "'>=1.0.0-alpha', 1.0.0-alpha, true",
        "'>=1.0.0-alpha', 1.0.0-beta, true",
        "'>=1.0.0-alpha', 1.0.0, true",
        "'>1.0.0-alpha', 1.0.0-alpha, false",
        "'<1.0.0', 1.0.0-rc.1, true",
        "'1.0.0-alpha', 1.0.0-alpha, true",
        "'1.0.0-alpha', 1.0.0, false",
        "'^1.0.0-alpha', 1.0.0-beta, true",
        "'^1.0.0', 2.0.0-alpha, false",
        "'~1.2.3', 1.3.0-alpha, false",
        "'1.x', 2.0.0-alpha, false",
        "'1.x', 1.0.0-alpha, false",
        "'*', 1.0.0-alpha, true",
    )
    fun `pre-release handling`(
        constraint: String,
        version: String,
        expected: Boolean,
    ) {
        assertEquals(expected, sat(constraint, version))
    }

    @Test
    fun `build metadata is ignored when matching`() {
        assertTrue(sat("1.2.3", "1.2.3+build"))
        assertTrue(sat("1.2.3+a", "1.2.3+b"))
        assertFalse(sat("!=1.2.3", "1.2.3+build"))
    }

    @Test
    fun `match everything constraint excludes only prereleases of zero`() {
        val c = Constraint.parse("*")
        assertTrue(c.isSatisfiedBy("0.0.0".toVersion()))
        assertTrue(c.isSatisfiedBy("0.0.1".toVersion()))
        assertFalse(c.isSatisfiedBy("0.0.0-0".toVersion()))
    }

    @Test
    fun `or of range and exact`() {
        val c = Constraint.parse(">=1.0.0 <1.5.0 || 3.0.0")
        assertTrue(c.isSatisfiedBy("1.2.0".toVersion()))
        assertFalse(c.isSatisfiedBy("1.5.0".toVersion()))
        assertTrue(c.isSatisfiedBy("3.0.0".toVersion()))
        assertFalse(c.isSatisfiedBy("3.0.1".toVersion()))
    }

    @Test
    fun `property inclusive bounds match exactly the versions inside`() {
        val c = Constraint.parse(">=2.0.0 <5.0.0")
        runBlocking {
            checkAll(Arb.int(0..10), Arb.int(0..10), Arb.int(0..10)) { a, b, p ->
                c.isSatisfiedBy(Version.parse("$a.$b.$p")) shouldBe (a in 2..4)
            }
        }
    }

    @Test
    fun `property caret allows the same major for versions at or above the base`() {
        val c = Constraint.parse("^2.3.4")
        runBlocking {
            checkAll(Arb.int(0..6), Arb.int(0..9), Arb.int(0..9)) { a, b, p ->
                val v = Version.parse("$a.$b.$p")
                c.isSatisfiedBy(v) shouldBe (a == 2 && v >= Version.parse("2.3.4"))
            }
        }
    }

    @Test
    fun `property tilde stays in the same minor`() {
        val c = Constraint.parse("~3.4.5")
        runBlocking {
            checkAll(Arb.int(0..6), Arb.int(0..6), Arb.int(0..9)) { a, b, p ->
                c.isSatisfiedBy(Version.parse("$a.$b.$p")) shouldBe (a == 3 && b == 4 && p >= 5)
            }
        }
    }

    @Test
    fun `property not equal matches everything but the version`() {
        val c = Constraint.parse("!=1.2.3")
        runBlocking {
            checkAll(Arb.int(0..4), Arb.int(0..4), Arb.int(0..4)) { a, b, p ->
                c.isSatisfiedBy(Version.parse("$a.$b.$p")) shouldBe !(a == 1 && b == 2 && p == 3)
            }
        }
    }
}

class ConstraintExtensionTests {
    private val versions = listOf("1.0.0", "1.5.0", "2.0.0").map { it.toVersion() }

    @Test
    fun `satisfiedBy infix`() {
        assertTrue(">=1.0.0".toConstraint() satisfiedBy "1.5.0".toVersion())
        assertFalse("<1.0.0".toConstraint() satisfiedBy "1.5.0".toVersion())
    }

    @Test
    fun `satisfiedByAll`() {
        assertTrue(">=1.0.0".toConstraint() satisfiedByAll versions)
        assertFalse(">=1.5.0".toConstraint() satisfiedByAll versions)
        assertTrue(">=1.5.0".toConstraint() satisfiedByAll emptyList())
    }

    @Test
    fun `satisfiedByAny`() {
        assertTrue(">=2.0.0".toConstraint() satisfiedByAny versions)
        assertFalse(">=3.0.0".toConstraint() satisfiedByAny versions)
        assertFalse(">=1.0.0".toConstraint() satisfiedByAny emptyList())
    }

    @Test
    fun `version side extensions agree`() {
        val c = ">=1.5.0".toConstraint()
        assertTrue("2.0.0".toVersion() satisfies c)
        assertFalse("1.0.0".toVersion() satisfies c)
        assertTrue("2.0.0".toVersion() satisfiesAll listOf(c, "<3.0.0".toConstraint()))
        assertFalse("2.0.0".toVersion() satisfiesAll listOf(c, "<2.0.0".toConstraint()))
        assertTrue("2.0.0".toVersion() satisfiesAny listOf("<1.0.0".toConstraint(), c))
        assertFalse("1.0.0".toVersion() satisfiesAny listOf("<1.0.0".toConstraint(), c))
    }

    @Test
    fun `toConstraint and toConstraintOrNull`() {
        assertEquals(">=1.0.0 <2.0.0", ">=1.0.0 <2.0.0".toConstraint().toString())
        assertNotNull("^1.0.0".toConstraintOrNull())
        assertNull("garbage".toConstraintOrNull())
        assertNull(">2.0.0 <1.0.0".toConstraintOrNull())
        assertFailsWith<ConstraintFormatException> { "garbage".toConstraint() }
        assertEquals(">=0.0.0", "".toConstraintOrNull().toString())
    }
}

class ConstraintFormatTests {
    @Test
    fun `default formatter`() {
        val c = Constraint.parse(">=1.0.0 <2.0.0 || 3.0.0 || !=4.0.0 || >5.0.0")
        assertEquals(">=1.0.0 <2.0.0 || =3.0.0 || !=4.0.0 || >5.0.0", c.toString())
        assertEquals(c.toString(), c.format(Constraint.defaultFormatter))
        assertEquals(" || ", Constraint.defaultFormatter.orSeparator)
        assertEquals(" || ", DefaultFormatter().orSeparator)
    }

    @Test
    fun `custom formatter is used for joining and formatting`() {
        val f =
            object : ConditionFormatter {
                override val orSeparator: String = " OR "

                override fun formatCondition(condition: Condition): String = "<c>"
            }
        assertEquals("<c> OR <c>", Constraint.parse("1.0.0 || 2.0.0").format(f))
        assertEquals("<c>", Constraint.parse("1.0.0").format(f))
    }

    @Test
    fun `default formatter prints nothing for unknown conditions`() {
        val unknown =
            object : Condition {
                override fun isSatisfiedBy(version: Version): Boolean = true
            }
        assertEquals("", DefaultFormatter().formatCondition(unknown))
        assertEquals("", MavenStyleFormatter().formatCondition(unknown))
    }

    @Test
    fun `maven formatter`() {
        assertEquals("[1.0.0]", "1.0.0".toConstraint().toMavenFormat())
        assertEquals("[1.0.0,2.0.0)", ">=1.0.0 <2.0.0".toConstraint().toMavenFormat())
        assertEquals("(1.0.0,2.0.0]", ">1.0.0 <=2.0.0".toConstraint().toMavenFormat())
        assertEquals("[1.0.0,)", ">=1.0.0".toConstraint().toMavenFormat())
        assertEquals("(1.0.0,)", ">1.0.0".toConstraint().toMavenFormat())
        assertEquals("(,1.0.0)", "<1.0.0".toConstraint().toMavenFormat())
        assertEquals("(,1.0.0]", "<=1.0.0".toConstraint().toMavenFormat())
        assertEquals("(,1.0.0),(1.0.0,)", "!=1.0.0".toConstraint().toMavenFormat())
        assertEquals("[1.0.0],[3.0.0,4.0.0)", "1.0.0 || >=3.0.0 <4.0.0".toConstraint().toMavenFormat())
        assertEquals(",", MavenStyleFormatter().orSeparator)
    }

    @Test
    fun `maven formatter on operator conditions with a custom operator is empty`() {
        val custom =
            object : OperatorCondition {
                override val operator: Operator = object : Operator {}
                override val version: Version = Version.min

                override fun isSatisfiedBy(version: Version): Boolean = true
            }
        assertEquals("", MavenStyleFormatter().formatCondition(custom))
    }

    @Test
    fun `maven formatter on a range uses the bracket types`() {
        val f = MavenStyleFormatter()
        val r1 = RangeCondition(LowerBoundCondition(LowerBoundOp.GREATER_THAN, "1.0.0".toVersion()), UpperBoundCondition(UpperBoundOp.LESS_THAN, "2.0.0".toVersion()))
        assertEquals("(1.0.0,2.0.0)", f.formatCondition(r1))
        val r2 = RangeCondition(LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0".toVersion()), UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0".toVersion()))
        assertEquals("[1.0.0,2.0.0]", f.formatCondition(r2))
    }
}

class ConstraintEqualityTests {
    @Test
    fun `equal by printed form`() {
        assertEquals(Constraint.parse(">=1.0.0 <2.0.0-0"), Constraint.parse("^1.0.0"))
        assertEquals(Constraint.parse("1.0.0"), Constraint.parse("=1.0.0"))
        assertEquals(Constraint.parse("1.0.0").hashCode(), Constraint.parse("v1.0.0").hashCode())
        assertEquals(Constraint.parse(" "), Constraint.parse("*"))
    }

    @Test
    fun `different constraints are not equal`() {
        assertNotEquals(Constraint.parse(">=1.0.0"), Constraint.parse(">1.0.0"))
        assertNotEquals(Constraint.parse("1.0.0"), Constraint.parse("1.0.0 || 2.0.0"))
    }

    @Test
    fun `not equal to other types or null`() {
        val c = Constraint.parse("1.0.0")
        assertFalse(c.equals(null))
        assertFalse(c.equals("=1.0.0"))
    }
}

class MavenParsingTests {
    @ParameterizedTest
    @CsvSource(
        "'[1.0.0]', '=1.0.0'",
        "'[1.0.0,2.0.0)', '>=1.0.0 <2.0.0'",
        "'(1.0.0,2.0.0]', '>1.0.0 <=2.0.0'",
        "'(1.0.0,2.0.0)', '>1.0.0 <2.0.0'",
        "'[1.0.0,2.0.0]', '>=1.0.0 <=2.0.0'",
        "'[1.0.0,)', '>=1.0.0'",
        "'(1.0.0,)', '>1.0.0'",
        "'(,2.0.0)', '<2.0.0'",
        "'(,2.0.0]', '<=2.0.0'",
        "'[1.0.0,2.0.0),[3.0.0,4.0.0)', '>=1.0.0 <2.0.0 || >=3.0.0 <4.0.0'",
        "'[1.0],', '=1.0.0'",
        "'[1,2)', '>=1.0.0 <2.0.0'",
        "'1.0.0', '>=1.0.0'",
    )
    fun `maven strings parse`(
        input: String,
        expected: String,
    ) {
        assertEquals(expected, input.toMavenConstraint().toString())
    }

    @Test
    fun `blank maven string is match-all`() {
        assertEquals(">=0.0.0", "".toMavenConstraint().toString())
        assertEquals(">=0.0.0", "  ".toMavenConstraint().toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["abc", "[]", "[,]", "(,)", "[1.0.0,2.0.0", "[a.b.c]", "[1.0.0,2.0.0)x"])
    fun `invalid maven strings throw`(s: String) {
        assertFailsWith<ConstraintFormatException> { s.toMavenConstraint() }
        assertNull(s.toMavenConstraintOrNull())
    }

    @Test
    fun `maven round trip`() {
        listOf("[1.0.0]", "[1.0.0,2.0.0)", "(1.0.0,)", "(,2.0.0]", "[1.0.0],[3.0.0,4.0.0)").forEach {
            assertEquals(it, it.toMavenConstraint().toMavenFormat())
        }
    }

    @Test
    fun `maven constraint matches`() {
        val c = "[1.0.0,2.0.0)".toMavenConstraint()
        assertTrue(c.isSatisfiedBy("1.0.0".toVersion()))
        assertFalse(c.isSatisfiedBy("2.0.0".toVersion()))
    }

    @Test
    fun `maven preprocessing turns separators into or`() {
        val p = MavenStyleParser()
        assertEquals("[1.0.0]|[2.0.0]", p.preProcessConstraint("[1.0.0],[2.0.0]"))
        assertEquals("(1.0.0,2.0.0)| [3.0.0]", p.preProcessConstraint("(1.0.0,2.0.0) , [3.0.0]"))
    }

    @Test
    fun `custom parser can be used with parseFormat`() {
        val parser =
            object : ConditionParser {
                override val regex: Regex = Regex("v(\\d+)")
                override val orSeparator: String = ";"

                override fun parseCondition(match: MatchResult): Condition =
                    EqualityCondition(EqualityOp.EQUAL, Version(major = match.groupValues[1].toInt()))
            }
        val c = Constraint.parseFormat("v1;v3", parser)
        assertEquals("=1.0.0 || =3.0.0", c.toString())
        assertFailsWith<ConstraintFormatException> { Constraint.parseFormat("v1;nope", parser) }
        assertFailsWith<ConstraintFormatException> { Constraint.parseFormat(";", parser) }
        assertEquals(">=0.0.0", Constraint.parseFormat("", parser).toString())
    }
}
