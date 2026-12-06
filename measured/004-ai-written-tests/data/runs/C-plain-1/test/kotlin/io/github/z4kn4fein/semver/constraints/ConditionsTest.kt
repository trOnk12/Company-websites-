package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.toVersion
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ConditionsTest {
    private fun v(s: String) = s.toVersion()

    private fun lower(op: LowerBoundOp, s: String) = LowerBoundCondition(op, v(s))

    private fun upper(op: UpperBoundOp, s: String) = UpperBoundCondition(op, v(s))

    // ---------- EqualityCondition ----------

    @ParameterizedTest
    @CsvSource(
        "EQUAL, 1.0.0, 1.0.0, true",
        "EQUAL, 1.0.0, 1.0.1, false",
        "EQUAL, 1.0.0, 0.9.9, false",
        "EQUAL, 1.0.0, 1.0.0+build, true",
        "EQUAL, 1.0.0-alpha, 1.0.0, false",
        "NOT_EQUAL, 1.0.0, 1.0.0, false",
        "NOT_EQUAL, 1.0.0, 1.0.1, true",
        "NOT_EQUAL, 1.0.0, 0.9.9, true",
        "NOT_EQUAL, 1.0.0-alpha, 1.0.0, true",
    )
    fun `equality condition`(op: EqualityOp, target: String, candidate: String, expected: Boolean) {
        assertEquals(expected, EqualityCondition(op, v(target)).isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `equality negate flips operator and keeps version`() {
        val eq = EqualityCondition(EqualityOp.EQUAL, v("1.2.3"))
        val ne = eq.negate()
        assertEquals(EqualityOp.NOT_EQUAL, ne.operator)
        assertEquals(v("1.2.3"), ne.version)
        assertEquals(EqualityOp.EQUAL, ne.negate().operator)
        assertEquals(v("1.2.3"), ne.negate().version)
    }

    @Test
    fun `equality exposes operator and version`() {
        val c = EqualityCondition(EqualityOp.NOT_EQUAL, v("4.5.6"))
        assertEquals(EqualityOp.NOT_EQUAL, c.operator)
        assertEquals(v("4.5.6"), c.version)
    }

    // ---------- LowerBoundCondition ----------

    @ParameterizedTest
    @CsvSource(
        "GREATER_THAN, 1.0.0, 1.0.0, false",
        "GREATER_THAN, 1.0.0, 1.0.1, true",
        "GREATER_THAN, 1.0.0, 0.9.9, false",
        "GREATER_THAN, 1.0.0, 1.0.1-alpha, true",
        "GREATER_THAN_OR_EQUAL, 1.0.0, 1.0.0, true",
        "GREATER_THAN_OR_EQUAL, 1.0.0, 1.0.1, true",
        "GREATER_THAN_OR_EQUAL, 1.0.0, 0.9.9, false",
        "GREATER_THAN_OR_EQUAL, 1.0.0, 1.0.0-rc, false",
    )
    fun `lower bound condition`(op: LowerBoundOp, target: String, candidate: String, expected: Boolean) {
        assertEquals(expected, LowerBoundCondition(op, v(target)).isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `lower bound negate`() {
        val gt = lower(LowerBoundOp.GREATER_THAN, "1.0.0").negate()
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, gt.operator)
        assertEquals(v("1.0.0"), gt.version)
        val gte = lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0").negate()
        assertEquals(UpperBoundOp.LESS_THAN, gte.operator)
        assertEquals(v("1.0.0"), gte.version)
    }

    @Test
    fun `negated lower bound is the complement`() {
        listOf(LowerBoundOp.GREATER_THAN, LowerBoundOp.GREATER_THAN_OR_EQUAL).forEach { op ->
            val c = lower(op, "2.0.0")
            listOf("1.0.0", "2.0.0-rc", "2.0.0", "2.0.1", "3.0.0").forEach {
                assertEquals(!c.isSatisfiedBy(v(it)), c.negate().isSatisfiedBy(v(it)), "$op $it")
            }
        }
    }

    // ---------- UpperBoundCondition ----------

    @ParameterizedTest
    @CsvSource(
        "LESS_THAN, 1.0.0, 1.0.0, false",
        "LESS_THAN, 1.0.0, 0.9.9, true",
        "LESS_THAN, 1.0.0, 1.0.1, false",
        "LESS_THAN, 1.0.0, 1.0.0-alpha, true",
        "LESS_THAN_OR_EQUAL, 1.0.0, 1.0.0, true",
        "LESS_THAN_OR_EQUAL, 1.0.0, 0.9.9, true",
        "LESS_THAN_OR_EQUAL, 1.0.0, 1.0.1, false",
        "LESS_THAN_OR_EQUAL, 1.0.0, 1.0.0-alpha, true",
    )
    fun `upper bound condition`(op: UpperBoundOp, target: String, candidate: String, expected: Boolean) {
        assertEquals(expected, UpperBoundCondition(op, v(target)).isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `upper bound negate`() {
        val lt = upper(UpperBoundOp.LESS_THAN, "1.0.0").negate()
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, lt.operator)
        assertEquals(v("1.0.0"), lt.version)
        val lte = upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0").negate()
        assertEquals(LowerBoundOp.GREATER_THAN, lte.operator)
        assertEquals(v("1.0.0"), lte.version)
    }

    @Test
    fun `negated upper bound is the complement`() {
        listOf(UpperBoundOp.LESS_THAN, UpperBoundOp.LESS_THAN_OR_EQUAL).forEach { op ->
            val c = upper(op, "2.0.0")
            listOf("1.0.0", "2.0.0-rc", "2.0.0", "2.0.1", "3.0.0").forEach {
                assertEquals(!c.isSatisfiedBy(v(it)), c.negate().isSatisfiedBy(v(it)), "$op $it")
            }
        }
    }

    // ---------- compareTo ----------

    @Test
    fun `bound conditions compare by version first`() {
        assertTrue(lower(LowerBoundOp.GREATER_THAN, "1.0.0") < lower(LowerBoundOp.GREATER_THAN, "2.0.0"))
        assertTrue(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "3.0.0") > upper(UpperBoundOp.LESS_THAN, "2.0.0"))
        assertTrue(upper(UpperBoundOp.LESS_THAN, "1.0.0") < upper(UpperBoundOp.LESS_THAN, "1.0.1"))
        assertTrue(upper(UpperBoundOp.LESS_THAN, "1.0.0") < lower(LowerBoundOp.GREATER_THAN, "1.0.1"))
        assertTrue(lower(LowerBoundOp.GREATER_THAN, "1.0.0-alpha") < lower(LowerBoundOp.GREATER_THAN, "1.0.0"))
    }

    @Test
    fun `lower bound compared with same version lower bound`() {
        val gt = lower(LowerBoundOp.GREATER_THAN, "1.0.0")
        val gte = lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0")
        assertEquals(1, gt.compareTo(gte))
        assertEquals(-1, gte.compareTo(gt))
        assertEquals(0, gt.compareTo(lower(LowerBoundOp.GREATER_THAN, "1.0.0")))
        assertEquals(0, gte.compareTo(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0")))
    }

    @Test
    fun `upper bound compared with same version upper bound`() {
        val lt = upper(UpperBoundOp.LESS_THAN, "1.0.0")
        val lte = upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0")
        assertEquals(-1, lt.compareTo(lte))
        assertEquals(1, lte.compareTo(lt))
        assertEquals(0, lt.compareTo(upper(UpperBoundOp.LESS_THAN, "1.0.0")))
        assertEquals(0, lte.compareTo(upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0")))
    }

    @Test
    fun `lower and upper bound with same version`() {
        val lowers = listOf(LowerBoundOp.GREATER_THAN, LowerBoundOp.GREATER_THAN_OR_EQUAL).map { lower(it, "1.0.0") }
        val uppers = listOf(UpperBoundOp.LESS_THAN, UpperBoundOp.LESS_THAN_OR_EQUAL).map { upper(it, "1.0.0") }
        lowers.forEach { l ->
            uppers.forEach { u ->
                assertEquals(1, l.compareTo(u))
                assertEquals(-1, u.compareTo(l))
            }
        }
    }

    @Test
    fun `bounds sort as expected`() {
        val sorted =
            listOf<BoundCondition>(
                lower(LowerBoundOp.GREATER_THAN, "1.0.0"),
                upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0"),
                lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"),
                upper(UpperBoundOp.LESS_THAN, "1.0.0"),
                lower(LowerBoundOp.GREATER_THAN, "0.5.0"),
            ).sorted()
        assertEquals(
            listOf("0.5.0", "1.0.0", "1.0.0", "1.0.0", "1.0.0"),
            sorted.map { it.version.toString() },
        )
        assertEquals(
            listOf(">0.5.0", "<1.0.0", "<=1.0.0", ">=1.0.0", ">1.0.0"),
            sorted.map { "${it.operator}${it.version}" },
        )
    }

    // ---------- RangeCondition ----------

    @ParameterizedTest
    @CsvSource(
        "0.9.9, false",
        "1.0.0, true",
        "1.5.0, true",
        "1.9.9, true",
        "2.0.0, false",
        "2.0.1, false",
    )
    fun `range condition requires both bounds`(candidate: String, expected: Boolean) {
        val range = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "2.0.0"))
        assertEquals(expected, range.isSatisfiedBy(v(candidate)))
    }

    @Test
    fun `range condition honours exclusive and inclusive edges`() {
        val range = RangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0"))
        assertFalse(range.isSatisfiedBy(v("1.0.0")))
        assertTrue(range.isSatisfiedBy(v("2.0.0")))
        assertSame(range.start.version, range.start.version)
        assertEquals(LowerBoundOp.GREATER_THAN, range.start.operator)
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, range.end.operator)
    }

    // ---------- NonIntersectingRangeCondition ----------

    @ParameterizedTest
    @CsvSource(
        "0.5.0, true",
        "1.0.0, false",
        "1.5.0, false",
        "2.0.0, false",
        "2.0.1, true",
        "9.0.0, true",
    )
    fun `non intersecting range requires either bound`(candidate: String, expected: Boolean) {
        val c = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "2.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertEquals(expected, c.isSatisfiedBy(v(candidate)))
        assertEquals(LowerBoundOp.GREATER_THAN, c.lower.operator)
        assertEquals(UpperBoundOp.LESS_THAN, c.upper.operator)
    }

    // ---------- reduce / helpers (internal) ----------

    @Test
    fun `reduce of single plain condition returns it`() {
        val c = lower(LowerBoundOp.GREATER_THAN, "1.0.0")
        val result = listOf<Condition>(c).reduce()
        assertEquals(1, result.size)
        assertSame(c, result[0])
    }

    @Test
    fun `reduce splits a lone non intersecting range with distinct versions`() {
        val n = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "2.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        val result = listOf<Condition>(n).reduce()
        assertEquals(2, result.size)
        assertSame(n.lower, result[0])
        assertSame(n.upper, result[1])
    }

    @Test
    fun `reduce keeps a lone non intersecting range with equal versions`() {
        val n = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        val result = listOf<Condition>(n).reduce()
        assertEquals(listOf<Condition>(n), result)
    }

    @Test
    fun `reduce intersects several bounds into a range`() {
        val result =
            listOf<Condition>(
                lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"),
                lower(LowerBoundOp.GREATER_THAN, "1.5.0"),
                upper(UpperBoundOp.LESS_THAN, "3.0.0"),
                upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0"),
            ).reduce()
        assertEquals(1, result.size)
        val range = assertIs<RangeCondition>(result[0])
        assertEquals(">", range.start.operator.toString())
        assertEquals(v("1.5.0"), range.start.version)
        assertEquals("<=", range.end.operator.toString())
        assertEquals(v("2.0.0"), range.end.version)
    }

    @Test
    fun `reduceConditions single returns the same instance`() {
        val c = upper(UpperBoundOp.LESS_THAN, "1.0.0")
        assertSame(c, listOf<Condition>(c).reduceConditions())
    }

    @Test
    fun `reduceConditions picks the max lower and min upper`() {
        val reduced =
            listOf<Condition>(
                lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"),
                lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.2.0"),
            ).reduceConditions()
        val lowerOnly = assertIs<LowerBoundCondition>(reduced)
        assertEquals(v("1.2.0"), lowerOnly.version)

        val upperReduced =
            listOf<Condition>(
                upper(UpperBoundOp.LESS_THAN, "3.0.0"),
                upper(UpperBoundOp.LESS_THAN, "2.0.0"),
            ).reduceConditions()
        assertEquals(v("2.0.0"), assertIs<UpperBoundCondition>(upperReduced).version)
    }

    @Test
    fun `reduceConditions rejects inverted range`() {
        assertThrows<ConstraintFormatException> {
            listOf<Condition>(
                lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "2.0.0"),
                upper(UpperBoundOp.LESS_THAN, "1.0.0"),
            ).reduceConditions()
        }
    }

    @Test
    fun `reduceConditions with no bounds throws`() {
        assertThrows<ConstraintFormatException> {
            listOf<Condition>(
                EqualityCondition(EqualityOp.EQUAL, v("1.0.0")),
                EqualityCondition(EqualityOp.NOT_EQUAL, v("2.0.0")),
            ).reduceConditions()
        }
    }

    @Test
    fun `reduceConditions merges ranges and bounds`() {
        val r =
            listOf<Condition>(
                RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "5.0.0")),
                lower(LowerBoundOp.GREATER_THAN, "2.0.0"),
                upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "4.0.0"),
            ).reduceConditions()
        val range = assertIs<RangeCondition>(r)
        assertEquals(v("2.0.0"), range.start.version)
        assertEquals(LowerBoundOp.GREATER_THAN, range.start.operator)
        assertEquals(v("4.0.0"), range.end.version)
    }

    @Test
    fun `max lower and min upper helpers ignore other conditions`() {
        val list =
            listOf<Condition>(
                EqualityCondition(EqualityOp.EQUAL, v("9.0.0")),
                lower(LowerBoundOp.GREATER_THAN, "1.0.0"),
                RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "3.0.0"), upper(UpperBoundOp.LESS_THAN, "8.0.0")),
                upper(UpperBoundOp.LESS_THAN, "6.0.0"),
                NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "100.0.0"), upper(UpperBoundOp.LESS_THAN, "0.0.1")),
            )
        assertEquals(v("3.0.0"), list.maxLowerBoundWithoutNonIntersecting()!!.version)
        assertEquals(v("6.0.0"), list.minUpperBoundWithoutNonIntersecting()!!.version)
        assertEquals(null, listOf<Condition>(EqualityCondition(EqualityOp.EQUAL, v("1.0.0"))).maxLowerBoundWithoutNonIntersecting())
        assertEquals(null, listOf<Condition>(EqualityCondition(EqualityOp.EQUAL, v("1.0.0"))).minUpperBoundWithoutNonIntersecting())
    }

    @Test
    fun `rangeToEquality converts degenerate ranges`() {
        val eq = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "1.0.0")).rangeToEquality()
        assertEquals(EqualityOp.EQUAL, assertIs<EqualityCondition>(eq).operator)
        assertEquals(v("1.0.0"), eq.version)

        val ne = RangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0")).rangeToEquality()
        assertEquals(EqualityOp.NOT_EQUAL, assertIs<EqualityCondition>(ne).operator)

        val ne2 = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0")).rangeToEquality()
        assertEquals(EqualityOp.NOT_EQUAL, assertIs<EqualityCondition>(ne2).operator)
    }

    @Test
    fun `rangeToEquality leaves other conditions alone`() {
        val inclusiveExclusive = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertSame(inclusiveExclusive, inclusiveExclusive.rangeToEquality())
        val different = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN_OR_EQUAL, "2.0.0"))
        assertSame(different, different.rangeToEquality())
        val nonInt = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertSame(nonInt, nonInt.rangeToEquality())
        val nonInt2 = NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "2.0.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertSame(nonInt2, nonInt2.rangeToEquality())
        val l = lower(LowerBoundOp.GREATER_THAN, "1.0.0")
        assertSame(l, l.rangeToEquality())
    }

    @Test
    fun `isInIgnoreRange for bounds and ranges`() {
        val n = listOf(NonIntersectingRangeCondition(lower(LowerBoundOp.GREATER_THAN, "3.0.0"), upper(UpperBoundOp.LESS_THAN, "2.0.0")))
        // 2.5.0 sits in the excluded gap (2.0.0, 3.0.0)
        assertTrue(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "2.5.0").isInIgnoreRange(n))
        assertFalse(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "1.0.0").isInIgnoreRange(n))
        assertFalse(upper(UpperBoundOp.LESS_THAN, "4.0.0").isInIgnoreRange(n))
        assertFalse(EqualityCondition(EqualityOp.EQUAL, v("2.5.0")).isInIgnoreRange(n))
        val inGap = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "2.2.0"), upper(UpperBoundOp.LESS_THAN, "2.8.0"))
        assertTrue(inGap.isInIgnoreRange(n))
        val outside = RangeCondition(lower(LowerBoundOp.GREATER_THAN_OR_EQUAL, "0.1.0"), upper(UpperBoundOp.LESS_THAN, "1.0.0"))
        assertFalse(outside.isInIgnoreRange(n))
        assertFalse(lower(LowerBoundOp.GREATER_THAN, "1.0.0").isInIgnoreRange(emptyList()))
    }

    @Test
    fun `custom condition works through Constraint-independent contract`() {
        val always = object : Condition {
            override fun isSatisfiedBy(version: Version): Boolean = true
        }
        assertTrue(always.isSatisfiedBy(Version.min))
    }
}
