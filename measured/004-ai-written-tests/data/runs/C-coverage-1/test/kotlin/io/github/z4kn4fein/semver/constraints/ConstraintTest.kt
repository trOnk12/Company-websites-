package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.satisfies
import io.github.z4kn4fein.semver.satisfiesAll
import io.github.z4kn4fein.semver.satisfiesAny
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConstraintTest {
    private fun v(s: String) = Version.parse(s)

    @ParameterizedTest
    @CsvSource(
        delimiter = ';',
        value = [
            "1.2.3; 1.2.3; true",
            "1.2.3; 1.2.4; false",
            "=1.2.3; 1.2.3; true",
            "= 1.2.3; 1.2.3; true",
            "v1.2.3; 1.2.3; true",
            "!=1.2.3; 1.2.3; false",
            "!=1.2.3; 1.2.4; true",
            ">1.2.3; 1.2.4; true",
            ">1.2.3; 1.2.3; false",
            ">=1.2.3; 1.2.3; true",
            "=>1.2.3; 1.2.3; true",
            "<1.2.3; 1.2.2; true",
            "<1.2.3; 1.2.3; false",
            "<=1.2.3; 1.2.3; true",
            "=<1.2.3; 1.2.3; true",
            "<=1.2.3; 1.2.4; false",
            ">=1.2.3 <2.0.0; 1.9.9; true",
            ">=1.2.3 <2.0.0; 2.0.0; false",
            ">=1.2.3 <2.0.0; 1.2.2; false",
            ">1 <3; 2.5.0; true",
            "<1.0.0 || >=2.0.0; 0.5.0; true",
            "<1.0.0 || >=2.0.0; 1.5.0; false",
            "<1.0.0 || >=2.0.0; 2.0.0; true",
            "1.2.3 || 4.5.6; 4.5.6; true",
            "1.2.3 || 4.5.6; 7.0.0; false",
            "1.2.3 | 4.5.6; 4.5.6; true",
            "*; 0.0.0; true",
            "*; 99.99.99; true",
            "x; 3.0.0; true",
            "X; 3.0.0; true",
            "1.x; 1.5.0; true",
            "1.x; 2.0.0; false",
            "1.*; 1.0.0; true",
            "1.2.x; 1.2.9; true",
            "1.2.X; 1.3.0; false",
            "1.2; 1.2.5; true",
            "1; 1.9.0; true",
            "1; 2.0.0; false",
            ">1.x; 2.0.0; true",
            ">1.x; 1.9.0; false",
            ">=1.x; 1.0.0; true",
            "<1.x; 0.9.0; true",
            "<1.x; 1.0.0; false",
            "<=1.x; 1.9.9; true",
            "<=1.x; 2.0.0; false",
            "!=1.x; 1.5.0; false",
            "!=1.x; 2.0.0; true",
            "!=1.x; 0.5.0; true",
            ">1.2.x; 1.3.0; true",
            "<1.2.x; 1.1.9; true",
            "!=1.2.x; 1.2.5; false",
            "!=1.2.x; 1.3.0; true",
            "~1.2.3; 1.2.9; true",
            "~1.2.3; 1.3.0; false",
            "~>1.2.3; 1.2.3; true",
            "~>1.2.3; 1.2.2; false",
            "~1.2; 1.2.7; true",
            "~1.2; 1.3.0; false",
            "~1; 1.9.0; true",
            "~1; 2.0.0; false",
            "~*; 5.0.0; true",
            "^1.2.3; 1.9.0; true",
            "^1.2.3; 2.0.0; false",
            "^1.2.3; 1.2.2; false",
            "^0.2.3; 0.2.9; true",
            "^0.2.3; 0.3.0; false",
            "^0.0.3; 0.0.3; true",
            "^0.0.3; 0.0.4; false",
            "^0.0.0; 0.0.0; true",
            "^0.0.0; 0.0.1; false",
            "^1.x; 1.9.0; true",
            "^1.x; 2.0.0; false",
            "^0.x; 0.9.0; true",
            "^0.x; 1.0.0; false",
            "^1.2.x; 1.9.0; true",
            "^1.2.x; 2.0.0; false",
            "^0.0.x; 0.0.5; true",
            "^0.0.x; 0.1.0; false",
            "^0.2.x; 0.2.5; true",
            "^0.2.x; 0.3.0; false",
            "^*; 4.0.0; true",
            "1.2.3 - 2.3.4; 2.0.0; true",
            "1.2.3 - 2.3.4; 2.3.4; true",
            "1.2.3 - 2.3.4; 2.3.5; false",
            "1.2.3 - 2.3.4; 1.2.2; false",
            "1.2 - 2.3; 2.3.9; true",
            "1.2 - 2.3; 2.4.0; false",
            "1 - 2; 2.9.9; true",
            "1 - 2; 3.0.0; false",
            "1.x - 2.x; 2.5.0; true",
            "* - 2.3.4; 0.0.1; true",
            "1.2.3 - *; 50.0.0; true",
            "* - *; 3.0.0; true",
            "1.2.3 - 2.x; 2.9.9; true",
            "1.x - 2.3.4; 1.0.0; true",
            "1.2.3 - 2.3.4 || 5.0.0; 5.0.0; true",
            ">1.0.0 !=1.5.0; 1.4.0; true",
            ">1.0.0 !=1.5.0; 1.5.0; false",
            ">1.0.0 !=1.5.0; 1.6.0; true",
            ">1.0.0 !=1.5.0; 0.9.0; false",
            "!=1.5.0 >1.0.0; 1.6.0; true",
            "<3.0.0 !=1.5.0; 1.5.0; false",
            "<3.0.0 !=1.5.0; 1.4.0; true",
            "<3.0.0 !=1.5.0; 4.0.0; false",
            ">=1.0.0 <3.0.0 !=2.0.0; 2.0.0; false",
            ">=1.0.0 <3.0.0 !=2.0.0; 1.5.0; true",
            ">=1.0.0 <3.0.0 !=2.0.0; 2.5.0; true",
            ">=1.0.0 <3.0.0 !=2.0.0; 3.0.0; false",
            ">=1.0.0 <3.0.0 !=2.0.0; 0.5.0; false",
            "!=1.x >=0.5.0; 0.7.0; true",
            "!=1.x >=0.5.0; 1.2.0; false",
            "!=1.x >=0.5.0; 2.0.0; true",
            "!=1.x >=0.5.0; 0.1.0; false",
            "!=1.x <5.0.0; 4.0.0; true",
            "!=1.x <5.0.0; 1.1.0; false",
            "1.0.0-alpha; 1.0.0-alpha; true",
            ">=1.0.0-alpha; 1.0.0-beta; true",
            ">=1.0.0-alpha; 1.0.0; true",
            ">=1.0.0-alpha; 0.9.0; false",
            "1.2.3+build; 1.2.3; true",
            "  >=1.0.0   ; 1.0.0; true",
            "*; 1.0.0-alpha; true",
        ],
    )
    fun parseAndSatisfy(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, Constraint.parse(constraint).isSatisfiedBy(v(version)), "$constraint vs $version")
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "   ", "\t"])
    fun blankParsesToDefault(s: String) {
        val c = Constraint.parse(s)
        assertEquals(">=0.0.0", c.toString())
        assertTrue(c.isSatisfiedBy(v("0.0.0")))
        assertTrue(c.isSatisfiedBy(v("10.0.0")))
        assertFalse(c.isSatisfiedBy(v("0.0.0-alpha")))
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "abc", "1.2.3.4", ">>1.0.0", "1.2.3 foo", "|", "||", " | ", "1.0.0 - ", "^", "~", ">=",
            ">3.0.0 <1.0.0", ">=2.0.0 <=1.0.0", "<1.0.0 >3.0.0", "1.2.3 4.5.6", "=1.0.0 =2.0.0", "foo || 1.0.0",
            "01.2.3",
        ],
    )
    fun invalidConstraintsThrow(s: String) {
        assertFailsWith<ConstraintFormatException> { Constraint.parse(s) }
        assertNull(s.toConstraintOrNull())
    }

    @Test
    fun invalidMessages() {
        assertEquals("Invalid constraint: abc", assertFailsWith<ConstraintFormatException> { Constraint.parse("abc") }.message)
        assertEquals("Invalid constraint: |", assertFailsWith<ConstraintFormatException> { Constraint.parse("|") }.message)
        assertEquals("Invalid constraint:  foo", assertFailsWith<ConstraintFormatException> { Constraint.parse("1.0.0 || foo") }.message)
    }

    @Test
    fun mavenSpaceAfterSeparatorIsRejected() {
        assertFailsWith<ConstraintFormatException> { "[1.0.0,2.0.0], [3.0.0,4.0.0]".toMavenConstraint() }
    }

    @Test
    fun conflictingRangeThrows() {
        assertFailsWith<ConstraintFormatException> { Constraint.parse(">=1.0.0 <=3.0.0 !=5.0.0 >7.0.0") }
    }

    @Test
    fun toStringAndFormat() {
        assertEquals(">=1.2.3 <2.0.0-0", Constraint.parse("^1.2.3").toString())
        assertEquals("=1.2.3", Constraint.parse("1.2.3").toString())
        assertEquals("!=1.2.3", Constraint.parse("!=1.2.3").toString())
        assertEquals(">1.2.3", Constraint.parse(">1.2.3").toString())
        assertEquals("<=1.2.3", Constraint.parse("<=1.2.3").toString())
        assertEquals("<1.0.0 || >=2.0.0", Constraint.parse("<1.0.0 || >=2.0.0").toString())
        assertEquals(">=1.0.0 <2.0.0", Constraint.parse(">=1.0.0 <2.0.0").toString())
        assertEquals("=1.2.3 || =4.5.6", Constraint.parse("1.2.3 | 4.5.6").toString())
    }

    @Test
    fun formatWithCustomFormatter() {
        val f = object : ConditionFormatter {
            override val orSeparator: String = " OR "

            override fun formatCondition(condition: Condition): String = "c"
        }
        assertEquals("c OR c", Constraint.parse("1.0.0 || 2.0.0").format(f))
        assertEquals("c", Constraint.parse("1.0.0").format(f))
    }

    @Test
    fun equalsAndHashCode() {
        val a = Constraint.parse(">=1.0.0 <2.0.0")
        val b = Constraint.parse("<2.0.0 >=1.0.0")
        val c = Constraint.parse("^1.0.0")
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, c) // ^1.0.0 ends at <2.0.0-0, which is a different bound
        assertNotEquals(a, Constraint.parse(">=1.0.0 <3.0.0"))
        assertFalse(a.equals(null))
        assertFalse(a.equals("not a constraint"))
        assertTrue(a == a)
    }

    @Test
    fun defaultFormatterIsDefaultFormatter() {
        assertTrue(Constraint.defaultFormatter is DefaultFormatter)
    }

    // ---- extensions ----

    @Test
    fun extensionsSatisfiedBy() {
        val c = ">=1.0.0 <2.0.0".toConstraint()
        assertTrue(c satisfiedBy v("1.5.0"))
        assertFalse(c satisfiedBy v("2.5.0"))
        assertTrue(c satisfiedByAll listOf(v("1.0.0"), v("1.9.0")))
        assertFalse(c satisfiedByAll listOf(v("1.0.0"), v("2.9.0")))
        assertTrue(c satisfiedByAll emptyList())
        assertTrue(c satisfiedByAny listOf(v("0.0.1"), v("1.9.0")))
        assertFalse(c satisfiedByAny listOf(v("0.0.1"), v("2.9.0")))
        assertFalse(c satisfiedByAny emptyList())
    }

    @Test
    fun versionSatisfiesExtensions() {
        val c = "^1.0.0".toConstraint()
        assertTrue(v("1.2.0") satisfies c)
        assertFalse(v("2.0.0") satisfies c)
        assertTrue(v("1.2.0") satisfiesAll listOf(c, ">=1.1.0".toConstraint()))
        assertFalse(v("1.0.0") satisfiesAll listOf(c, ">=1.1.0".toConstraint()))
        assertTrue(v("1.0.0") satisfiesAny listOf(c, ">=3.1.0".toConstraint()))
        assertFalse(v("0.1.0") satisfiesAny listOf(c, ">=3.1.0".toConstraint()))
    }

    @Test
    fun toConstraintAndOrNull() {
        assertEquals(Constraint.parse("1.0.0"), "1.0.0".toConstraint())
        assertEquals(Constraint.parse("1.0.0"), "1.0.0".toConstraintOrNull())
        assertNull("nope".toConstraintOrNull())
        assertFailsWith<ConstraintFormatException> { "nope".toConstraint() }
    }

    @Test
    fun constraintFormatExceptionIsException() {
        val e = ConstraintFormatException("m")
        assertEquals("m", e.message)
        assertTrue((e as Exception) is Exception)
    }

    // ---- maven ----

    @ParameterizedTest
    @CsvSource(
        delimiter = ';',
        value = [
            "1.0.0; 1.0.0; true",
            "1.0.0; 0.9.0; false",
            "1.0.0; 5.0.0; true",
            "[1.0.0]; 1.0.0; true",
            "[1.0.0]; 1.0.1; false",
            "[1.0.0,2.0.0]; 2.0.0; true",
            "[1.0.0,2.0.0]; 2.0.1; false",
            "[1.0.0,2.0.0); 2.0.0; false",
            "[1.0.0,2.0.0); 1.0.0; true",
            "(1.0.0,2.0.0]; 1.0.0; false",
            "(1.0.0,2.0.0); 1.5.0; true",
            "[1.0.0,); 9.0.0; true",
            "[1.0.0,); 0.9.0; false",
            "(1.0.0,); 1.0.0; false",
            "(,2.0.0]; 2.0.0; true",
            "(,2.0.0); 2.0.0; false",
            "(,2.0.0); 1.0.0; true",
            "[1,2]; 2.0.0; true",
            "[1.2,2.5]; 2.5.0; true",
            "(,1.0.0],[2.0.0,); 1.5.0; false",
            "(,1.0.0],[2.0.0,); 0.5.0; true",
            "(,1.0.0],[2.0.0,); 3.0.0; true",
            "(,1.0.0),[2.0.0,3.0.0]; 2.5.0; true",
            "[1.0.0,2.0.0],[3.0.0,4.0.0]; 3.5.0; true",
            "[1.0.0,2.0.0] ,[3.0.0,4.0.0]; 2.5.0; false",
            "[ 1.0.0 , 2.0.0 ]; 1.5.0; true",
            "(,1.0.0),(1.0.0,); 1.0.0; false",
            "(,1.0.0),(1.0.0,); 2.0.0; true",
            "[1.0.0-alpha,2.0.0]; 1.0.0; true",
        ],
    )
    fun mavenParseAndSatisfy(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, constraint.toMavenConstraint().isSatisfiedBy(v(version)), "$constraint vs $version")
    }

    @ParameterizedTest
    @ValueSource(strings = ["[,]", "(,)", "[,)", "abc", "[1.0.0,2.0.0] foo", "x", "[a,b]"])
    fun mavenInvalid(s: String) {
        assertFailsWith<ConstraintFormatException> { s.toMavenConstraint() }
        assertNull(s.toMavenConstraintOrNull())
    }

    @Test
    fun mavenInvalidLowerOnlyNoVersion() {
        assertFailsWith<ConstraintFormatException> { "[".toMavenConstraint() }
        assertFailsWith<ConstraintFormatException> { "]".toMavenConstraint() }
    }

    @Test
    fun mavenBlankIsDefault() {
        assertEquals(Constraint.parse(""), "".toMavenConstraint())
        assertEquals(Constraint.parse(""), "  ".toMavenConstraintOrNull())
    }

    @Test
    fun mavenFormatting() {
        assertEquals("[1.0.0]", "1.0.0".toConstraint().toMavenFormat())
        assertEquals("[1.0.0]", Constraint.parse("=1.0.0").toMavenFormat())
        assertEquals("(,1.0.0),(1.0.0,)", Constraint.parse("!=1.0.0").toMavenFormat())
        assertEquals("(,1.0.0)", Constraint.parse("<1.0.0").toMavenFormat())
        assertEquals("(,1.0.0]", Constraint.parse("<=1.0.0").toMavenFormat())
        assertEquals("(1.0.0,)", Constraint.parse(">1.0.0").toMavenFormat())
        assertEquals("[1.0.0,)", Constraint.parse(">=1.0.0").toMavenFormat())
        assertEquals("[1.0.0,2.0.0)", Constraint.parse(">=1.0.0 <2.0.0").toMavenFormat())
        assertEquals("(1.0.0,2.0.0]", Constraint.parse(">1.0.0 <=2.0.0").toMavenFormat())
        assertEquals("(,1.0.0),[2.0.0,)", Constraint.parse("<1.0.0 || >=2.0.0").toMavenFormat())
    }

    @Test
    fun mavenRoundTrip() {
        for (s in listOf("[1.0.0]", "[1.0.0,2.0.0)", "(1.0.0,2.0.0]", "[1.0.0,)", "(,1.0.0)", "(,1.0.0],[2.0.0,)")) {
            assertEquals(s, s.toMavenConstraint().toMavenFormat())
        }
    }

    @Test
    fun mavenParserPreProcess() {
        val p = MavenStyleParser()
        assertEquals("[1,2]| [3,4]", p.preProcessConstraint("[1,2] , [3,4]"))
        assertEquals("(1,2)|(3,4)", p.preProcessConstraint("(1,2),(3,4)"))
        assertEquals("|", p.orSeparator)
    }

    @Test
    fun mavenParserBadOperatorsOnCondition() {
        val p = MavenStyleParser()
        // lower operator missing but a comma is present with both versions
        val match = p.regex.find("1.0.0,2.0.0")!!
        assertFailsWith<ConstraintFormatException> { p.parseCondition(match) }
        val match2 = p.regex.find("[1.0.0,2.0.0")!!
        assertFailsWith<ConstraintFormatException> { p.parseCondition(match2) }
        val match3 = p.regex.find("(,2.0.0")!!
        assertFailsWith<ConstraintFormatException> { p.parseCondition(match3) }
        val match4 = p.regex.find("1.0.0,")!!
        assertFailsWith<ConstraintFormatException> { p.parseCondition(match4) }
    }

    @Test
    fun parseFormatWithCustomParser() {
        val parser = object : ConditionParser {
            override val regex: Regex = Regex("([0-9]+)")
            override val orSeparator: String = ";"

            override fun parseCondition(match: MatchResult): Condition =
                EqualityCondition(EqualityOp.EQUAL, Version(match.groupValues[1].toInt()))
        }
        val c = Constraint.parseFormat("1;2", parser)
        assertTrue(c.isSatisfiedBy(Version(1)))
        assertTrue(c.isSatisfiedBy(Version(2)))
        assertFalse(c.isSatisfiedBy(Version(3)))
        assertEquals(Constraint.parse(""), Constraint.parseFormat("", parser))
        assertFailsWith<ConstraintFormatException> { Constraint.parseFormat("1;a", parser) }
        assertFailsWith<ConstraintFormatException> { Constraint.parseFormat(";", parser) }
    }

    @Test
    fun parseFormatWithPreProcessingParser() {
        val parser = object : PreProcessingConditionParser {
            override val regex: Regex = Regex("([0-9]+)")

            override fun preProcessConstraint(constraint: String): String = constraint.replace("OR", "|")

            override fun parseCondition(match: MatchResult): Condition =
                EqualityCondition(EqualityOp.EQUAL, Version(match.groupValues[1].toInt()))
        }
        val c = Constraint.parseFormat("1OR2", parser)
        assertTrue(c.isSatisfiedBy(Version(2)))
    }

    // ---- formatters ----

    @Test
    fun defaultFormatterDirect() {
        val f = DefaultFormatter()
        assertEquals(" || ", f.orSeparator)
        assertEquals("=1.0.0", f.formatCondition(EqualityCondition(EqualityOp.EQUAL, v("1.0.0"))))
        assertEquals(
            ">=1.0.0 <2.0.0",
            f.formatCondition(
                RangeCondition(
                    LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")),
                    UpperBoundCondition(UpperBoundOp.LESS_THAN, v("2.0.0")),
                ),
            ),
        )
        val n = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("2.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        assertEquals("", f.formatCondition(n))
    }

    @Test
    fun mavenFormatterDirect() {
        val f = MavenStyleFormatter()
        assertEquals(",", f.orSeparator)
        val n = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("2.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        assertEquals("", f.formatCondition(n))
        val custom = object : OperatorCondition {
            override val operator: Operator = object : Operator {}
            override val version: Version = v("1.0.0")

            override fun isSatisfiedBy(version: Version) = true
        }
        assertEquals("", f.formatCondition(custom))
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '#',
        value = [
            "!=1.0.0 !=2.0.0 >0.5.0#>0.5.0 <1.0.0 || >1.0.0 <2.0.0 || >2.0.0",
            "!=1.0.0 !=2.0.0 >0.5.0 <3.0.0#>0.5.0 <1.0.0 || >1.0.0 <2.0.0 || >2.0.0 <3.0.0",
            ">0.5.0 <3.0.0 !=1.0.0 !=2.0.0#>0.5.0 <1.0.0 || >1.0.0 <2.0.0 || >2.0.0 <3.0.0",
            "!=1.0.0 !=2.0.0 <3.0.0#<1.0.0 || >1.0.0 <2.0.0 || >2.0.0 <3.0.0",
            "!=1.0.0 !=2.0.0 >=0.1.0#>=0.1.0 <1.0.0 || >1.0.0 <2.0.0 || >2.0.0",
            "!=2.0.0 !=1.0.0 >=1.5.0#>=1.5.0 <2.0.0 || >2.0.0",
            "!=1.0.0 !=2.0.0 >=2.5.0#>=2.5.0",
            "!=3.0.0 !=1.0.0 <2.0.0#<1.0.0 || >1.0.0 <2.0.0",
            "!=1.0.0 !=3.0.0 >=2.0.0 <2.5.0#>=2.0.0 <2.5.0",
            ">=1.0.0 <5.0.0 !=3.0.0 !=4.0.0#>=1.0.0 <3.0.0 || >3.0.0 <4.0.0 || >4.0.0 <5.0.0",
            ">=1.0.0 <5.0.0 !=1.0.0#>1.0.0 <5.0.0",
            ">=0.1.0 <9.0.0 !=1.x !=3.x#>=0.1.0 <1.0.0 || >=2.0.0-0 <3.0.0 || >=4.0.0-0 <9.0.0",
            "1.x - 2.x#>=1.0.0 <3.0.0-0",
            "* - 1.x#>=0.0.0 <2.0.0-0",
            "1.x - *#>=1.0.0",
            "* - *#>=0.0.0",
            "1.2.3-alpha+b1 - 2.0.0-rc+b2#>=1.2.3-alpha+b1 <=2.0.0-rc+b2",
            "1.2.3 - 2.x#>=1.2.3 <3.0.0-0",
            "1.x - 2.3.4#>=1.0.0 <=2.3.4",
            ">=1.0.0 <=1.0.0#=1.0.0",
            "<=1.0.0 >=1.0.0#=1.0.0",
            ">1.0.0 <=1.0.0#>1.0.0 <=1.0.0",
        ],
    )
    fun parseToStringCanonicalForm(input: String, expected: String) {
        assertEquals(expected, Constraint.parse(input).toString())
    }

    @Test
    fun conflictingNotEqualAndEqualThrows() {
        val e = assertFailsWith<ConstraintFormatException> { Constraint.parse("=1.0.0 !=1.0.0") }
        assertTrue(e.message!!.startsWith("Conflicting range conditions"))
        assertFailsWith<ConstraintFormatException> { Constraint.parse("!=1.0.0 =1.0.0") }
    }

    @Test
    fun mavenPreReleaseBuildAndPartialForms() {
        assertEquals(">=1.0.0-rc+b <=2.0.0-beta+c", "[1.0.0-rc+b,2.0.0-beta+c]".toMavenConstraint().toString())
        assertEquals(">=1.0.0", "[1.0.0,]".toMavenConstraint().toString())
        assertEquals("=1.0.0", "[1.0.0".toMavenConstraint().toString())
        assertEquals("<=2.0.0", "(,2.0.0]".toMavenConstraint().toString())
        assertEquals(">=1.2.0 <3.0.0", "[1.2,3)".toMavenConstraint().toString())
        assertEquals("=1.0.0", "[1]".toMavenConstraint().toString())
    }

    @Test
    fun customParserDefaultOrSeparatorIsPipe() {
        val parser = object : ConditionParser {
            override val regex: Regex = Regex("([0-9]+)")

            override fun parseCondition(match: MatchResult): Condition =
                EqualityCondition(EqualityOp.EQUAL, Version(match.groupValues[1].toInt()))
        }
        assertEquals("|", parser.orSeparator)
        val c = Constraint.parseFormat("1|2", parser)
        assertTrue(c.isSatisfiedBy(Version(2)))
        assertFalse(c.isSatisfiedBy(Version(3)))
    }

    @Test
    fun hyphenParserDirect() {
        val p = HyphenConditionParser()
        val m = p.regex.find("1.2.3-alpha+b1 - 2.0.0-rc+b2")!!
        val c = p.parseCondition(m)
        assertTrue(c is RangeCondition)
        assertEquals("1.2.3-alpha+b1", c.start.version.toString())
        assertEquals("2.0.0-rc+b2", c.end.version.toString())
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.start.operator)
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, c.end.operator)
    }

    @Test
    fun operatorParserDirect() {
        val p = OperatorConditionParser()
        val c = p.parseCondition(p.regex.find(">=1.2.3-rc+b")!!)
        assertTrue(c is LowerBoundCondition)
        assertEquals("1.2.3-rc+b", c.version.toString())
        // an empty operator and a bare version
        val e = p.parseCondition(p.regex.find("1.2.3")!!)
        assertTrue(e is RangeCondition)
    }
}
