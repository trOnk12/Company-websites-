package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.toVersion
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private fun v(s: String): Version = s.toVersion()

private fun lower(
    op: LowerBoundOp,
    s: String,
) = LowerBoundCondition(op, v(s))

private fun upper(
    op: UpperBoundOp,
    s: String,
) = UpperBoundCondition(op, v(s))

class EqualityConditionTests {
    @ParameterizedTest
    @CsvSource(
        "1.2.3, 1.2.3, true",
        "1.2.3, 1.2.4, false",
        "1.2.3, 1.3.3, false",
        "1.2.3, 2.2.3, false",
        "1.2.3-alpha, 1.2.3, false",
        "1.2.3-alpha, 1.2.3-alpha, true",
        "1.2.3+a, 1.2.3+b, true",
    )
    fun `equal condition`(
        target: String,
        candidate: String,
        expected: Boolean,
    ) {
        assertEquals(expected, EqualityCondition(EqualityOp.EQUAL, v(target)).isSatisfiedBy(v(candidate)))
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3, 1.2.3, false",
        "1.2.3, 1.2.4, true",
        "1.2.3-alpha, 1.2.3, true",
        "1.2.3+a, 1.2.3+b, false",
    )
    fun `not equal condition`(
        target: String,
        candidate: String,
        expected: Boolean,
    ) {
        assertEquals(expected, EqualityCondition(EqualityOp.NOT_EQUAL, v(target)).isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `negate flips the operator and keeps the version`() {
        val eq = EqualityCondition(EqualityOp.EQUAL, v("1.0.0")).negate()
        assertEquals(EqualityOp.NOT_EQUAL, eq.operator)
        assertEquals(v("1.0.0"), eq.version)
        val ne = EqualityCondition(EqualityOp.NOT_EQUAL, v("2.0.0")).negate()
        assertEquals(EqualityOp.EQUAL, ne.operator)
        assertEquals(v("2.0.0"), ne.version)
    }

    @Test
    fun `double negation restores the operator`() {
        assertEquals(EqualityOp.EQUAL, EqualityCondition(EqualityOp.EQUAL, v("1.0.0")).negate().negate().operator)
    }
}

class LowerBoundConditionTests {
    @ParameterizedTest
    @CsvSource(
        "1.0.0, 1.0.1, true",
        "1.0.0, 1.0.0, false",
        "1.0.0, 0.9.9, false",
        "1.0.0, 1.0.0-alpha, false",
        "1.0.0-alpha, 1.0.0, true",
        "1.0.0-alpha, 1.0.0-beta, true",
        "1.0.0-beta, 1.0.0-alpha, false",
    )
    fun `greater than`(
        target: String,
        candidate: String,
        expected: Boolean,
    ) {
        assertEquals(expected, lower(LowerBoundOp.GREATER_THAN, target).isSatisfiedBy(v(candidate)))
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0, 1.0.1, true",
        "1.0.0, 1.0.0, true",
        "1.0.0, 0.9.9, false",
        "1.0.0, 1.0.0-rc.1, false",
        "1.0.0-rc.1, 1.0.0-rc.1, true",
    )
    fun `greater than or equal`(
        target: String,
        candidate: String,
        expected: Boolean,
    ) {
        assertEquals(expected, lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, target).isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `negate gives the complementary upper bound`() {
        val gt = lower(LowerBoundOp.GREATER_THAN, "1.0.0").negate()
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, gt.operator)
        assertEquals(v("1.0.0"), gt.version)
        val gte = lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0").negate()
        assertEquals(UpperBoundOp.LESS_THAN, gte.operator)
    }

    @Test
    fun `negation is a true complement`() {
        val versions = listOf("0.9.0", "1.0.0-alpha", "1.0.0", "1.0.1", "2.0.0").map(::v)
        for (op in LowerBoundOp.values()) {
            val c = lower(op, "1.0.0")
            val n = c.negate()
            versions.forEach { assertTrue(c.isSatisfiedBy(it) != n.isSatisfiedBy(it), "$op $it") }
        }
    }

    @Test
    fun `compare by version first`() {
        assertTrue(lower(LowerBoundOp.GREATER_THAN, "1.0.0") < lower(LowerBoundOp.GREATER_THAN, "2.0.0"))
        assertTrue(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "3.0.0") > lower(LowerBoundOp.GREATER_THAN, "2.0.0"))
        assertTrue(lower(LowerBoundOp.GREATER_THAN, "1.0.0") < upper(UpperBoundOp.LESS_THAN, "1.0.1"))
        assertTrue(lower(LowerBoundOp.GREATER_THAN, "2.0.0") > upper(UpperBoundOp.LESS_THAN, "1.0.1"))
    }

    @Test
    fun `compare with the same version`() {
        val gt = lower(LowerBoundOp.GREATER_THAN, "1.0.0")
        val gte = lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0")
        assertEquals(1, gt.compareTo(gte))
        assertEquals(-1, gte.compareTo(gt))
        assertEquals(0, gt.compareTo(lower(LowerBoundOp.GREATER_THAN, "1.0.0")))
        assertEquals(0, gte.compareTo(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0")))
    }

    @Test
    fun `lower bound is greater than an upper bound on the same version`() {
        val l = lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0")
        assertEquals(1, l.compareTo(upper(UpperBoundOp.LESS_THAN, "1.0.0")))
        assertEquals(1, l.compareTo(upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0")))
    }
}

class UpperBoundConditionTests {
    @ParameterizedTest
    @CsvSource(
        "1.0.0, 0.9.9, true",
        "1.0.0, 1.0.0, false",
        "1.0.0, 1.0.1, false",
        "1.0.0, 1.0.0-alpha, true",
        "1.0.0-alpha, 1.0.0, false",
    )
    fun `less than`(
        target: String,
        candidate: String,
        expected: Boolean,
    ) {
        assertEquals(expected, upper(UpperBoundOp.LESS_THAN, target).isSatisfiedBy(v(candidate)))
    }

    @ParameterizedTest
    @CsvSource(
        "1.0.0, 0.9.9, true",
        "1.0.0, 1.0.0, true",
        "1.0.0, 1.0.1, false",
        "1.0.0, 1.0.0-alpha, true",
        "1.0.0-alpha, 1.0.0-alpha, true",
        "1.0.0-alpha, 1.0.0, false",
    )
    fun `less than or equal`(
        target: String,
        candidate: String,
        expected: Boolean,
    ) {
        assertEquals(expected, upper(UpperBoundOp.LESS_THAN_OR_EQUAL, target).isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `negate gives the complementary lower bound`() {
        val lt = upper(UpperBoundOp.LESS_THAN, "1.0.0").negate()
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, lt.operator)
        assertEquals(v("1.0.0"), lt.version)
        val lte = upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0").negate()
        assertEquals(LowerBoundOp.GREATER_THAN, lte.operator)
    }

    @Test
    fun `negation is a true complement`() {
        val versions = listOf("0.9.0", "1.0.0-alpha", "1.0.0", "1.0.1", "2.0.0").map(::v)
        for (op in UpperBoundOp.values()) {
            val c = upper(op, "1.0.0")
            val n = c.negate()
            versions.forEach { assertTrue(c.isSatisfiedBy(it) != n.isSatisfiedBy(it), "$op $it") }
        }
    }

    @Test
    fun `compare by version first`() {
        assertTrue(upper(UpperBoundOp.LESS_THAN, "1.0.0") < upper(UpperBoundOp.LESS_THAN, "2.0.0"))
        assertTrue(upper(UpperBoundOp.LESS_THAN, "3.0.0") > upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0"))
        assertTrue(upper(UpperBoundOp.LESS_THAN, "1.0.0") < lower(LowerBoundOp.GREATER_THAN, "1.0.1"))
    }

    @Test
    fun `compare with the same version`() {
        val lt = upper(UpperBoundOp.LESS_THAN, "1.0.0")
        val lte = upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0")
        assertEquals(-1, lt.compareTo(lte))
        assertEquals(1, lte.compareTo(lt))
        assertEquals(0, lt.compareTo(upper(UpperBoundOp.LESS_THAN, "1.0.0")))
        assertEquals(0, lte.compareTo(upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0")))
    }

    @Test
    fun `upper bound is lower than a lower bound on the same version`() {
        val u = upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0")
        assertEquals(-1, u.compareTo(lower(LowerBoundOp.GREATER_THAN, "1.0.0")))
        assertEquals(-1, u.compareTo(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0")))
    }

    @Test
    fun `sorting mixes bounds in a stable order`() {
        val sorted =
            listOf<BoundCondition>(
                lower(LowerBoundOp.GREATER_THAN, "1.0.0"),
                upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0"),
                upper(UpperBoundOp.LESS_THAN, "1.0.0"),
                lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"),
            ).sorted()
        assertEquals(
            listOf("<1.0.0", "<=1.0.0", ">=1.0.0", ">1.0.0"),
            sorted.map { "${it.operator}${it.version}" },
        )
    }
}

class RangeConditionTests {
    private val range = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "2.0.0"))

    @ParameterizedTest
    @CsvSource(
        "0.9.9, false",
        "1.0.0, true",
        "1.5.0, true",
        "1.9.9, true",
        "2.0.0, false",
        "2.0.0-alpha, true",
        "1.0.0-alpha, false",
    )
    fun `satisfied only inside the range`(
        candidate: String,
        expected: Boolean,
    ) {
        assertEquals(expected, range.isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `exclusive and inclusive edges`() {
        val r = RangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0"))
        assertFalse(r.isSatisfiedBy(v("1.0.0")))
        assertTrue(r.isSatisfiedBy(v("2.0.0")))
    }

    @Test
    fun `empty range matches nothing`() {
        val r = RangeCondition(lower(LowerBoundOp.GREATER_THAN, "2.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        listOf("0.5.0", "1.5.0", "3.0.0").forEach { assertFalse(r.isSatisfiedBy(v(it))) }
    }
}

class NonIntersectingRangeConditionTests {
    private val cond = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "2.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))

    @ParameterizedTest
    @CsvSource(
        "0.5.0, true",
        "1.0.0, false",
        "1.5.0, false",
        "2.0.0, false",
        "2.0.1, true",
    )
    fun `satisfied by either side`(
        candidate: String,
        expected: Boolean,
    ) {
        assertEquals(expected, cond.isSatisfiedBy(v(candidate)))
    }
}

class ConditionCompanionTests {
    @Test
    fun `greaterThanMin is gte 0 0 0`() {
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, Condition.greaterThanMin.operator)
        assertEquals(Version.min, Condition.greaterThanMin.version)
        assertTrue(Condition.greaterThanMin.isSatisfiedBy(v("0.0.0")))
        assertTrue(Condition.greaterThanMin.isSatisfiedBy(v("99.0.0")))
        assertFalse(Condition.greaterThanMin.isSatisfiedBy(v("0.0.0-alpha")))
    }
}

class ConditionReductionTests {
    private fun eq(s: String) = EqualityCondition(EqualityOp.EQUAL, v(s))

    @Test
    fun `reduceConditions of a single condition returns it`() {
        val c = lower(LowerBoundOp.GREATER_THAN, "1.0.0")
        assertTrue(listOf<Condition>(c).reduceConditions() === c)
    }

    @Test
    fun `reduceConditions picks the max lower and min upper`() {
        val result =
            listOf<Condition>(
                lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"),
                lower(LowerBoundOp.GREATER_THAN, "1.5.0"),
                upper(UpperBoundOp.LESS_THAN, "3.0.0"),
                upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0"),
            ).reduceConditions()
        val range = assertIs<RangeCondition>(result)
        assertEquals(LowerBoundOp.GREATER_THAN, range.start.operator)
        assertEquals(v("1.5.0"), range.start.version)
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, range.end.operator)
        assertEquals(v("2.0.0"), range.end.version)
    }

    @Test
    fun `reduceConditions with only lower bounds returns the strictest`() {
        val result =
            listOf<Condition>(
                lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"),
                lower(LowerBoundOp.GREATER_THAN, "1.0.0"),
            ).reduceConditions()
        val l = assertIs<LowerBoundCondition>(result)
        assertEquals(LowerBoundOp.GREATER_THAN, l.operator)
    }

    @Test
    fun `reduceConditions with only upper bounds returns the strictest`() {
        val result =
            listOf<Condition>(
                upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0"),
                upper(UpperBoundOp.LESS_THAN, "1.0.0"),
            ).reduceConditions()
        val u = assertIs<UpperBoundCondition>(result)
        assertEquals(v("1.0.0"), u.version)
    }

    @Test
    fun `reduceConditions rejects an inverted range`() {
        val ex =
            assertFailsWith<ConstraintFormatException> {
                listOf<Condition>(
                    lower(LowerBoundOp.GREATER_THAN, "2.0.0"),
                    upper(UpperBoundOp.LESS_THAN, "1.0.0"),
                ).reduceConditions()
            }
        assertEquals("Condition produces an invalid range: >2.0.0 <1.0.0", ex.message)
    }

    @Test
    fun `reduceConditions with no bounds fails`() {
        val ex = assertFailsWith<ConstraintFormatException> { listOf<Condition>(eq("1.0.0"), eq("2.0.0")).reduceConditions() }
        assertEquals("Invalid condition.", ex.message)
    }

    @Test
    fun `reduce of a single non intersecting range splits it`() {
        val c = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "2.0.0"))
        val result = listOf<Condition>(c).reduce()
        assertEquals(2, result.size)
        assertIs<LowerBoundCondition>(result[0])
        assertIs<UpperBoundCondition>(result[1])
    }

    @Test
    fun `reduce keeps a single other condition`() {
        val c = eq("1.0.0")
        assertTrue(listOf<Condition>(c).reduce().single() === c)
    }

    @Test
    fun `reduce of same-version non intersecting range keeps it`() {
        val c = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertTrue(listOf<Condition>(c).reduce().single() === c)
    }

    @Test
    fun `rangeToEquality collapses inclusive point range to equal`() {
        val r = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0"))
        val e = assertIs<EqualityCondition>(r.rangeToEquality())
        assertEquals(EqualityOp.EQUAL, e.operator)
    }

    @Test
    fun `rangeToEquality collapses exclusive point range to not equal`() {
        val r = RangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        val e = assertIs<EqualityCondition>(r.rangeToEquality())
        assertEquals(EqualityOp.NOT_EQUAL, e.operator)
    }

    @Test
    fun `rangeToEquality leaves other ranges alone`() {
        val r = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertTrue(r.rangeToEquality() === r)
        val r2 = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "2.0.0"))
        assertTrue(r2.rangeToEquality() === r2)
    }

    @Test
    fun `rangeToEquality on non intersecting range with strict bounds gives not equal`() {
        val n = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertEquals(EqualityOp.NOT_EQUAL, assertIs<EqualityCondition>(n.rangeToEquality()).operator)
        val m = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertTrue(m.rangeToEquality() === m)
    }

    @Test
    fun `rangeToEquality leaves non range conditions alone`() {
        val c = lower(LowerBoundOp.GREATER_THAN, "1.0.0")
        assertTrue(c.rangeToEquality() === c)
    }

    @Test
    fun `isInIgnoreRange for bounds`() {
        val ignore = listOf(NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "2.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0")))
        assertTrue(lower(LowerBoundOp.GREATER_THAN, "1.5.0").isInIgnoreRange(ignore))
        assertFalse(lower(LowerBoundOp.GREATER_THAN, "0.5.0").isInIgnoreRange(ignore))
        assertFalse(upper(UpperBoundOp.LESS_THAN, "2.5.0").isInIgnoreRange(ignore))
        assertFalse(eq("1.5.0").isInIgnoreRange(ignore))
    }
}
