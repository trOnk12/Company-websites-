package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.satisfies
import io.github.z4kn4fein.semver.satisfiesAll
import io.github.z4kn4fein.semver.satisfiesAny
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun v(text: String) = Version.parse(text)

private fun String.accepts(vararg versions: String) {
    val c = toConstraint()
    for (x in versions) assertTrue(c.isSatisfiedBy(v(x)), "'$this' should accept $x")
}

private fun String.rejects(vararg versions: String) {
    val c = toConstraint()
    for (x in versions) assertFalse(c.isSatisfiedBy(v(x)), "'$this' should reject $x")
}

class ConstraintTest {
    // ---- basics ----

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "   ", "\t", "\n"])
    fun blankStringMatchesEveryStableVersion(text: String) {
        val c = Constraint.parse(text)
        assertEquals(">=0.0.0", c.toString())
        assertTrue(c.isSatisfiedBy(v("0.0.0")))
        assertTrue(c.isSatisfiedBy(v("99.99.99")))
        assertFalse(c.isSatisfiedBy(v("0.0.0-alpha")))
    }

    @Test
    fun blankConstraintsAreEqual() {
        assertEquals(Constraint.parse(""), Constraint.parse("  "))
        assertEquals(Constraint.parse(""), Constraint.parse(">=0.0.0"))
        assertEquals(Constraint.parse("").hashCode(), Constraint.parse("*").hashCode())
    }

    @Test
    fun operatorExamples() {
        ">1.2.3".accepts("1.2.4", "2.0.0")
        ">1.2.3".rejects("1.2.3", "1.2.2", "1.2.3-rc.1")
        ">=1.2.3".accepts("1.2.3", "1.3.0")
        ">=1.2.3".rejects("1.2.2")
        "<1.2.3".accepts("1.2.2", "0.0.1")
        "<1.2.3".rejects("1.2.3", "1.2.4")
        "<=1.2.3".accepts("1.2.3", "1.2.2")
        "<=1.2.3".rejects("1.2.4")
        "=1.2.3".accepts("1.2.3", "1.2.3+build")
        "=1.2.3".rejects("1.2.4", "1.2.2", "1.2.3-alpha")
        "1.2.3".accepts("1.2.3")
        "1.2.3".rejects("1.2.4")
        "!=1.2.3".accepts("1.2.4", "1.2.2", "1.2.3-alpha")
        "!=1.2.3".rejects("1.2.3")
        "=>1.2.3".accepts("1.2.3")
        "=<1.2.3".accepts("1.2.3")
    }

    @Test
    fun spacesAndPrefixesAreTolerated() {
        ">= 1.2.3".accepts("1.2.3")
        ">=v1.2.3".accepts("1.2.3")
        "v1.2.3".accepts("1.2.3")
        "=  v1.2.3".accepts("1.2.3")
        "  >=1.0.0   <2.0.0  ".accepts("1.5.0")
    }

    @Test
    fun andConditionsAreIntersected() {
        ">=1.0.0 <2.0.0".accepts("1.0.0", "1.9.9")
        ">=1.0.0 <2.0.0".rejects("0.9.9", "2.0.0")
        ">1.0.0 <=2.0.0".accepts("1.0.1", "2.0.0")
        ">1.0.0 <=2.0.0".rejects("1.0.0", "2.0.1")
        ">=1.0.0 >=1.5.0 <3.0.0 <2.0.0".accepts("1.5.0", "1.9.0")
        ">=1.0.0 >=1.5.0 <3.0.0 <2.0.0".rejects("1.4.9", "2.0.0")
    }

    @Test
    fun orConditionsAreUnioned() {
        "<1.0.0 || >=2.0.0".accepts("0.5.0", "2.0.0", "3.0.0")
        "<1.0.0 || >=2.0.0".rejects("1.0.0", "1.5.0")
        "1.0.0|2.0.0|3.0.0".accepts("1.0.0", "2.0.0", "3.0.0")
        "1.0.0|2.0.0|3.0.0".rejects("1.5.0", "4.0.0")
        "1.0.0 || || 2.0.0".accepts("1.0.0", "2.0.0")
        "1.0.0 ||".accepts("1.0.0")
        "|| 1.0.0".accepts("1.0.0")
    }

    @Test
    fun notEqualsCombinesWithOtherConditions() {
        ">=1.0.0 !=1.5.0".accepts("1.0.0", "1.4.9", "1.5.1", "9.0.0")
        ">=1.0.0 !=1.5.0".rejects("0.9.9", "1.5.0")
        "!=1.5.0 <2.0.0".accepts("1.0.0", "1.4.9", "1.5.1")
        "!=1.5.0 <2.0.0".rejects("1.5.0", "2.0.0")
        ">=1.0.0 <3.0.0 !=2.0.0".accepts("1.0.0", "1.9.9", "2.0.1")
        ">=1.0.0 <3.0.0 !=2.0.0".rejects("2.0.0", "0.9.0", "3.0.0")
    }

    @Test
    fun wildcards() {
        "*".accepts("0.0.0", "5.5.5")
        "x".accepts("1.0.0")
        "X".accepts("1.0.0")
        "1.x".accepts("1.0.0", "1.99.1")
        "1.x".rejects("0.9.9", "2.0.0", "2.0.0-alpha")
        "1.*".accepts("1.5.5")
        "1".accepts("1.0.0", "1.9.9")
        "1".rejects("2.0.0")
        "1.2.x".accepts("1.2.0", "1.2.9")
        "1.2.x".rejects("1.3.0", "1.1.9")
        "1.2".accepts("1.2.7")
        "1.2".rejects("1.3.0")
        ">1.2.x".accepts("1.3.0", "2.0.0")
        ">1.2.x".rejects("1.2.9")
        ">=1.2.x".accepts("1.2.0")
        "<1.2.x".accepts("1.1.9")
        "<1.2.x".rejects("1.2.0")
        "<=1.2.x".accepts("1.2.9")
        "<=1.2.x".rejects("1.3.0")
        "!=1.2.x".accepts("1.3.0", "1.1.0")
        "!=1.2.x".rejects("1.2.5")
        ">*".rejects("1.0.0")
        "<*".rejects("1.0.0")
        "!=*".rejects("1.0.0")
    }

    @Test
    fun tilde() {
        "~1.2.3".accepts("1.2.3", "1.2.9")
        "~1.2.3".rejects("1.2.2", "1.3.0")
        "~>1.2.3".accepts("1.2.3", "1.2.9")
        "~>1.2.3".rejects("1.3.0")
        "~1.2".accepts("1.2.0", "1.2.9")
        "~1.2".rejects("1.3.0")
        "~1".accepts("1.0.0", "1.9.9")
        "~1".rejects("2.0.0")
        "~*".accepts("7.0.0")
    }

    @Test
    fun caret() {
        "^1.2.3".accepts("1.2.3", "1.9.9")
        "^1.2.3".rejects("1.2.2", "2.0.0")
        "^0.2.3".accepts("0.2.3", "0.2.9")
        "^0.2.3".rejects("0.3.0", "0.2.2")
        "^0.0.3".accepts("0.0.3")
        "^0.0.3".rejects("0.0.4", "0.0.2")
        "^0.0.0".accepts("0.0.0")
        "^0.0.0".rejects("0.0.1")
        "^1.x".accepts("1.9.0")
        "^1.x".rejects("2.0.0")
        "^0.x".accepts("0.9.0")
        "^0.x".rejects("1.0.0")
        "^0.0.x".accepts("0.0.5")
        "^0.0.x".rejects("0.1.0")
        "^1.2.x".accepts("1.9.0")
        "^1.2.x".rejects("2.0.0", "1.1.9")
        "^*".accepts("9.9.9")
    }

    @Test
    fun hyphenRanges() {
        "1.2.3 - 2.3.4".accepts("1.2.3", "2.0.0", "2.3.4")
        "1.2.3 - 2.3.4".rejects("1.2.2", "2.3.5")
        "1.2 - 2.3".accepts("1.2.0", "2.3.9")
        "1.2 - 2.3".rejects("2.4.0", "1.1.9")
        "1 - 2".accepts("1.0.0", "2.9.9")
        "1 - 2".rejects("3.0.0")
        "1.2.3 - 2".accepts("2.5.0")
        "1.2.3 - 2".rejects("3.0.0")
        "1.2.x - 2.3.x".accepts("1.2.0", "2.3.9")
        "v1.0.0 - v2.0.0".accepts("1.5.0")
        "1.0.0 - 2.0.0 || 4.0.0 - 5.0.0".accepts("1.5.0", "4.5.0")
        "1.0.0 - 2.0.0 || 4.0.0 - 5.0.0".rejects("3.0.0")
    }

    @Test
    fun preReleaseVersions() {
        ">=1.0.0-alpha".accepts("1.0.0-alpha", "1.0.0-beta", "1.0.0", "1.0.1")
        ">=1.0.0-alpha".rejects("0.9.9")
        "<1.0.0".accepts("1.0.0-rc.1")
        "=1.0.0-rc.1".accepts("1.0.0-rc.1")
        "=1.0.0-rc.1".rejects("1.0.0-rc.2", "1.0.0")
        "^1.0.0-rc.1".accepts("1.0.0-rc.1", "1.0.0", "1.5.0")
        "~1.2.3-beta".accepts("1.2.3-beta", "1.2.3", "1.2.9")
        "~1.2.3-beta".rejects("1.2.3-alpha")
    }

    @Test
    fun buildMetadataIsIgnoredInMatching() {
        "=1.2.3+abc".accepts("1.2.3", "1.2.3+xyz")
        ">=1.2.3+abc".accepts("1.2.3")
    }

    // ---- errors ----

    @ParameterizedTest
    @ValueSource(
        strings = [
            "abc", "1.2.3.4", ">>1.0.0", "1.0.0 <", "1.2.3 foo", "^", "~", "1.0.0 - ", "> =1.0.0",
            "01.2.3", "1.02.3", "1.2.3-", "1.2.3+", "1.2.x.4", "a.b.c", "!1.0.0",
        ],
    )
    fun invalidConstraintsThrow(text: String) {
        assertFailsWith<ConstraintFormatException> { Constraint.parse(text) }
        assertNull(text.toConstraintOrNull())
    }

    @Test
    fun onlyEmptyOrSegmentsThrow() {
        for (text in listOf("|", "||", "| |", " | | ")) {
            val ex = assertFailsWith<ConstraintFormatException>(text) { Constraint.parse(text) }
            assertEquals("Invalid constraint: $text", ex.message)
        }
    }

    @Test
    fun invalidSegmentMessageNamesTheSegment() {
        val ex = assertFailsWith<ConstraintFormatException> { Constraint.parse("1.0.0 || foo") }
        assertEquals("Invalid constraint:  foo", ex.message)
    }

    @Test
    fun impossibleRangesThrow() {
        val ex = assertFailsWith<ConstraintFormatException> { Constraint.parse(">=2.0.0 <1.0.0") }
        assertEquals("Condition produces an invalid range: >=2.0.0 <1.0.0", ex.message)
        assertFailsWith<ConstraintFormatException> { Constraint.parse(">2.0.0 <=1.0.0") }
    }

    @Test
    fun invertedHyphenRangeIsAcceptedButMatchesNothing() {
        // current behaviour: unlike ">=2.0.0 <=1.0.0", a hyphen range is not validated for direction
        val c = Constraint.parse("2.0.0 - 1.0.0")
        assertEquals(">=2.0.0 <=1.0.0", c.toString())
        for (x in listOf("0.5.0", "1.0.0", "1.5.0", "2.0.0", "3.0.0")) assertFalse(c.isSatisfiedBy(v(x)))
    }

    @Test
    fun conflictingNegativeRangesThrow() {
        assertFailsWith<ConstraintFormatException> { Constraint.parse(">=3.0.0 <4.0.0 !=1.0.0 =2.0.0") }
    }

    @Test
    fun majorWildcardIgnoresTheRestOfTheVersion() {
        assertEquals(Constraint.parse("*"), Constraint.parse("*.2.3"))
        assertEquals(">=0.0.0", Constraint.parse("x.1").toString())
    }

    @Test
    fun toConstraintOrNull() {
        assertNull("garbage".toConstraintOrNull())
        assertEquals(Constraint.parse(">=1.0.0"), ">=1.0.0".toConstraintOrNull())
        assertEquals(Constraint.parse(""), "".toConstraintOrNull())
    }

    // ---- toString / format ----

    @Test
    fun toStringUsesTheDefaultFormatter() {
        assertEquals(">=1.2.3", ">=1.2.3".toConstraint().toString())
        assertEquals("=1.2.3", "1.2.3".toConstraint().toString())
        assertEquals("!=1.2.3", "!=1.2.3".toConstraint().toString())
        assertEquals(">=1.0.0 <2.0.0-0", "1.x".toConstraint().toString())
        assertEquals(">=1.2.3 <1.3.0-0", "~1.2.3".toConstraint().toString())
        assertEquals(">=1.2.3 <2.0.0-0", "^1.2.3".toConstraint().toString())
        assertEquals(">=1.0.0 <2.0.0 || >=3.0.0 <4.0.0", ">=1.0.0 <2.0.0 || >=3.0.0 <4.0.0".toConstraint().toString())
        assertEquals("<1.0.0 || >=2.0.0", "<1.0.0 || >=2.0.0".toConstraint().toString())
        assertEquals(Constraint.defaultFormatter.orSeparator, " || ")
    }

    @Test
    fun formatWithCustomFormatter() {
        val c = ">=1.0.0 <2.0.0 || 3.0.0".toConstraint()
        val formatter =
            object : ConditionFormatter {
                override val orSeparator: String = " OR "

                override fun formatCondition(condition: Condition): String = condition::class.simpleName!!
            }
        assertEquals("RangeCondition OR EqualityCondition", c.format(formatter))
    }

    @Test
    fun formattedConstraintReparsesToAnEqualConstraint() =
        runBlocking {
            val ops = Arb.element("", "=", "!=", ">", ">=", "<", "<=", "~", "^")
            val segments = Arb.list(Arb.element("1.2.3", "0.4.5", "2.x", "1.2", "3", "0.0.0", "*", "1.2.3-rc.1"), 1..3)
            checkAll(ops, segments, Arb.element(" ", " || ", "|")) { op, versions, sep ->
                val text = versions.joinToString(sep) { "$op$it" }
                val parsed = text.toConstraintOrNull() ?: return@checkAll
                Constraint.parse(parsed.toString()) shouldBe parsed
            }
        }

    // ---- equality ----

    @Test
    fun equalityIsBasedOnTheNormalisedForm() {
        assertEquals(">=1.0.0 <2.0.0-0".toConstraint(), "1.x".toConstraint())
        assertEquals("^1.2.3".toConstraint(), ">=1.2.3 <2.0.0-0".toConstraint())
        assertEquals("~1.2.3".toConstraint(), ">=1.2.3 <1.3.0-0".toConstraint())
        assertEquals("1.2.3".toConstraint(), "=1.2.3".toConstraint())
        assertEquals("1.2.3".toConstraint().hashCode(), "=1.2.3".toConstraint().hashCode())
        assertEquals("1.2.3 - 2.0.0".toConstraint(), ">=1.2.3 <=2.0.0".toConstraint())
        assertNotEquals("1.2.3".toConstraint(), "1.2.4".toConstraint())
        assertNotEquals<Any?>("1.2.3".toConstraint(), "=1.2.3")
        assertFalse("1.2.3".toConstraint().equals(null))
        assertNotEquals("<1.0.0 || >2.0.0".toConstraint(), ">2.0.0 || <1.0.0".toConstraint())
    }

    // ---- extension functions ----

    @Test
    fun satisfiedByExtensions() {
        val c = ">=1.0.0 <2.0.0".toConstraint()
        assertTrue(c satisfiedBy v("1.5.0"))
        assertFalse(c satisfiedBy v("2.5.0"))
        assertTrue(c satisfiedByAll listOf(v("1.0.0"), v("1.9.9")))
        assertFalse(c satisfiedByAll listOf(v("1.0.0"), v("2.0.0")))
        assertTrue(c satisfiedByAll emptyList())
        assertTrue(c satisfiedByAny listOf(v("0.1.0"), v("1.9.9")))
        assertFalse(c satisfiedByAny listOf(v("0.1.0"), v("2.0.0")))
        assertFalse(c satisfiedByAny emptyList())
    }

    @Test
    fun versionSideExtensions() {
        val c = "^1.0.0".toConstraint()
        assertTrue(v("1.2.0") satisfies c)
        assertFalse(v("2.0.0") satisfies c)
        assertTrue(v("1.2.0") satisfiesAll listOf(c, "<1.5.0".toConstraint()))
        assertFalse(v("1.6.0") satisfiesAll listOf(c, "<1.5.0".toConstraint()))
        assertTrue(v("2.0.0") satisfiesAny listOf(c, ">=2.0.0".toConstraint()))
        assertFalse(v("0.1.0") satisfiesAny listOf(c, ">=2.0.0".toConstraint()))
    }

    // ---- Maven ----

    @Test
    fun mavenParsing() {
        "[1.0.0]".toMavenConstraint().let {
            assertTrue(it.isSatisfiedBy(v("1.0.0")))
            assertFalse(it.isSatisfiedBy(v("1.0.1")))
        }
        "1.0.0".toMavenConstraint().let {
            assertTrue(it.isSatisfiedBy(v("1.0.0")))
            assertTrue(it.isSatisfiedBy(v("5.0.0")))
            assertFalse(it.isSatisfiedBy(v("0.9.0")))
        }
        "[1.0,2.0)".toMavenConstraint().let {
            assertTrue(it.isSatisfiedBy(v("1.0.0")))
            assertTrue(it.isSatisfiedBy(v("1.9.9")))
            assertFalse(it.isSatisfiedBy(v("2.0.0")))
        }
        "(1.0,2.0]".toMavenConstraint().let {
            assertFalse(it.isSatisfiedBy(v("1.0.0")))
            assertTrue(it.isSatisfiedBy(v("2.0.0")))
        }
        "[1.0,)".toMavenConstraint().let {
            assertTrue(it.isSatisfiedBy(v("99.0.0")))
            assertFalse(it.isSatisfiedBy(v("0.9.0")))
        }
        "(1.0,)".toMavenConstraint().let {
            assertFalse(it.isSatisfiedBy(v("1.0.0")))
            assertTrue(it.isSatisfiedBy(v("1.0.1")))
        }
        "(,2.0]".toMavenConstraint().let {
            assertTrue(it.isSatisfiedBy(v("2.0.0")))
            assertFalse(it.isSatisfiedBy(v("2.0.1")))
        }
        "(,2.0)".toMavenConstraint().let {
            assertFalse(it.isSatisfiedBy(v("2.0.0")))
            assertTrue(it.isSatisfiedBy(v("0.0.1")))
        }
    }

    @Test
    fun mavenMultipleRanges() {
        val c = "[1.0.0,2.0.0),[3.0.0]".toMavenConstraint()
        assertTrue(c.isSatisfiedBy(v("1.5.0")))
        assertTrue(c.isSatisfiedBy(v("3.0.0")))
        assertFalse(c.isSatisfiedBy(v("2.5.0")))
        assertFalse(c.isSatisfiedBy(v("3.0.1")))

        val open = "(,1.0.0],[2.0.0,)".toMavenConstraint()
        assertTrue(open.isSatisfiedBy(v("0.5.0")))
        assertTrue(open.isSatisfiedBy(v("2.5.0")))
        assertFalse(open.isSatisfiedBy(v("1.5.0")))
    }

    @Test
    fun mavenBlankIsDefaultAndInvalidThrows() {
        assertEquals(Constraint.parse(""), "".toMavenConstraint())
        assertEquals(Constraint.parse(" "), " ".toMavenConstraint())
        assertNull("garbage".toMavenConstraintOrNull())
        assertNull("[,]".toMavenConstraintOrNull())
        assertNull("[1.0.0,2.0.0) foo".toMavenConstraintOrNull())
        assertEquals("[1.0.0]".toMavenConstraint(), "[1.0.0]".toMavenConstraintOrNull())
        assertFailsWith<ConstraintFormatException> { "[,]".toMavenConstraint() }
    }

    @Test
    fun mavenFormatting() {
        assertEquals("[1.0.0]", "=1.0.0".toConstraint().toMavenFormat())
        assertEquals("(,1.0.0),(1.0.0,)", "!=1.0.0".toConstraint().toMavenFormat())
        assertEquals("(,1.0.0)", "<1.0.0".toConstraint().toMavenFormat())
        assertEquals("(,1.0.0]", "<=1.0.0".toConstraint().toMavenFormat())
        assertEquals("(1.0.0,)", ">1.0.0".toConstraint().toMavenFormat())
        assertEquals("[1.0.0,)", ">=1.0.0".toConstraint().toMavenFormat())
        assertEquals("[1.0.0,2.0.0)", ">=1.0.0 <2.0.0".toConstraint().toMavenFormat())
        assertEquals("(1.0.0,2.0.0]", ">1.0.0 <=2.0.0".toConstraint().toMavenFormat())
        assertEquals("(,1.0.0),[2.0.0,)", "<1.0.0 || >=2.0.0".toConstraint().toMavenFormat())
        assertEquals(",", MavenStyleFormatter().orSeparator)
        assertEquals("[1.0.0,2.0.0-0)", "1.x".toConstraint().toMavenFormat())
    }

    @Test
    fun mavenFormatReparsesToAnEquivalentConstraint() =
        runBlocking {
            val sources = listOf("1.2.3", ">=1.0.0 <2.0.0", ">1.0.0", "<=3.4.5", "<1.0.0 || >=2.0.0", "^1.2.3", "~0.2.3", "1.x", "!=1.0.0 >=0.5.0")
            checkAll(Arb.element(sources), stableVersion) { src, x ->
                val original = src.toConstraint()
                val viaMaven = original.toMavenFormat().toMavenConstraint()
                viaMaven.isSatisfiedBy(x) shouldBe original.isSatisfiedBy(x)
            }
        }

    @Test
    fun parseFormatPreProcessesAndSplitsOnTheParserSeparator() {
        var preProcessed: String? = null
        val parser =
            object : PreProcessingConditionParser {
                override val regex: Regex = Regex("=(\\d)")
                override val orSeparator: String = ";"

                override fun preProcessConstraint(constraint: String): String {
                    preProcessed = constraint
                    return constraint.replace('_', ';')
                }

                override fun parseCondition(match: MatchResult): Condition =
                    EqualityCondition(EqualityOp.EQUAL, Version(match.groupValues[1].toInt()))
            }
        val c = Constraint.parseFormat("=1_=3", parser)
        assertEquals("=1_=3", preProcessed)
        assertTrue(c.isSatisfiedBy(v("1.0.0")))
        assertTrue(c.isSatisfiedBy(v("3.0.0")))
        assertFalse(c.isSatisfiedBy(v("2.0.0")))
        assertEquals("=1.0.0 || =3.0.0", c.toString())
    }

    @Test
    fun parseFormatRejectsLeftoversAndBlankInput() {
        val parser =
            object : ConditionParser {
                override val regex: Regex = Regex("=(\\d)")

                override fun parseCondition(match: MatchResult): Condition =
                    EqualityCondition(EqualityOp.EQUAL, Version(match.groupValues[1].toInt()))
            }
        assertEquals(Constraint.parse(""), Constraint.parseFormat("  ", parser))
        assertFailsWith<ConstraintFormatException> { Constraint.parseFormat("=1 junk", parser) }
        assertFailsWith<ConstraintFormatException> { Constraint.parseFormat("|", parser) }
        assertEquals("=1.0.0 || =2.0.0", Constraint.parseFormat("=1|=2", parser).toString())
    }

    // ---- properties of parsing and matching ----

    @Test
    fun comparisonOperatorsMatchVersionOrderingForAllVersions() =
        runBlocking {
            checkAll(stableVersion, stableVersion) { target, x ->
                val t = target.toString()
                Constraint.parse("=$t").isSatisfiedBy(x) shouldBe (x == target)
                Constraint.parse(t).isSatisfiedBy(x) shouldBe (x == target)
                Constraint.parse("!=$t").isSatisfiedBy(x) shouldBe (x != target)
                Constraint.parse(">$t").isSatisfiedBy(x) shouldBe (x > target)
                Constraint.parse(">=$t").isSatisfiedBy(x) shouldBe (x >= target)
                Constraint.parse("<$t").isSatisfiedBy(x) shouldBe (x < target)
                Constraint.parse("<=$t").isSatisfiedBy(x) shouldBe (x <= target)
            }
        }

    @Test
    fun comparisonOperatorsMatchVersionOrderingWithPreReleases() =
        runBlocking {
            checkAll(anyVersion, anyVersion) { target, x ->
                val t = target.toString()
                Constraint.parse(">$t").isSatisfiedBy(x) shouldBe (x > target)
                Constraint.parse(">=$t").isSatisfiedBy(x) shouldBe (x >= target)
                Constraint.parse("<$t").isSatisfiedBy(x) shouldBe (x < target)
                Constraint.parse("<=$t").isSatisfiedBy(x) shouldBe (x <= target)
                Constraint.parse("=$t").isSatisfiedBy(x) shouldBe (x == target)
            }
        }

    @Test
    fun equalAndNotEqualAreComplements() =
        runBlocking {
            checkAll(anyVersion, anyVersion) { target, x ->
                Constraint.parse("=$target").isSatisfiedBy(x) shouldBe !Constraint.parse("!=$target").isSatisfiedBy(x)
                Constraint.parse(">$target").isSatisfiedBy(x) shouldBe !Constraint.parse("<=$target").isSatisfiedBy(x)
                Constraint.parse(">=$target").isSatisfiedBy(x) shouldBe !Constraint.parse("<$target").isSatisfiedBy(x)
            }
        }

    @Test
    fun andRangeMatchesBothBounds() =
        runBlocking {
            val lo = Arb.element(">", ">=")
            val up = Arb.element("<", "<=")
            checkAll(stableVersion, stableVersion, stableVersion, lo, up) { a, b, x, l, u ->
                if (a > b) {
                    assertFailsWith<ConstraintFormatException> { Constraint.parse("$l$a $u$b") }
                } else if (a == b && (l == ">" || u == "<")) {
                    // an empty or single-point range with strict bounds; matching must still agree with both bounds
                    val c = Constraint.parse("$l$a $u$b")
                    c.isSatisfiedBy(x) shouldBe (
                        Constraint.parse("$l$a").isSatisfiedBy(x) && Constraint.parse("$u$b").isSatisfiedBy(x)
                    )
                } else {
                    val c = Constraint.parse("$l$a $u$b")
                    c.isSatisfiedBy(x) shouldBe
                        (Constraint.parse("$l$a").isSatisfiedBy(x) && Constraint.parse("$u$b").isSatisfiedBy(x))
                }
            }
        }

    @Test
    fun orMatchesEitherSide() =
        runBlocking {
            val ops = Arb.element("=", "!=", ">", ">=", "<", "<=", "~", "^")
            checkAll(ops, stableVersion, ops, stableVersion, stableVersion) { o1, a, o2, b, x ->
                val left = Constraint.parse("$o1$a")
                val right = Constraint.parse("$o2$b")
                val both = Constraint.parse("$o1$a || $o2$b")
                both.isSatisfiedBy(x) shouldBe (left.isSatisfiedBy(x) || right.isSatisfiedBy(x))
                Constraint.parse("$o2$b || $o1$a").isSatisfiedBy(x) shouldBe both.isSatisfiedBy(x)
            }
        }

    @Test
    fun orIsIdempotent() =
        runBlocking {
            val ops = Arb.element("=", "!=", ">", ">=", "<", "<=", "~", "^")
            checkAll(ops, stableVersion, stableVersion) { o, a, x ->
                Constraint.parse("$o$a || $o$a").isSatisfiedBy(x) shouldBe Constraint.parse("$o$a").isSatisfiedBy(x)
            }
        }

    @Test
    fun tildeAndCaretAreBoundedBelowByTheirVersion() =
        runBlocking {
            checkAll(stableVersion, stableVersion) { target, x ->
                if (x < target) {
                    Constraint.parse("~$target").isSatisfiedBy(x) shouldBe false
                    Constraint.parse("^$target").isSatisfiedBy(x) shouldBe false
                }
                // the target itself is always inside its own tilde and caret range
                Constraint.parse("~$target").isSatisfiedBy(target) shouldBe true
                Constraint.parse("^$target").isSatisfiedBy(target) shouldBe true
            }
        }

    @Test
    fun tildeIsNarrowerThanOrEqualToCaret() =
        runBlocking {
            checkAll(stableVersion, stableVersion) { target, x ->
                if (Constraint.parse("~$target").isSatisfiedBy(x)) {
                    Constraint.parse("^$target").isSatisfiedBy(x) shouldBe true
                }
            }
        }

    @Test
    fun hyphenRangeEqualsTwoBounds() =
        runBlocking {
            checkAll(stableVersion, stableVersion, stableVersion) { a, b, x ->
                if (a <= b) {
                    Constraint.parse("$a - $b").isSatisfiedBy(x) shouldBe Constraint.parse(">=$a <=$b").isSatisfiedBy(x)
                    Constraint.parse("$a - $b") shouldBe Constraint.parse(">=$a <=$b")
                } else {
                    Constraint.parse("$a - $b").isSatisfiedBy(x) shouldBe false
                }
            }
        }

    @Test
    fun wildcardVersionsPartitionByPrefix() =
        runBlocking {
            checkAll(smallInt, smallInt, stableVersion, Arb.element("x", "X", "*")) { major, minor, x, w ->
                Constraint.parse("$major.$w").isSatisfiedBy(x) shouldBe (x.major == major)
                Constraint.parse("$major.$minor.$w").isSatisfiedBy(x) shouldBe (x.major == major && x.minor == minor)
                Constraint.parse("$major.$minor").isSatisfiedBy(x) shouldBe (x.major == major && x.minor == minor)
                Constraint.parse("$major").isSatisfiedBy(x) shouldBe (x.major == major)
            }
        }

    @Test
    fun parsingIsInsensitiveToSurroundingWhitespace() =
        runBlocking {
            val ops = Arb.element("=", "!=", ">", ">=", "<", "<=", "~", "^")
            checkAll(ops, stableVersion, Arb.element("", " ", "  ", "\t")) { o, a, ws ->
                Constraint.parse("$ws$o$a$ws") shouldBe Constraint.parse("$o$a")
                Constraint.parse("$o$ws$a") shouldBe Constraint.parse("$o$a")
            }
        }

    @Test
    fun leadingVPrefixIsIgnored() =
        runBlocking {
            val ops = Arb.element("", "=", "!=", ">", ">=", "<", "<=", "~", "^")
            checkAll(ops, stableVersion) { o, a ->
                Constraint.parse("${o}v$a") shouldBe Constraint.parse("$o$a")
            }
        }

    @Test
    fun parseNeverThrowsAnythingButConstraintFormatException() =
        runBlocking {
            val pieces = Arb.element("1", "2.x", "*", ">", "<=", "!=", "~", "^", " ", "|", "-", ".", "v", "x", "rc", "+", "=", "[", ")")
            checkAll(Arb.list(pieces, 0..8)) { parts ->
                val text = parts.joinToString("")
                try {
                    Constraint.parse(text)
                } catch (_: ConstraintFormatException) {
                    // fine
                }
                text.toConstraintOrNull() // never throws
                text.toMavenConstraintOrNull() // never throws
            }
        }
}
