package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ConditionTest {
    private fun v(s: String) = Version.parse(s)

    @Test
    fun greaterThanMin() {
        val c = Condition.greaterThanMin
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.operator)
        assertEquals(Version.min, c.version)
        assertTrue(c.isSatisfiedBy(v("0.0.0")))
        assertTrue(c.isSatisfiedBy(v("5.0.0")))
        assertFalse(c.isSatisfiedBy(v("0.0.0-alpha")))
    }

    @Test
    fun equalityCondition() {
        val eq = EqualityCondition(EqualityOp.EQUAL, v("1.2.3"))
        assertTrue(eq.isSatisfiedBy(v("1.2.3")))
        assertTrue(eq.isSatisfiedBy(v("1.2.3+build")))
        assertFalse(eq.isSatisfiedBy(v("1.2.4")))
        assertFalse(eq.isSatisfiedBy(v("1.2.3-alpha")))

        val ne = EqualityCondition(EqualityOp.NOT_EQUAL, v("1.2.3"))
        assertFalse(ne.isSatisfiedBy(v("1.2.3")))
        assertTrue(ne.isSatisfiedBy(v("1.2.4")))
    }

    @Test
    fun equalityNegate() {
        val neg = EqualityCondition(EqualityOp.EQUAL, v("1.0.0")).negate()
        assertEquals(EqualityOp.NOT_EQUAL, neg.operator)
        assertEquals(v("1.0.0"), neg.version)
        val neg2 = neg.negate()
        assertEquals(EqualityOp.EQUAL, neg2.operator)
    }

    @Test
    fun lowerBoundSatisfaction() {
        val gt = LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0"))
        assertTrue(gt.isSatisfiedBy(v("1.0.1")))
        assertFalse(gt.isSatisfiedBy(v("1.0.0")))
        assertFalse(gt.isSatisfiedBy(v("0.9.9")))
        val gte = LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0"))
        assertTrue(gte.isSatisfiedBy(v("1.0.0")))
        assertTrue(gte.isSatisfiedBy(v("2.0.0")))
        assertFalse(gte.isSatisfiedBy(v("1.0.0-rc")))
    }

    @Test
    fun upperBoundSatisfaction() {
        val lt = UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0"))
        assertTrue(lt.isSatisfiedBy(v("0.9.9")))
        assertTrue(lt.isSatisfiedBy(v("1.0.0-rc")))
        assertFalse(lt.isSatisfiedBy(v("1.0.0")))
        val lte = UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("1.0.0"))
        assertTrue(lte.isSatisfiedBy(v("1.0.0")))
        assertFalse(lte.isSatisfiedBy(v("1.0.1")))
    }

    @Test
    fun boundNegation() {
        val a = LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0")).negate()
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, a.operator)
        val b = LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")).negate()
        assertEquals(UpperBoundOp.LESS_THAN, b.operator)
        val c = UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")).negate()
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.operator)
        val d = UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("1.0.0")).negate()
        assertEquals(LowerBoundOp.GREATER_THAN, d.operator)
        assertEquals(v("1.0.0"), d.version)
    }

    private fun gt(s: String) = LowerBoundCondition(LowerBoundOp.GREATER_THAN, v(s))
    private fun gte(s: String) = LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v(s))
    private fun lt(s: String) = UpperBoundCondition(UpperBoundOp.LESS_THAN, v(s))
    private fun lte(s: String) = UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v(s))

    @Test
    fun lowerBoundCompareTo() {
        assertTrue(gt("1.0.0") < gt("2.0.0"))
        assertTrue(gt("2.0.0") > gt("1.0.0"))
        assertTrue(gt("1.0.0") > lt("0.5.0"))
        // same version
        assertEquals(1, gt("1.0.0").compareTo(gte("1.0.0")))
        assertEquals(-1, gte("1.0.0").compareTo(gt("1.0.0")))
        assertEquals(0, gt("1.0.0").compareTo(gt("1.0.0")))
        assertEquals(0, gte("1.0.0").compareTo(gte("1.0.0")))
        assertEquals(1, gt("1.0.0").compareTo(lt("1.0.0")))
        assertEquals(1, gte("1.0.0").compareTo(lte("1.0.0")))
    }

    @Test
    fun upperBoundCompareTo() {
        assertTrue(lt("1.0.0") < lt("2.0.0"))
        assertEquals(-1, lt("1.0.0").compareTo(lte("1.0.0")))
        assertEquals(1, lte("1.0.0").compareTo(lt("1.0.0")))
        assertEquals(0, lt("1.0.0").compareTo(lt("1.0.0")))
        assertEquals(0, lte("1.0.0").compareTo(lte("1.0.0")))
        assertEquals(-1, lt("1.0.0").compareTo(gt("1.0.0")))
        assertEquals(-1, lte("1.0.0").compareTo(gte("1.0.0")))
    }

    @Test
    fun compareToWithUnknownBoundImplementationSameVersion() {
        val other =
            object : BoundCondition {
                override val operator: Operator = LowerBoundOp.GREATER_THAN
                override val version: Version = v("1.0.0")

                override fun isSatisfiedBy(version: Version) = true

                override fun compareTo(other: BoundCondition) = 0
            }
        assertEquals(0, gt("1.0.0").compareTo(other))
        assertEquals(0, lt("1.0.0").compareTo(other))
    }

    @Test
    fun rangeCondition() {
        val r = RangeCondition(gte("1.0.0"), lt("2.0.0"))
        assertTrue(r.isSatisfiedBy(v("1.0.0")))
        assertTrue(r.isSatisfiedBy(v("1.9.9")))
        assertFalse(r.isSatisfiedBy(v("2.0.0")))
        assertFalse(r.isSatisfiedBy(v("0.9.0")))
    }

    @Test
    fun nonIntersectingRangeCondition() {
        val r = NonIntersectingRangeCondition(gt("2.0.0"), lt("1.0.0"))
        assertTrue(r.isSatisfiedBy(v("0.5.0")))
        assertTrue(r.isSatisfiedBy(v("3.0.0")))
        assertFalse(r.isSatisfiedBy(v("1.5.0")))
        assertFalse(r.isSatisfiedBy(v("2.0.0")))
    }

    // ---- internal helpers ----

    @Test
    fun reduceSingleCondition() {
        val c = gte("1.0.0")
        assertEquals(listOf<Condition>(c), listOf<Condition>(c).reduce())
    }

    @Test
    fun reduceSingleNonIntersecting() {
        val n = NonIntersectingRangeCondition(gt("2.0.0"), lt("1.0.0"))
        val r = listOf<Condition>(n).reduce()
        assertEquals(2, r.size)
        assertIs<LowerBoundCondition>(r[0])
        assertIs<UpperBoundCondition>(r[1])
        // same version stays as a single condition
        val same = NonIntersectingRangeCondition(gt("1.0.0"), lt("1.0.0"))
        val r2 = listOf<Condition>(same).reduce()
        assertEquals(1, r2.size)
        assertSame(same, r2[0])
    }

    @Test
    fun reduceWithoutNonIntersectingMergesBounds() {
        val r = listOf<Condition>(gte("1.0.0"), gt("1.5.0"), lt("3.0.0"), lte("2.0.0")).reduce()
        assertEquals(1, r.size)
        val range = r[0]
        assertIs<RangeCondition>(range)
        assertEquals(v("1.5.0"), range.start.version)
        assertEquals(LowerBoundOp.GREATER_THAN, range.start.operator)
        assertEquals(v("2.0.0"), range.end.version)
    }

    @Test
    fun reduceConditionsOnlyLowerOrOnlyUpper() {
        val a = listOf<Condition>(gte("1.0.0"), gt("2.0.0")).reduceConditions()
        assertIs<LowerBoundCondition>(a)
        assertEquals(v("2.0.0"), a.version)
        val b = listOf<Condition>(lt("1.0.0"), lte("0.5.0")).reduceConditions()
        assertIs<UpperBoundCondition>(b)
        assertEquals(v("0.5.0"), b.version)
    }

    @Test
    fun reduceConditionsInvalidRange() {
        val e = assertFailsWith<ConstraintFormatException> {
            listOf<Condition>(gt("3.0.0"), lt("1.0.0")).reduceConditions()
        }
        assertEquals("Condition produces an invalid range: >3.0.0 <1.0.0", e.message)
    }

    @Test
    fun reduceConditionsWithNoBounds() {
        val e = assertFailsWith<ConstraintFormatException> {
            listOf<Condition>(
                EqualityCondition(EqualityOp.EQUAL, v("1.0.0")),
                EqualityCondition(EqualityOp.EQUAL, v("2.0.0")),
            ).reduceConditions()
        }
        assertEquals("Invalid condition.", e.message)
    }

    @Test
    fun reduceConditionsSingle() {
        val c = EqualityCondition(EqualityOp.EQUAL, v("1.0.0"))
        assertSame(c, listOf<Condition>(c).reduceConditions())
    }

    @Test
    fun minMaxBoundsHelpers() {
        val list = listOf<Condition>(
            gte("1.0.0"),
            RangeCondition(gte("2.0.0"), lt("5.0.0")),
            lt("4.0.0"),
            EqualityCondition(EqualityOp.EQUAL, v("9.0.0")),
        )
        assertEquals(v("2.0.0"), list.maxLowerBoundWithoutNonIntersecting()?.version)
        assertEquals(v("4.0.0"), list.minUpperBoundWithoutNonIntersecting()?.version)
        val none = listOf<Condition>(EqualityCondition(EqualityOp.EQUAL, v("9.0.0")))
        assertEquals(null, none.maxLowerBoundWithoutNonIntersecting())
        assertEquals(null, none.minUpperBoundWithoutNonIntersecting())
    }

    @Test
    fun rangeToEqualityConversions() {
        val eq = RangeCondition(gte("1.0.0"), lte("1.0.0")).rangeToEquality()
        assertIs<EqualityCondition>(eq)
        assertEquals(EqualityOp.EQUAL, eq.operator)

        val ne = RangeCondition(gt("1.0.0"), lt("1.0.0")).rangeToEquality()
        assertIs<EqualityCondition>(ne)
        assertEquals(EqualityOp.NOT_EQUAL, ne.operator)

        val keep = RangeCondition(gte("1.0.0"), lt("2.0.0"))
        assertSame(keep, keep.rangeToEquality())
        val keep2 = RangeCondition(gte("1.0.0"), lt("1.0.0"))
        assertSame(keep2, keep2.rangeToEquality())
        val keep3 = RangeCondition(gt("1.0.0"), lte("1.0.0"))
        assertSame(keep3, keep3.rangeToEquality())

        val nir = NonIntersectingRangeCondition(gt("1.0.0"), lt("1.0.0")).rangeToEquality()
        assertIs<EqualityCondition>(nir)
        assertEquals(EqualityOp.NOT_EQUAL, nir.operator)
        val nirKeep = NonIntersectingRangeCondition(gte("1.0.0"), lt("1.0.0"))
        assertSame(nirKeep, nirKeep.rangeToEquality())
        val nirKeep2 = NonIntersectingRangeCondition(gt("2.0.0"), lt("1.0.0"))
        assertSame(nirKeep2, nirKeep2.rangeToEquality())
        val nirKeep3 = NonIntersectingRangeCondition(gt("1.0.0"), lte("1.0.0"))
        assertSame(nirKeep3, nirKeep3.rangeToEquality())

        val other = gte("1.0.0")
        assertSame(other, other.rangeToEquality())
    }

    @Test
    fun isInIgnoreRange() {
        val ranges = listOf(NonIntersectingRangeCondition(gt("3.0.0"), lt("2.0.0")))
        // bound strictly between upper (2.0.0) and lower (3.0.0)
        assertTrue(gte("2.5.0").isInIgnoreRange(ranges))
        assertFalse(gte("1.0.0").isInIgnoreRange(ranges))
        assertFalse(gte("4.0.0").isInIgnoreRange(ranges))
        assertTrue(RangeCondition(gte("2.5.0"), lt("4.0.0")).isInIgnoreRange(ranges))
        assertTrue(RangeCondition(gte("1.0.0"), lt("2.5.0")).isInIgnoreRange(ranges))
        assertFalse(RangeCondition(gte("1.0.0"), lt("1.5.0")).isInIgnoreRange(ranges))
        assertFalse(EqualityCondition(EqualityOp.EQUAL, v("2.5.0")).isInIgnoreRange(ranges))
    }

    @Test
    fun getIntersectingBoundsForLowerBound() {
        val n = NonIntersectingRangeCondition(gt("3.0.0"), lt("1.0.0"))
        val bounds = listOf(n).getIntersectingBounds(gte("2.0.0"))
        // lower (3.0.0) > 2.0.0 gets added, upper (1.0.0) does not, plus the condition itself
        assertEquals(2, bounds.size)
        assertEquals(v("3.0.0"), bounds[0].version)
        assertEquals(v("2.0.0"), bounds[1].version)
        val both = listOf(n).getIntersectingBounds(gte("0.5.0"))
        assertEquals(3, both.size)
    }

    @Test
    fun getIntersectingBoundsForUpperBound() {
        val n = NonIntersectingRangeCondition(gt("3.0.0"), lt("1.0.0"))
        val bounds = listOf(n).getIntersectingBounds(lt("5.0.0"))
        assertEquals(3, bounds.size)
        val one = listOf(n).getIntersectingBounds(lt("2.0.0"))
        assertEquals(2, one.size)
        assertEquals(v("1.0.0"), one[0].version)
    }

    @Test
    fun getIntersectingBoundsForRange() {
        val n = NonIntersectingRangeCondition(gt("3.0.0"), lt("1.0.0"))
        val inside = listOf(n).getIntersectingBounds(RangeCondition(gte("0.5.0"), lt("4.0.0")))
        assertEquals(4, inside.size)
        assertFailsWith<ConstraintFormatException> {
            listOf(n).getIntersectingBounds(RangeCondition(gte("1.5.0"), lt("2.5.0")))
        }
    }

    @Test
    fun getIntersectingBoundsForOtherConditionAddsNothing() {
        val n = NonIntersectingRangeCondition(gt("3.0.0"), lt("1.0.0"))
        val bounds = listOf(n).getIntersectingBounds(EqualityCondition(EqualityOp.EQUAL, v("2.0.0")))
        assertTrue(bounds.isEmpty())
    }

    @Test
    fun reduceMultipleWithNonIntersectingSingleBound() {
        val n = NonIntersectingRangeCondition(gt("3.0.0"), lt("1.0.0"))
        // (>3 || <1) with >=2 => >3 and >=2 -> bounds filtered
        val r = listOf<Condition>(n, gte("2.0.0")).reduce()
        assertTrue(r.isNotEmpty())
    }
}
