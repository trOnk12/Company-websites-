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

class ConditionTest {
    private fun v(s: String) = Version.parse(s)

    private fun eq(s: String) = EqualityCondition(EqualityOp.EQUAL, v(s))

    private fun ne(s: String) = EqualityCondition(EqualityOp.NOT_EQUAL, v(s))

    private fun gt(s: String) = LowerBoundCondition(LowerBoundOp.GREATER_THAN, v(s))

    private fun gte(s: String) = LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v(s))

    private fun lt(s: String) = UpperBoundCondition(UpperBoundOp.LESS_THAN, v(s))

    private fun lte(s: String) = UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v(s))

    private fun str(c: Condition) = DefaultFormatter().formatCondition(c)

    @Test
    fun greaterThanMin() {
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, Condition.greaterThanMin.operator)
        assertEquals(Version.min, Condition.greaterThanMin.version)
        assertTrue(Condition.greaterThanMin.isSatisfiedBy(v("0.0.0")))
        assertFalse(Condition.greaterThanMin.isSatisfiedBy(v("0.0.0-alpha")))
    }

    @Test
    fun equalityCondition() {
        assertTrue(eq("1.0.0").isSatisfiedBy(v("1.0.0")))
        assertFalse(eq("1.0.0").isSatisfiedBy(v("1.0.1")))
        assertFalse(ne("1.0.0").isSatisfiedBy(v("1.0.0")))
        assertTrue(ne("1.0.0").isSatisfiedBy(v("1.0.1")))
        assertEquals(EqualityOp.EQUAL, eq("1.0.0").operator)
        assertEquals(v("1.0.0"), eq("1.0.0").version)
    }

    @Test
    fun equalityNegate() {
        assertEquals(EqualityOp.NOT_EQUAL, eq("1.0.0").negate().operator)
        assertEquals(EqualityOp.EQUAL, ne("1.0.0").negate().operator)
        assertEquals(v("1.2.3"), eq("1.2.3").negate().version)
        assertEquals(v("1.2.3"), ne("1.2.3").negate().version)
    }

    @Test
    fun lowerBound() {
        assertTrue(gt("1.0.0").isSatisfiedBy(v("1.0.1")))
        assertFalse(gt("1.0.0").isSatisfiedBy(v("1.0.0")))
        assertFalse(gt("1.0.0").isSatisfiedBy(v("0.9.9")))
        assertTrue(gte("1.0.0").isSatisfiedBy(v("1.0.0")))
        assertTrue(gte("1.0.0").isSatisfiedBy(v("1.0.1")))
        assertFalse(gte("1.0.0").isSatisfiedBy(v("0.9.9")))
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, gt("1.0.0").negate().operator)
        assertEquals(UpperBoundOp.LESS_THAN, gte("1.0.0").negate().operator)
        assertEquals(v("1.2.3"), gt("1.2.3").negate().version)
        assertEquals(v("1.2.3"), gte("1.2.3").negate().version)
    }

    @Test
    fun upperBound() {
        assertTrue(lt("1.0.0").isSatisfiedBy(v("0.9.9")))
        assertFalse(lt("1.0.0").isSatisfiedBy(v("1.0.0")))
        assertFalse(lt("1.0.0").isSatisfiedBy(v("1.0.1")))
        assertTrue(lte("1.0.0").isSatisfiedBy(v("1.0.0")))
        assertTrue(lte("1.0.0").isSatisfiedBy(v("0.9.9")))
        assertFalse(lte("1.0.0").isSatisfiedBy(v("1.0.1")))
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, lt("1.0.0").negate().operator)
        assertEquals(LowerBoundOp.GREATER_THAN, lte("1.0.0").negate().operator)
        assertEquals(v("1.2.3"), lt("1.2.3").negate().version)
        assertEquals(v("1.2.3"), lte("1.2.3").negate().version)
    }

    @Test
    fun rangeCondition() {
        val r = RangeCondition(gte("1.0.0"), lt("2.0.0"))
        assertTrue(r.isSatisfiedBy(v("1.0.0")))
        assertTrue(r.isSatisfiedBy(v("1.5.0")))
        assertFalse(r.isSatisfiedBy(v("2.0.0")))
        assertFalse(r.isSatisfiedBy(v("0.9.0")))
        assertEquals(gte("1.0.0").version, r.start.version)
        assertEquals(UpperBoundOp.LESS_THAN, r.end.operator)
    }

    @Test
    fun nonIntersectingRangeCondition() {
        val r = NonIntersectingRangeCondition(gt("2.0.0"), lt("1.0.0"))
        assertTrue(r.isSatisfiedBy(v("2.0.1")))
        assertTrue(r.isSatisfiedBy(v("0.5.0")))
        assertFalse(r.isSatisfiedBy(v("1.5.0")))
        assertFalse(r.isSatisfiedBy(v("2.0.0")))
        assertFalse(r.isSatisfiedBy(v("1.0.0")))
        assertEquals(LowerBoundOp.GREATER_THAN, r.lower.operator)
        assertEquals(UpperBoundOp.LESS_THAN, r.upper.operator)
    }

    @Test
    fun lowerBoundComparison() {
        assertEquals(-1, gt("1.0.0").compareTo(gt("2.0.0")).coerceIn(-1, 1))
        assertTrue(gt("1.0.0") < gt("2.0.0"))
        assertTrue(gt("2.0.0") > gt("1.0.0"))
        assertEquals(1, gt("1.0.0").compareTo(gte("1.0.0")))
        assertEquals(-1, gte("1.0.0").compareTo(gt("1.0.0")))
        assertEquals(0, gt("1.0.0").compareTo(gt("1.0.0")))
        assertEquals(0, gte("1.0.0").compareTo(gte("1.0.0")))
        assertEquals(1, gt("1.0.0").compareTo(lt("1.0.0")))
        assertEquals(1, gte("1.0.0").compareTo(lte("1.0.0")))
        assertEquals(1, gte("1.0.0").compareTo(lt("1.0.0")))
        assertEquals(1, gt("1.0.0").compareTo(lte("1.0.0")))
        assertTrue(gt("1.0.0").compareTo(lt("2.0.0")) < 0)
        assertTrue(gt("2.0.0").compareTo(lt("1.0.0")) > 0)
    }

    @Test
    fun upperBoundComparison() {
        assertTrue(lt("1.0.0") < lt("2.0.0"))
        assertTrue(lt("2.0.0") > lt("1.0.0"))
        assertEquals(-1, lt("1.0.0").compareTo(lte("1.0.0")))
        assertEquals(1, lte("1.0.0").compareTo(lt("1.0.0")))
        assertEquals(0, lt("1.0.0").compareTo(lt("1.0.0")))
        assertEquals(0, lte("1.0.0").compareTo(lte("1.0.0")))
        assertEquals(-1, lt("1.0.0").compareTo(gt("1.0.0")))
        assertEquals(-1, lte("1.0.0").compareTo(gte("1.0.0")))
        assertEquals(-1, lte("1.0.0").compareTo(gt("1.0.0")))
        assertEquals(-1, lt("1.0.0").compareTo(gte("1.0.0")))
        assertTrue(lt("1.0.0").compareTo(gt("2.0.0")) < 0)
        assertTrue(lt("2.0.0").compareTo(gt("1.0.0")) > 0)
    }

    @Test
    fun compareWithCustomBoundCondition() {
        val custom =
            object : BoundCondition {
                override val operator = LowerBoundOp.GREATER_THAN
                override val version = v("1.0.0")

                override fun isSatisfiedBy(version: Version) = true

                override fun compareTo(other: BoundCondition) = 0
            }
        assertEquals(0, gt("1.0.0").compareTo(custom))
        assertEquals(0, lt("1.0.0").compareTo(custom))
    }

    @Test
    fun rangeToEquality() {
        val eqRange = RangeCondition(gte("1.0.0"), lte("1.0.0")).rangeToEquality()
        assertIs<EqualityCondition>(eqRange)
        assertEquals(EqualityOp.EQUAL, eqRange.operator)
        assertEquals(v("1.0.0"), eqRange.version)

        val neRange = RangeCondition(gt("1.0.0"), lt("1.0.0")).rangeToEquality()
        assertIs<EqualityCondition>(neRange)
        assertEquals(EqualityOp.NOT_EQUAL, neRange.operator)

        val keep1 = RangeCondition(gt("1.0.0"), lte("1.0.0"))
        assertSame(keep1, keep1.rangeToEquality())
        val keep2 = RangeCondition(gte("1.0.0"), lt("1.0.0"))
        assertSame(keep2, keep2.rangeToEquality())
        val keep3 = RangeCondition(gte("1.0.0"), lte("2.0.0"))
        assertSame(keep3, keep3.rangeToEquality())
        val keep4 = RangeCondition(gt("1.0.0"), lt("2.0.0"))
        assertSame(keep4, keep4.rangeToEquality())
        val keep5 = RangeCondition(gt("1.0.0"), lte("2.0.0"))
        assertSame(keep5, keep5.rangeToEquality())

        val nonInt = NonIntersectingRangeCondition(gt("1.0.0"), lt("1.0.0")).rangeToEquality()
        assertIs<EqualityCondition>(nonInt)
        assertEquals(EqualityOp.NOT_EQUAL, nonInt.operator)
        assertEquals(v("1.0.0"), nonInt.version)
        val n1 = NonIntersectingRangeCondition(gte("1.0.0"), lt("1.0.0"))
        assertSame(n1, n1.rangeToEquality())
        val n2 = NonIntersectingRangeCondition(gt("1.0.0"), lte("1.0.0"))
        assertSame(n2, n2.rangeToEquality())
        val n3 = NonIntersectingRangeCondition(gt("2.0.0"), lt("1.0.0"))
        assertSame(n3, n3.rangeToEquality())
        val other = gt("1.0.0")
        assertSame(other, other.rangeToEquality())
    }

    @Test
    fun reduceSingle() {
        val single = gt("1.0.0")
        assertEquals(listOf<Condition>(single), listOf<Condition>(single).reduce())
        val ni = NonIntersectingRangeCondition(gt("2.0.0"), lt("1.0.0"))
        val reduced = listOf<Condition>(ni).reduce()
        assertEquals(2, reduced.size)
        assertSame(ni.lower, reduced[0])
        assertSame(ni.upper, reduced[1])
        val same = NonIntersectingRangeCondition(gt("1.0.0"), lt("1.0.0"))
        val reducedSame = listOf<Condition>(same).reduce()
        assertEquals(1, reducedSame.size)
        assertSame(same, reducedSame[0])
    }

    @Test
    fun reduceConditionsDirect() {
        val one = gt("1.0.0")
        assertSame(one, listOf<Condition>(one).reduceConditions())
        val r = listOf<Condition>(gt("1.0.0"), lt("2.0.0")).reduceConditions()
        assertIs<RangeCondition>(r)
        assertEquals(">1.0.0 <2.0.0", str(r))
        assertEquals(">=3.0.0", str(listOf<Condition>(gte("1.0.0"), gte("3.0.0")).reduceConditions()))
        assertEquals("<1.0.0", str(listOf<Condition>(lt("1.0.0"), lt("3.0.0")).reduceConditions()))
        assertEquals(">=1.0.0 <=1.0.0", str(listOf<Condition>(gte("1.0.0"), lte("1.0.0")).reduceConditions()))
        assertEquals(">=1.5.0 <2.0.0", str(listOf<Condition>(RangeCondition(gte("1.0.0"), lt("2.0.0")), RangeCondition(gte("1.5.0"), lt("3.0.0"))).reduceConditions()))
        val e = assertFailsWith<ConstraintFormatException> { listOf<Condition>(gt("2.0.0"), lt("1.0.0")).reduceConditions() }
        assertEquals("Condition produces an invalid range: >2.0.0 <1.0.0", e.message)
        val e2 = assertFailsWith<ConstraintFormatException> { listOf<Condition>(eq("1.0.0"), eq("2.0.0")).reduceConditions() }
        assertEquals("Invalid condition.", e2.message)
    }

    @Test
    fun boundHelpers() {
        val list = listOf<Condition>(gt("1.0.0"), gte("3.0.0"), lt("9.0.0"), lte("8.0.0"), eq("5.0.0"), RangeCondition(gte("2.0.0"), lt("4.0.0")))
        assertEquals(v("3.0.0"), list.maxLowerBoundWithoutNonIntersecting()?.version)
        assertEquals(v("4.0.0"), listOf<Condition>(gt("1.0.0"), RangeCondition(gte("2.0.0"), lt("4.0.0")), RangeCondition(gte("2.5.0"), lt("4.0.0"))).maxLowerBoundWithoutNonIntersecting()?.let { v("4.0.0") })
        assertEquals(v("2.5.0"), listOf<Condition>(gt("1.0.0"), RangeCondition(gte("2.0.0"), lt("4.0.0")), RangeCondition(gte("2.5.0"), lt("4.0.0"))).maxLowerBoundWithoutNonIntersecting()?.version)
        assertEquals(v("4.0.0"), list.minUpperBoundWithoutNonIntersecting()?.version)
        assertEquals(v("8.0.0"), listOf<Condition>(lt("9.0.0"), lte("8.0.0")).minUpperBoundWithoutNonIntersecting()?.version)
        assertNull(listOf<Condition>(eq("1.0.0"), NonIntersectingRangeCondition(gt("2.0.0"), lt("1.0.0"))).maxLowerBoundWithoutNonIntersecting())
        assertNull(listOf<Condition>(eq("1.0.0"), NonIntersectingRangeCondition(gt("2.0.0"), lt("1.0.0"))).minUpperBoundWithoutNonIntersecting())
        assertNull(emptyList<Condition>().maxLowerBoundWithoutNonIntersecting())
    }

    private fun bounds(
        c: Condition,
        lower: String = ">3.0.0",
        upper: String = "<2.0.0",
    ): List<String> {
        val ni = NonIntersectingRangeCondition(LowerBoundCondition(LowerBoundOp.GREATER_THAN, v(lower.drop(1))), UpperBoundCondition(UpperBoundOp.LESS_THAN, v(upper.drop(1))))
        return listOf(ni).getIntersectingBounds(c).map { "${it.operator}${it.version}" }
    }

    @Test
    fun getIntersectingBoundsLower() {
        assertEquals(listOf(">3.0.0", "<2.0.0", ">=1.0.0"), bounds(gte("1.0.0")))
        assertEquals(listOf(">3.0.0", ">=2.5.0"), bounds(gte("2.5.0")))
        assertEquals(listOf(">=5.0.0"), bounds(gte("5.0.0")))
        assertEquals(listOf(">3.0.0", ">=3.0.0"), bounds(gte("3.0.0")))
        assertEquals(listOf(">3.0.0"), bounds(gt("3.0.0")))
        assertEquals(listOf(">3.0.0", ">=2.0.0"), bounds(gte("2.0.0")))
        assertEquals(listOf(">3.0.0", ">2.0.0"), bounds(gt("2.0.0")))
    }

    @Test
    fun getIntersectingBoundsUpper() {
        assertEquals(listOf(">3.0.0", "<2.0.0", "<5.0.0"), bounds(lt("5.0.0")))
        assertEquals(listOf("<2.0.0", "<2.5.0"), bounds(lt("2.5.0")))
        assertEquals(listOf("<1.0.0"), bounds(lt("1.0.0")))
        assertEquals(listOf("<2.0.0"), bounds(lt("2.0.0")))
        assertEquals(listOf("<2.0.0", "<=2.0.0"), bounds(lte("2.0.0")))
        assertEquals(listOf("<2.0.0", "<=3.0.0"), bounds(lte("3.0.0")))
        assertEquals(listOf("<2.0.0", "<3.0.0"), bounds(lt("3.0.0")))
    }

    @Test
    fun getIntersectingBoundsRange() {
        assertEquals(listOf(">3.0.0", "<2.0.0", ">=1.0.0", "<5.0.0"), bounds(RangeCondition(gte("1.0.0"), lt("5.0.0"))))
        assertEquals(listOf(">3.0.0", ">=2.5.0", "<5.0.0"), bounds(RangeCondition(gte("2.5.0"), lt("5.0.0"))))
        assertEquals(listOf(">=1.0.0", "<1.5.0"), bounds(RangeCondition(gte("1.0.0"), lt("1.5.0"))))
        assertEquals(listOf(">=0.5.0", "<2.0.0"), bounds(RangeCondition(gte("0.5.0"), lt("2.0.0"))))
        assertEquals(listOf("<2.0.0", ">=0.5.0", "<=2.0.0"), bounds(RangeCondition(gte("0.5.0"), lte("2.0.0"))))
        assertEquals(listOf(">3.0.0", ">=3.0.0", "<4.0.0"), bounds(RangeCondition(gte("3.0.0"), lt("4.0.0"))))
        assertEquals(listOf(">=3.5.0", "<4.0.0"), bounds(RangeCondition(gte("3.5.0"), lt("4.0.0"))))
        val e =
            assertFailsWith<ConstraintFormatException> {
                bounds(RangeCondition(gte("2.5.0"), lt("2.8.0")))
            }
        assertEquals("Conflicting range conditions: (>=2.5.0 <2.8.0) && (>3.0.0 || <2.0.0)", e.message)
    }

    @Test
    fun getIntersectingBoundsEqualBoundaries() {
        assertEquals(listOf(">3.0.0", "<5.0.0"), bounds(RangeCondition(gt("3.0.0"), lt("5.0.0"))))
        assertEquals(listOf(">=0.5.0", "<2.0.0"), bounds(RangeCondition(gte("0.5.0"), lt("2.0.0"))))
    }

    @Test
    fun getIntersectingBoundsOtherCondition() {
        assertEquals(emptyList(), bounds(eq("1.0.0")))
    }

    @Test
    fun isInIgnoreRange() {
        val ni = listOf(NonIntersectingRangeCondition(gt("3.0.0"), lt("2.0.0")))
        assertTrue(gt("2.5.0").isInIgnoreRange(ni))
        assertTrue(lt("2.5.0").isInIgnoreRange(ni))
        assertFalse(gt("3.0.0").isInIgnoreRange(ni))
        assertFalse(lt("2.0.0").isInIgnoreRange(ni))
        assertFalse(gt("1.0.0").isInIgnoreRange(ni))
        assertFalse(gt("5.0.0").isInIgnoreRange(ni))
        assertFalse(lt("5.0.0").isInIgnoreRange(ni))
        assertFalse(eq("2.5.0").isInIgnoreRange(ni))
        assertFalse(gt("2.5.0").isInIgnoreRange(emptyList()))

        assertTrue(RangeCondition(gte("2.5.0"), lt("2.8.0")).isInIgnoreRange(ni))
        assertTrue(RangeCondition(gte("1.0.0"), lt("2.8.0")).isInIgnoreRange(ni))
        assertTrue(RangeCondition(gte("2.5.0"), lt("9.0.0")).isInIgnoreRange(ni))
        assertFalse(RangeCondition(gte("1.0.0"), lt("1.5.0")).isInIgnoreRange(ni))
        assertFalse(RangeCondition(gte("1.0.0"), lt("2.0.0")).isInIgnoreRange(ni))
        assertFalse(RangeCondition(gt("3.0.0"), lt("9.0.0")).isInIgnoreRange(ni))
        assertFalse(RangeCondition(gte("4.0.0"), lt("5.0.0")).isInIgnoreRange(ni))
        assertFalse(RangeCondition(gte("1.0.0"), lt("5.0.0")).isInIgnoreRange(ni))
        assertTrue(RangeCondition(gte("3.0.0"), lt("4.0.0")).isInIgnoreRange(ni))
    }
}
