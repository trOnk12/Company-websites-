package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private fun v(text: String) = Version.parse(text)

private fun desc(
    major: String,
    minor: String? = null,
    patch: String? = null,
    pre: String? = null,
    build: String? = null,
) = VersionDescriptor(major, minor, patch, pre, build)

class ConditionBuilderTest {
    private val operator = OperatorConditionBuilder()
    private val tilde = TildeConditionBuilder()
    private val caret = CaretConditionBuilder()

    @Test
    fun acceptedOperators() {
        assertContentEquals(arrayOf("=", "!=", "", ">", ">=", "=>", "<", "<=", "=<"), operator.acceptedOperators)
        assertContentEquals(arrayOf("~>", "~"), tilde.acceptedOperators)
        assertContentEquals(arrayOf("^"), caret.acceptedOperators)
    }

    @Test
    fun everyAcceptedOperatorIsParsedByTheOperatorBuilderOnly() {
        for (op in operator.acceptedOperators) op.toOperator()
        for (op in tilde.acceptedOperators + caret.acceptedOperators) {
            assertFailsWith<ConstraintFormatException> { op.toOperator() }
        }
    }

    // ---- OperatorConditionBuilder, concrete versions ----

    @Test
    fun equalsOperatorBuildsPointRange() {
        for (op in listOf("=", "")) {
            val c = operator.buildCondition(op, desc("1", "2", "3"))
            assertIs<RangeCondition>(c)
            assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.start.operator)
            assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, c.end.operator)
            assertEquals(v("1.2.3"), c.start.version)
            assertEquals(v("1.2.3"), c.end.version)
        }
    }

    @Test
    fun notEqualsOperatorBuildsNonIntersectingRange() {
        val c = operator.buildCondition("!=", desc("1", "2", "3"))
        assertIs<NonIntersectingRangeCondition>(c)
        assertEquals(LowerBoundOp.GREATER_THAN, c.lower.operator)
        assertEquals(UpperBoundOp.LESS_THAN, c.upper.operator)
        assertEquals(v("1.2.3"), c.lower.version)
        assertEquals(v("1.2.3"), c.upper.version)
    }

    @ParameterizedTest
    @CsvSource(
        ">,GREATER_THAN",
        ">=,GREATER_THAN_OR_EQUAL",
        "=>,GREATER_THAN_OR_EQUAL",
    )
    fun lowerOperatorsBuildLowerBounds(
        text: String,
        expected: LowerBoundOp,
    ) {
        val c = operator.buildCondition(text, desc("1", "2", "3"))
        assertIs<LowerBoundCondition>(c)
        assertEquals(expected, c.operator)
        assertEquals(v("1.2.3"), c.version)
    }

    @ParameterizedTest
    @CsvSource(
        "<,LESS_THAN",
        "<=,LESS_THAN_OR_EQUAL",
        "=<,LESS_THAN_OR_EQUAL",
    )
    fun upperOperatorsBuildUpperBounds(
        text: String,
        expected: UpperBoundOp,
    ) {
        val c = operator.buildCondition(text, desc("1", "2", "3"))
        assertIs<UpperBoundCondition>(c)
        assertEquals(expected, c.operator)
        assertEquals(v("1.2.3"), c.version)
    }

    @Test
    fun invalidOperatorIsRejectedByTheOperatorBuilder() {
        assertFailsWith<ConstraintFormatException> { operator.buildCondition("^", desc("1", "2", "3")) }
    }

    // ---- OperatorConditionBuilder, wildcards ----

    @Test
    fun operatorsOnWildcardRanges() {
        val d = desc("1", "2", "x")
        // 1.2.x == [1.2.0, 1.3.0-0)
        val eq = operator.buildCondition("=", d)
        assertIs<RangeCondition>(eq)
        assertEquals(v("1.2.0"), eq.start.version)

        val ne = operator.buildCondition("!=", d)
        assertIs<NonIntersectingRangeCondition>(ne)
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, ne.lower.operator)
        assertEquals(UpperBoundOp.LESS_THAN, ne.upper.operator)

        val lt = operator.buildCondition("<", d)
        assertIs<UpperBoundCondition>(lt)
        assertEquals(UpperBoundOp.LESS_THAN, lt.operator)
        assertEquals(v("1.2.0"), lt.version)

        val le = operator.buildCondition("<=", d)
        assertIs<UpperBoundCondition>(le)
        assertEquals(UpperBoundOp.LESS_THAN, le.operator)
        assertEquals(v("1.3.0").copy(preRelease = ""), le.version)

        val gt = operator.buildCondition(">", d)
        assertIs<LowerBoundCondition>(gt)
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, gt.operator)
        assertEquals(v("1.3.0").copy(preRelease = ""), gt.version)

        val ge = operator.buildCondition(">=", d)
        assertIs<LowerBoundCondition>(ge)
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, ge.operator)
        assertEquals(v("1.2.0"), ge.version)
    }

    @Test
    fun wildcardOperatorSemanticsMatchTheIntuition() =
        runBlocking {
            checkAll(smallInt, smallInt, stableVersion) { major, minor, x ->
                val d = desc("$major", "$minor", "*")
                val inside = x.major == major && x.minor == minor
                val below = x < Version(major, minor, 0)
                val above = x.major > major || (x.major == major && x.minor > minor)

                operator.buildCondition("=", d).isSatisfiedBy(x) shouldBe inside
                operator.buildCondition("", d).isSatisfiedBy(x) shouldBe inside
                operator.buildCondition("!=", d).isSatisfiedBy(x) shouldBe !inside
                operator.buildCondition("<", d).isSatisfiedBy(x) shouldBe below
                operator.buildCondition(">=", d).isSatisfiedBy(x) shouldBe !below
                operator.buildCondition("<=", d).isSatisfiedBy(x) shouldBe !above
                operator.buildCondition(">", d).isSatisfiedBy(x) shouldBe above
            }
        }

    @Test
    fun partialVersionsBehaveLikeWildcards() =
        runBlocking {
            checkAll(smallInt, stableVersion, Arb.element("=", "!=", "<", "<=", ">", ">=")) { major, x, op ->
                val partial = operator.buildCondition(op, desc("$major"))
                val wild = operator.buildCondition(op, desc("$major", "x", "x"))
                partial.isSatisfiedBy(x) shouldBe wild.isSatisfiedBy(x)
            }
        }

    @Test
    fun concreteOperatorSemanticsMatchVersionOrdering() =
        runBlocking {
            checkAll(stableVersion, stableVersion) { target, x ->
                val d = desc("${target.major}", "${target.minor}", "${target.patch}")
                operator.buildCondition("=", d).isSatisfiedBy(x) shouldBe (x == target)
                operator.buildCondition("!=", d).isSatisfiedBy(x) shouldBe (x != target)
                operator.buildCondition(">", d).isSatisfiedBy(x) shouldBe (x > target)
                operator.buildCondition(">=", d).isSatisfiedBy(x) shouldBe (x >= target)
                operator.buildCondition("<", d).isSatisfiedBy(x) shouldBe (x < target)
                operator.buildCondition("<=", d).isSatisfiedBy(x) shouldBe (x <= target)
            }
        }

    @Test
    fun fullWildcardOperators() {
        for (op in listOf("=", "", ">=", "<=")) {
            val c = operator.buildCondition(op, desc("*"))
            assertIs<LowerBoundCondition>(c)
            assertEquals(Version.min, c.version)
        }
        for (op in listOf(">", "<", "!=")) {
            val c = operator.buildCondition(op, desc("x"))
            assertIs<UpperBoundCondition>(c)
            assertFalse(c.isSatisfiedBy(v("0.0.0")))
            assertFalse(c.isSatisfiedBy(v("5.0.0")))
        }
    }

    // ---- Tilde ----

    @Test
    fun tildeBuildsPatchLevelRange() {
        for (op in tilde.acceptedOperators) {
            val c = tilde.buildCondition(op, desc("1", "2", "3"))
            assertIs<RangeCondition>(c)
            assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.start.operator)
            assertEquals(v("1.2.3"), c.start.version)
            assertEquals(UpperBoundOp.LESS_THAN, c.end.operator)
            assertEquals(v("1.3.0").copy(preRelease = ""), c.end.version)
        }
    }

    @Test
    fun tildeSemanticsMatchTheIntuition() =
        runBlocking {
            checkAll(stableVersion, stableVersion) { target, x ->
                val d = desc("${target.major}", "${target.minor}", "${target.patch}")
                val expected = x >= target && x.major == target.major && x.minor == target.minor
                tilde.buildCondition("~", d).isSatisfiedBy(x) shouldBe expected
            }
        }

    @Test
    fun tildeKeepsPreReleaseOfTheStart() {
        val c = tilde.buildCondition("~", desc("1", "2", "3", "beta", "b1"))
        assertIs<RangeCondition>(c)
        assertEquals("beta", c.start.version.preRelease)
        assertEquals("b1", c.start.version.buildMetadata)
        assertTrue(c.isSatisfiedBy(v("1.2.3")))
        assertFalse(c.isSatisfiedBy(v("1.2.3-alpha")))
    }

    @Test
    fun tildeWithWildcardsFallsBackToDescriptorRange() {
        val one = tilde.buildCondition("~", desc("1"))
        assertIs<RangeCondition>(one)
        assertEquals(v("1.0.0"), one.start.version)
        assertEquals(v("2.0.0").copy(preRelease = ""), one.end.version)

        val oneTwo = tilde.buildCondition("~>", desc("1", "2"))
        assertIs<RangeCondition>(oneTwo)
        assertEquals(v("1.2.0"), oneTwo.start.version)
        assertEquals(v("1.3.0").copy(preRelease = ""), oneTwo.end.version)

        val any = tilde.buildCondition("~", desc("*"))
        assertIs<LowerBoundCondition>(any)
        assertEquals(Version.min, any.version)
    }

    // ---- Caret ----

    @Test
    fun caretOnConcreteVersions() {
        fun end(text: String): Version {
            val (a, b, c) = text.split(".")
            return (caret.buildCondition("^", desc(a, b, c)) as RangeCondition).end.version
        }
        assertEquals(v("2.0.0").copy(preRelease = ""), end("1.2.3"))
        assertEquals(v("0.3.0").copy(preRelease = ""), end("0.2.3"))
        assertEquals(v("0.0.4").copy(preRelease = ""), end("0.0.3"))
        assertEquals(v("0.0.1").copy(preRelease = ""), end("0.0.0"))
    }

    @Test
    fun caretStartIsTheGivenVersion() {
        val c = caret.buildCondition("^", desc("1", "2", "3", "rc.1", "bm"))
        assertIs<RangeCondition>(c)
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.start.operator)
        assertEquals(v("1.2.3-rc.1"), c.start.version)
        assertEquals("bm", c.start.version.buildMetadata)
        assertEquals(UpperBoundOp.LESS_THAN, c.end.operator)
    }

    @Test
    fun caretSemanticsOnStableVersions() =
        runBlocking {
            checkAll(stableVersion, stableVersion) { target, x ->
                val d = VersionDescriptor("${target.major}", "${target.minor}", "${target.patch}")
                val upper =
                    when {
                        target.major > 0 -> Version(target.major + 1)
                        target.minor > 0 -> Version(0, target.minor + 1)
                        else -> Version(0, 0, target.patch + 1)
                    }
                caret.buildCondition("^", d).isSatisfiedBy(x) shouldBe (x >= target && x < upper)
            }
        }

    @Test
    fun caretOnWildcards() {
        val full = caret.buildCondition("^", desc("*"))
        assertIs<LowerBoundCondition>(full)
        assertEquals(Version.min, full.version)

        // ^0.x -> >=0.0.0 <1.0.0-0
        val zeroMinorWild = caret.buildCondition("^", desc("0", "x"))
        assertIs<RangeCondition>(zeroMinorWild)
        assertEquals(Version.min, zeroMinorWild.start.version)
        assertEquals(v("1.0.0").copy(preRelease = ""), zeroMinorWild.end.version)

        // ^1.x -> >=1.0.0 <2.0.0-0
        val oneMinorWild = caret.buildCondition("^", desc("1", "x"))
        assertIs<RangeCondition>(oneMinorWild)
        assertEquals(v("1.0.0"), oneMinorWild.start.version)
        assertEquals(v("2.0.0").copy(preRelease = ""), oneMinorWild.end.version)

        // ^0.0.x -> >=0.0.0 <0.1.0-0
        val zeroZeroPatchWild = caret.buildCondition("^", desc("0", "0", "x"))
        assertIs<RangeCondition>(zeroZeroPatchWild)
        assertEquals(Version.min, zeroZeroPatchWild.start.version)
        assertEquals(v("0.1.0").copy(preRelease = ""), zeroZeroPatchWild.end.version)

        // ^1.2.x -> >=1.2.0 <2.0.0-0
        val oneTwoPatchWild = caret.buildCondition("^", desc("1", "2", "x"))
        assertIs<RangeCondition>(oneTwoPatchWild)
        assertEquals(v("1.2.0"), oneTwoPatchWild.start.version)
        assertEquals(v("2.0.0").copy(preRelease = ""), oneTwoPatchWild.end.version)

        // ^0.2.x -> >=0.2.0 <0.3.0-0
        val zeroTwoPatchWild = caret.buildCondition("^", desc("0", "2", "x"))
        assertIs<RangeCondition>(zeroTwoPatchWild)
        assertEquals(v("0.2.0"), zeroTwoPatchWild.start.version)
        assertEquals(v("0.3.0").copy(preRelease = ""), zeroTwoPatchWild.end.version)
    }

    @Test
    fun caretWithPartialVersionsEqualsWildcardVersions() =
        runBlocking {
            checkAll(smallInt, smallInt, stableVersion) { major, minor, x ->
                caret.buildCondition("^", desc("$major")).isSatisfiedBy(x) shouldBe
                    caret.buildCondition("^", desc("$major", "x", "x")).isSatisfiedBy(x)
                caret.buildCondition("^", desc("$major", "$minor")).isSatisfiedBy(x) shouldBe
                    caret.buildCondition("^", desc("$major", "$minor", "x")).isSatisfiedBy(x)
            }
        }
}
