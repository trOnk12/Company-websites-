package constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.constraints.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class OpAndDescriptorTest {
    private fun v(s: String) = Version.parse(s)

    private fun str(c: Condition) = DefaultFormatter().formatCondition(c)

    @Test
    fun opToString() {
        assertEquals("=", EqualityOp.EQUAL.toString())
        assertEquals("!=", EqualityOp.NOT_EQUAL.toString())
        assertEquals(">", LowerBoundOp.GREATER_THAN.toString())
        assertEquals(">=", LowerBoundOp.GREATER_THAN_OR_EQUAL.toString())
        assertEquals("<", UpperBoundOp.LESS_THAN.toString())
        assertEquals("<=", UpperBoundOp.LESS_THAN_OR_EQUAL.toString())
        assertEquals(2, EqualityOp.values().size)
        assertEquals(2, LowerBoundOp.values().size)
        assertEquals(2, UpperBoundOp.values().size)
    }

    @Test
    fun toOperator() {
        assertSame(EqualityOp.EQUAL, "=".toOperator())
        assertSame(EqualityOp.EQUAL, "".toOperator())
        assertSame(EqualityOp.NOT_EQUAL, "!=".toOperator())
        assertSame(LowerBoundOp.GREATER_THAN, ">".toOperator())
        assertSame(UpperBoundOp.LESS_THAN, "<".toOperator())
        assertSame(LowerBoundOp.GREATER_THAN_OR_EQUAL, ">=".toOperator())
        assertSame(LowerBoundOp.GREATER_THAN_OR_EQUAL, "=>".toOperator())
        assertSame(UpperBoundOp.LESS_THAN_OR_EQUAL, "<=".toOperator())
        assertSame(UpperBoundOp.LESS_THAN_OR_EQUAL, "=<".toOperator())
        for (bad in listOf("==", "~", "^", "!", ">>", " ", "x")) {
            val e = assertFailsWith<ConstraintFormatException> { bad.toOperator() }
            assertEquals("Invalid operator: $bad", e.message)
        }
    }

    // VersionDescriptor

    @Test
    fun descriptorToString() {
        assertEquals("1", VersionDescriptor("1", null, null).toString())
        assertEquals("1.2", VersionDescriptor("1", "2", null).toString())
        assertEquals("1.2.3", VersionDescriptor("1", "2", "3").toString())
        assertEquals("1.2.3-pre", VersionDescriptor("1", "2", "3", "pre").toString())
        assertEquals("1.2.3+meta", VersionDescriptor("1", "2", "3", null, "meta").toString())
        assertEquals("1.2.3-pre+meta", VersionDescriptor("1", "2", "3", "pre", "meta").toString())
        assertEquals("1.x.3", VersionDescriptor("1", "x", "3").toString())
        assertEquals("1-pre", VersionDescriptor("1", null, null, "pre").toString())
        assertEquals("1.2+meta", VersionDescriptor("1", "2", null, null, "meta").toString())
    }

    @Test
    fun descriptorWildcardFlags() {
        for (w in listOf("*", "x", "X")) {
            assertTrue(VersionDescriptor(w, "1", "1").isMajorWildcard)
            assertTrue(VersionDescriptor("1", w, "1").isMinorWildcard)
            assertTrue(VersionDescriptor("1", "1", w).isPatchWildcard)
            assertTrue(VersionDescriptor(w, "1", "1").isWildcard)
            assertTrue(VersionDescriptor("1", w, "1").isWildcard)
            assertTrue(VersionDescriptor("1", "1", w).isWildcard)
        }
        val full = VersionDescriptor("1", "2", "3")
        assertFalse(full.isMajorWildcard)
        assertFalse(full.isMinorWildcard)
        assertFalse(full.isPatchWildcard)
        assertFalse(full.isWildcard)
        val partial = VersionDescriptor("1", null, null)
        assertFalse(partial.isMajorWildcard)
        assertTrue(partial.isMinorWildcard)
        assertTrue(partial.isPatchWildcard)
        assertTrue(partial.isWildcard)
        assertFalse(VersionDescriptor("y", "1", "1").isMajorWildcard)
        assertTrue(VersionDescriptor("1", "2", null).isPatchWildcard)
        assertFalse(VersionDescriptor("1", "2", null).isMinorWildcard)
    }

    @Test
    fun descriptorNumbers() {
        val d = VersionDescriptor("10", "20", "30")
        assertEquals(10, d.major)
        assertEquals(20, d.minor)
        assertEquals(30, d.patch)
        assertEquals("Invalid MAJOR number in: x.1.1", assertFailsWith<ConstraintFormatException> { VersionDescriptor("x", "1", "1").major }.message)
        assertEquals("Invalid MINOR number in: 1.x.1", assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "x", "1").minor }.message)
        assertEquals("Invalid MINOR number in: 1", assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", null, null).minor }.message)
        assertEquals("Invalid PATCH number in: 1.1.x", assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "1", "x").patch }.message)
        assertEquals("Invalid PATCH number in: 1.1", assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "1", null).patch }.message)
    }

    @Test
    fun descriptorDataClass() {
        assertEquals(VersionDescriptor("1", "2", "3", "a", "b"), VersionDescriptor("1", "2", "3", "a", "b"))
        assertEquals("1", VersionDescriptor("1", "2", "3", "a", "b").majorString)
        assertEquals("2", VersionDescriptor("1", "2", "3", "a", "b").minorString)
        assertEquals("3", VersionDescriptor("1", "2", "3", "a", "b").patchString)
        assertEquals("a", VersionDescriptor("1", "2", "3", "a", "b").preRelease)
        assertEquals("b", VersionDescriptor("1", "2", "3", "a", "b").buildMetadata)
        assertNull(VersionDescriptor("1", null, null).preRelease)
        assertNull(VersionDescriptor("1", null, null).buildMetadata)
        assertNull(VersionDescriptor("1", null, null).minorString)
        assertNull(VersionDescriptor("1", null, null).patchString)
    }

    @Test
    fun descriptorToConditionMajorWildcard() {
        for (op in listOf(LowerBoundOp.GREATER_THAN, UpperBoundOp.LESS_THAN, EqualityOp.NOT_EQUAL)) {
            val c = VersionDescriptor("*", null, null).toCondition(op)
            assertIs<UpperBoundCondition>(c)
            assertEquals(UpperBoundOp.LESS_THAN, c.operator)
            assertEquals("0.0.0-0", c.version.toString())
        }
        for (op in listOf(LowerBoundOp.GREATER_THAN_OR_EQUAL, UpperBoundOp.LESS_THAN_OR_EQUAL, EqualityOp.EQUAL)) {
            assertSame(Condition.greaterThanMin, VersionDescriptor("x", null, null).toCondition(op))
        }
        assertSame(Condition.greaterThanMin, VersionDescriptor("X", null, null).toCondition())
    }

    @Test
    fun descriptorToConditionMinorWildcard() {
        val c = VersionDescriptor("1", null, null, "pre", "meta").toCondition()
        assertIs<RangeCondition>(c)
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.start.operator)
        assertEquals("1.0.0-pre+meta", c.start.version.toString())
        assertEquals(UpperBoundOp.LESS_THAN, c.end.operator)
        assertEquals("2.0.0-0", c.end.version.toString())
        val c2 = VersionDescriptor("3", "x", null).toCondition(UpperBoundOp.LESS_THAN)
        assertEquals(">=3.0.0 <4.0.0-0", str(c2))
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("x1", "x", null).toCondition() }
    }

    @Test
    fun descriptorToConditionPatchWildcard() {
        val c = VersionDescriptor("1", "2", null, "pre", "meta").toCondition()
        assertIs<RangeCondition>(c)
        assertEquals("1.2.0-pre+meta", c.start.version.toString())
        assertEquals("1.3.0-0", c.end.version.toString())
        assertEquals(">=4.5.0 <4.6.0-0", str(VersionDescriptor("4", "5", "*").toCondition(LowerBoundOp.GREATER_THAN)))
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "y", "x").toCondition() }
    }

    @Test
    fun descriptorToConditionExact() {
        val d = VersionDescriptor("1", "2", "3", "pre", "meta")
        val eq = d.toCondition()
        assertIs<EqualityCondition>(eq)
        assertEquals(EqualityOp.EQUAL, eq.operator)
        assertEquals("1.2.3-pre+meta", eq.version.toString())
        val ne = d.toCondition(EqualityOp.NOT_EQUAL)
        assertIs<EqualityCondition>(ne)
        assertEquals(EqualityOp.NOT_EQUAL, ne.operator)
        assertEquals("1.2.3-pre+meta", ne.version.toString())
        val gt = d.toCondition(LowerBoundOp.GREATER_THAN)
        assertIs<LowerBoundCondition>(gt)
        assertEquals(LowerBoundOp.GREATER_THAN, gt.operator)
        assertEquals("1.2.3-pre+meta", gt.version.toString())
        val gte = d.toCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL)
        assertIs<LowerBoundCondition>(gte)
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, gte.operator)
        val lt = d.toCondition(UpperBoundOp.LESS_THAN)
        assertIs<UpperBoundCondition>(lt)
        assertEquals(UpperBoundOp.LESS_THAN, lt.operator)
        assertEquals("1.2.3-pre+meta", lt.version.toString())
        val lte = d.toCondition(UpperBoundOp.LESS_THAN_OR_EQUAL)
        assertIs<UpperBoundCondition>(lte)
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, lte.operator)
        val e = assertFailsWith<ConstraintFormatException> { d.toCondition(object : Operator { override fun toString() = "??" }) }
        assertEquals("Invalid operator: ??", e.message)
        assertEquals("1.2.3", (VersionDescriptor("1", "2", "3").toCondition() as EqualityCondition).version.toString())
    }

    // Builders

    @Test
    fun operatorBuilder() {
        val b = OperatorConditionBuilder()
        assertEquals(listOf("=", "!=", "", ">", ">=", "=>", "<", "<=", "=<"), b.acceptedOperators.toList())
        val d = VersionDescriptor("1", "2", "3")
        assertEquals(">=1.2.3 <=1.2.3", str(b.buildCondition("", d)))
        assertEquals(">=1.2.3 <=1.2.3", str(b.buildCondition("=", d)))
        assertIs<NonIntersectingRangeCondition>(b.buildCondition("!=", d))
        assertEquals(">1.2.3", str(b.buildCondition(">", d)))
        assertEquals(">=1.2.3", str(b.buildCondition("=>", d)))
        assertEquals("<1.2.3", str(b.buildCondition("<", d)))
        assertEquals("<=1.2.3", str(b.buildCondition("=<", d)))
        assertIs<RangeCondition>(b.buildCondition("=", d))
        assertIs<NonIntersectingRangeCondition>(b.buildCondition("!=", d))
        assertFailsWith<ConstraintFormatException> { b.buildCondition("~", d) }
    }

    @Test
    fun operatorBuilderWithRanges() {
        val b = OperatorConditionBuilder()
        val d = VersionDescriptor("1", "2", null)
        val ne = b.buildCondition("!=", d)
        assertIs<NonIntersectingRangeCondition>(ne)
        assertEquals(">=1.3.0-0", "${ne.lower.operator}${ne.lower.version}")
        assertEquals("<1.2.0", "${ne.upper.operator}${ne.upper.version}")
        val lt = b.buildCondition("<", d)
        assertIs<UpperBoundCondition>(lt)
        assertEquals("<1.2.0", "${lt.operator}${lt.version}")
        val lte = b.buildCondition("<=", d)
        assertIs<UpperBoundCondition>(lte)
        assertEquals("<1.3.0-0", "${lte.operator}${lte.version}")
        val gt = b.buildCondition(">", d)
        assertIs<LowerBoundCondition>(gt)
        assertEquals(">=1.3.0-0", "${gt.operator}${gt.version}")
        val gte = b.buildCondition(">=", d)
        assertIs<LowerBoundCondition>(gte)
        assertEquals(">=1.2.0", "${gte.operator}${gte.version}")
        val eq = b.buildCondition("=", d)
        assertIs<RangeCondition>(eq)
        assertEquals(">=1.2.0 <1.3.0-0", str(eq))
        assertIs<RangeCondition>(b.buildCondition("", d))
        val star = VersionDescriptor("*", null, null)
        assertSame(Condition.greaterThanMin, b.buildCondition("=", star))
        assertIs<UpperBoundCondition>(b.buildCondition("!=", star))
    }

    @Test
    fun operatorBuilderEqualityVariants() {
        val b = OperatorConditionBuilder()
        val d = VersionDescriptor("1", "2", "3")
        val ne = b.buildCondition("!=", d)
        assertIs<NonIntersectingRangeCondition>(ne)
        assertEquals(">1.2.3", "${ne.lower.operator}${ne.lower.version}")
        assertEquals("<1.2.3", "${ne.upper.operator}${ne.upper.version}")
        assertEquals(">1.2.3", str(b.buildCondition(">", d)))
        assertIs<LowerBoundCondition>(b.buildCondition(">", d))
        assertIs<UpperBoundCondition>(b.buildCondition("<", d))
    }

    @Test
    fun tildeBuilder() {
        val b = TildeConditionBuilder()
        assertEquals(listOf("~>", "~"), b.acceptedOperators.toList())
        assertEquals(">=1.2.3 <1.3.0-0", str(b.buildCondition("~", VersionDescriptor("1", "2", "3"))))
        assertEquals(">=1.2.3-a+b <1.3.0-0", str(b.buildCondition("~>", VersionDescriptor("1", "2", "3", "a", "b"))))
        assertEquals(">=1.2.0 <1.3.0-0", str(b.buildCondition("~", VersionDescriptor("1", "2", null))))
        assertEquals(">=1.0.0 <2.0.0-0", str(b.buildCondition("~", VersionDescriptor("1", null, null))))
        assertSame(Condition.greaterThanMin, b.buildCondition("~", VersionDescriptor("x", null, null)))
        assertEquals(">=1.0.0 <2.0.0-0", str(b.buildCondition("~", VersionDescriptor("1", "x", null))))
    }

    @Test
    fun caretBuilder() {
        val b = CaretConditionBuilder()
        assertEquals(listOf("^"), b.acceptedOperators.toList())
        fun c(
            a: String,
            m: String?,
            p: String?,
            pre: String? = null,
            build: String? = null,
        ) = str(b.buildCondition("^", VersionDescriptor(a, m, p, pre, build)))
        assertEquals(">=1.2.3 <2.0.0-0", c("1", "2", "3"))
        assertEquals(">=1.2.3-a+b <2.0.0-0", c("1", "2", "3", "a", "b"))
        assertEquals(">=0.2.3 <0.3.0-0", c("0", "2", "3"))
        assertEquals(">=0.2.3-a+b <0.3.0-0", c("0", "2", "3", "a", "b"))
        assertEquals(">=0.0.3 <0.0.4-0", c("0", "0", "3"))
        assertEquals(">=0.0.3-a+b <0.0.4-0", c("0", "0", "3", "a", "b"))
        assertEquals(">=0.0.0 <0.0.1-0", c("0", "0", "0"))
        assertEquals(">=0.0.0", c("*", null, null))
        assertEquals(">=0.0.0", c("x", "1", "1"))
        assertEquals(">=0.0.0 <1.0.0-0", c("0", "x", null))
        assertEquals(">=0.0.0 <1.0.0-0", c("0", null, null))
        assertEquals(">=5.0.0 <6.0.0-0", c("5", "x", null))
        assertEquals(">=0.0.0 <0.1.0-0", c("0", "0", "x"))
        assertEquals(">=0.0.0 <0.1.0-0", c("0", "0", null))
        assertEquals(">=1.2.0 <2.0.0-0", c("1", "2", "x"))
        assertEquals(">=1.2.0 <2.0.0-0", c("1", "2", null))
        assertEquals(">=1.2.0 <2.0.0-0", c("1", "2", null, "ignored", "ignored"))
        assertEquals(">=0.2.0 <0.3.0-0", c("0", "2", "x"))
        assertEquals(">=0.2.0 <0.3.0-0", c("0", "2", null))
        assertEquals(">=0.5.0 <0.6.0-0", c("0", "5", "*"))
        val zeroRange = b.buildCondition("^", VersionDescriptor("0", "0", "x"))
        assertIs<RangeCondition>(zeroRange)
        assertSame(Condition.greaterThanMin, zeroRange.start)
        val zeroMinor = b.buildCondition("^", VersionDescriptor("0", "x", null))
        assertIs<RangeCondition>(zeroMinor)
        assertSame(Condition.greaterThanMin, zeroMinor.start)
        assertEquals("1.0.0-0", zeroMinor.end.version.toString())
        val e = assertFailsWith<ConstraintFormatException> { b.buildCondition("^", VersionDescriptor("0", "q", "x")) }
        assertTrue(e.message!!.startsWith("Invalid MINOR number"))
    }

    // Parsers

    @Test
    fun parserSeparators() {
        assertEquals("|", OperatorConditionParser().orSeparator)
        assertEquals("|", HyphenConditionParser().orSeparator)
        assertEquals("|", MavenStyleParser().orSeparator)
    }

    @Test
    fun operatorParserDirect() {
        val p = OperatorConditionParser()
        fun parse(s: String): Condition {
            val m = p.regex.find(s)!!
            return p.parseCondition(m)
        }
        assertEquals(">=1.2.3", str(parse(">=1.2.3")))
        assertEquals(">=1.2.3-a+b <=1.2.3-a+b", str(parse("1.2.3-a+b")))
        assertEquals(">=1.2.3-a+b <2.0.0-0", str(parse("^1.2.3-a+b")))
        assertEquals(">=1.2.3 <1.3.0-0", str(parse("~1.2.3")))
        assertEquals(">=1.0.0 <2.0.0-0", str(parse("1.x")))
    }

    @Test
    fun hyphenParserDirect() {
        val p = HyphenConditionParser()
        fun parse(s: String): Condition = p.parseCondition(p.regex.find(s)!!)
        assertEquals(">=1.2.3-a+b <=2.3.4-c+d", str(parse("1.2.3-a+b - 2.3.4-c+d")))
        assertEquals(">=1.0.0 <3.0.0-0", str(parse("1 - 2")))
        assertEquals(">=1.0.0", str(parse("1 - x")))
        assertEquals(">=1.2.3", str(parse("1.2.3 - *")))
        assertEquals(">=0.0.0", str(parse("* - *")))
        assertEquals(">=0.0.0 <=2.0.0", str(parse("* - 2.0.0")))
    }

    @Test
    fun conditionParserDefaultSeparator() {
        val p =
            object : ConditionParser {
                override val regex = Regex("a")

                override fun parseCondition(match: MatchResult): Condition = Condition.greaterThanMin
            }
        assertEquals("|", p.orSeparator)
    }

    @Test
    fun parseFormatWithCustomParser() {
        val p =
            object : ConditionParser {
                override val regex = Regex("(\\d+)")
                override val orSeparator = ";"

                override fun parseCondition(match: MatchResult): Condition =
                    EqualityCondition(EqualityOp.EQUAL, Version(major = match.groupValues[1].toInt()))
            }
        assertEquals("=1.0.0 || =2.0.0", Constraint.parseFormat("1;2", p).toString())
        assertEquals("=1.0.0", Constraint.parseFormat("1;;", p).toString())
        assertEquals(">=0.0.0", Constraint.parseFormat("  ", p).toString())
        assertFailsWith<ConstraintFormatException> { Constraint.parseFormat("1;abc", p) }
        assertEquals("Invalid constraint: abc", assertFailsWith<ConstraintFormatException> { Constraint.parseFormat("1;abc", p) }.message)
        assertEquals("Invalid constraint: ;", assertFailsWith<ConstraintFormatException> { Constraint.parseFormat(";", p) }.message)
    }

    @Test
    fun parseFormatWithPreProcessor() {
        val p =
            object : PreProcessingConditionParser {
                override val regex = Regex("(\\d+)")

                override fun preProcessConstraint(constraint: String) = constraint.replace("OR", "|")

                override fun parseCondition(match: MatchResult): Condition =
                    EqualityCondition(EqualityOp.EQUAL, Version(major = match.groupValues[1].toInt()))
            }
        assertEquals("=1.0.0 || =2.0.0", Constraint.parseFormat("1OR2", p).toString())
    }

    @Test
    fun operatorParserRejectsUnknownOperator() {
        val match = Regex("(#)(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?(?:-(\\w+))?(?:\\+(\\w+))?").find("#1.2")!!
        val e = assertFailsWith<ConstraintFormatException> { OperatorConditionParser().parseCondition(match) }
        assertEquals("Invalid operator: # in 1.2", e.message)
    }

    @Test
    fun parserOrSeparatorThroughInterface() {
        val parsers: List<ConditionParser> = listOf(OperatorConditionParser(), HyphenConditionParser(), MavenStyleParser())
        for (p in parsers) assertEquals("|", p.orSeparator)
    }
}
