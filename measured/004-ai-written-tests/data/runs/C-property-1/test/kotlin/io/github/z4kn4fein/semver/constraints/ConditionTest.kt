package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

private fun v(text: String) = Version.parse(text)

class ConditionTest {
    // ---- EqualityCondition ----

    @Test
    fun equalityExamples() {
        val eq = EqualityCondition(EqualityOp.EQUAL, v("1.2.3"))
        assertTrue(eq.isSatisfiedBy(v("1.2.3")))
        assertTrue(eq.isSatisfiedBy(v("1.2.3+build")))
        assertFalse(eq.isSatisfiedBy(v("1.2.4")))
        assertFalse(eq.isSatisfiedBy(v("1.2.3-alpha")))

        val ne = EqualityCondition(EqualityOp.NOT_EQUAL, v("1.2.3"))
        assertFalse(ne.isSatisfiedBy(v("1.2.3")))
        assertTrue(ne.isSatisfiedBy(v("1.2.4")))
        assertTrue(ne.isSatisfiedBy(v("1.2.3-alpha")))
    }

    @Test
    fun equalityMatchesIffVersionsAreEqual() =
        runBlocking {
            checkAll(anyVersion, anyVersion) { target, candidate ->
                EqualityCondition(EqualityOp.EQUAL, target).isSatisfiedBy(candidate) shouldBe (candidate == target)
                EqualityCondition(EqualityOp.NOT_EQUAL, target).isSatisfiedBy(candidate) shouldBe (candidate != target)
            }
        }

    @Test
    fun equalityNegationFlipsOperator() {
        val eq = EqualityCondition(EqualityOp.EQUAL, v("2.0.0"))
        assertEquals(EqualityOp.NOT_EQUAL, eq.negate().operator)
        assertEquals(EqualityOp.EQUAL, eq.negate().negate().operator)
        assertEquals(v("2.0.0"), eq.negate().version)
    }

    @Test
    fun equalityNegationComplementsSatisfaction() =
        runBlocking {
            checkAll(anyVersion, anyVersion, equalityOps) { target, candidate, op ->
                val c = EqualityCondition(op, target)
                c.negate().isSatisfiedBy(candidate) shouldBe !c.isSatisfiedBy(candidate)
            }
        }

    // ---- LowerBoundCondition ----

    @Test
    fun lowerBoundExamples() {
        val gt = LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0"))
        assertFalse(gt.isSatisfiedBy(v("1.0.0")))
        assertTrue(gt.isSatisfiedBy(v("1.0.1")))
        assertFalse(gt.isSatisfiedBy(v("0.9.9")))
        assertFalse(gt.isSatisfiedBy(v("1.0.0-rc.1")))
        val ge = LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0"))
        assertTrue(ge.isSatisfiedBy(v("1.0.0")))
        assertTrue(ge.isSatisfiedBy(v("1.0.0+meta")))
        assertFalse(ge.isSatisfiedBy(v("1.0.0-rc.1")))
    }

    @Test
    fun lowerBoundMatchesVersionOrdering() =
        runBlocking {
            checkAll(anyVersion, anyVersion) { target, candidate ->
                LowerBoundCondition(LowerBoundOp.GREATER_THAN, target).isSatisfiedBy(candidate) shouldBe (candidate > target)
                LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, target).isSatisfiedBy(candidate) shouldBe (candidate >= target)
            }
        }

    @Test
    fun lowerBoundNegation() {
        val gt = LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0")).negate()
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, gt.operator)
        assertEquals(v("1.0.0"), gt.version)
        val ge = LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")).negate()
        assertEquals(UpperBoundOp.LESS_THAN, ge.operator)
    }

    @Test
    fun lowerBoundNegationComplementsSatisfaction() =
        runBlocking {
            checkAll(anyVersion, anyVersion, lowerOps) { target, candidate, op ->
                val c = LowerBoundCondition(op, target)
                c.negate().isSatisfiedBy(candidate) shouldBe !c.isSatisfiedBy(candidate)
            }
        }

    @Test
    fun lowerBoundDoubleNegationIsIdentity() =
        runBlocking {
            checkAll(anyVersion, lowerOps) { target, op ->
                val back = LowerBoundCondition(op, target).negate().negate()
                back.operator shouldBe op
                back.version shouldBe target
            }
        }

    // ---- UpperBoundCondition ----

    @Test
    fun upperBoundExamples() {
        val lt = UpperBoundCondition(UpperBoundOp.LESS_THAN, v("2.0.0"))
        assertTrue(lt.isSatisfiedBy(v("1.9.9")))
        assertFalse(lt.isSatisfiedBy(v("2.0.0")))
        assertTrue(lt.isSatisfiedBy(v("2.0.0-alpha")))
        val le = UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("2.0.0"))
        assertTrue(le.isSatisfiedBy(v("2.0.0")))
        assertFalse(le.isSatisfiedBy(v("2.0.1")))
    }

    @Test
    fun upperBoundMatchesVersionOrdering() =
        runBlocking {
            checkAll(anyVersion, anyVersion) { target, candidate ->
                UpperBoundCondition(UpperBoundOp.LESS_THAN, target).isSatisfiedBy(candidate) shouldBe (candidate < target)
                UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, target).isSatisfiedBy(candidate) shouldBe (candidate <= target)
            }
        }

    @Test
    fun upperBoundNegation() {
        val lt = UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")).negate()
        assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, lt.operator)
        val le = UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("1.0.0")).negate()
        assertEquals(LowerBoundOp.GREATER_THAN, le.operator)
        assertEquals(v("1.0.0"), le.version)
    }

    @Test
    fun upperBoundNegationComplementsSatisfaction() =
        runBlocking {
            checkAll(anyVersion, anyVersion, upperOps) { target, candidate, op ->
                val c = UpperBoundCondition(op, target)
                c.negate().isSatisfiedBy(candidate) shouldBe !c.isSatisfiedBy(candidate)
            }
        }

    @Test
    fun upperBoundDoubleNegationIsIdentity() =
        runBlocking {
            checkAll(anyVersion, upperOps) { target, op ->
                val back = UpperBoundCondition(op, target).negate().negate()
                back.operator shouldBe op
                back.version shouldBe target
            }
        }

    // ---- Bound ordering ----

    private fun bound(
        isLower: Boolean,
        strict: Boolean,
        version: Version,
    ): BoundCondition =
        if (isLower) {
            LowerBoundCondition(if (strict) LowerBoundOp.GREATER_THAN else LowerBoundOp.GREATER_THAN_OR_EQUAL, version)
        } else {
            UpperBoundCondition(if (strict) UpperBoundOp.LESS_THAN else UpperBoundOp.LESS_THAN_OR_EQUAL, version)
        }

    @Test
    fun compareToOrdersByVersionFirst() {
        val a = LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0"))
        val b = UpperBoundCondition(UpperBoundOp.LESS_THAN, v("2.0.0"))
        assertTrue(a < b)
        assertTrue(b > a)
        assertTrue(a.compareTo(b) < 0)
        assertTrue(b.compareTo(a) > 0)
    }

    @Test
    fun sameVersionLowerBoundsOrderGreaterThanOrEqualFirst() {
        val ge = LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0"))
        val gt = LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0"))
        assertEquals(1, gt.compareTo(ge))
        assertEquals(-1, ge.compareTo(gt))
        assertEquals(0, ge.compareTo(LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0"))))
        assertEquals(0, gt.compareTo(LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0"))))
    }

    @Test
    fun sameVersionUpperBoundsOrderLessThanFirst() {
        val lt = UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0"))
        val le = UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("1.0.0"))
        assertEquals(-1, lt.compareTo(le))
        assertEquals(1, le.compareTo(lt))
        assertEquals(0, lt.compareTo(UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0"))))
        assertEquals(0, le.compareTo(UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("1.0.0"))))
    }

    @Test
    fun sameVersionLowerSortsAfterUpper() {
        for (strictLower in listOf(true, false)) {
            for (strictUpper in listOf(true, false)) {
                val lower = bound(true, strictLower, v("1.0.0"))
                val upper = bound(false, strictUpper, v("1.0.0"))
                assertEquals(1, lower.compareTo(upper))
                assertEquals(-1, upper.compareTo(lower))
            }
        }
    }

    @Test
    fun compareToIsAntisymmetricAndTransitive() =
        runBlocking {
            val boundArb =
                Arb.bind(anyVersion, Arb.boolean(), Arb.boolean()) { ver, lower, strict ->
                    bound(lower, strict, ver)
                }
            checkAll(boundArb, boundArb, boundArb) { a, b, c ->
                Integer.signum(a.compareTo(b)) shouldBe -Integer.signum(b.compareTo(a))
                if (a <= b && b <= c) {
                    (a <= c) shouldBe true
                }
            }
        }

    @Test
    fun sortedBoundsAreNonDecreasingInVersion() =
        runBlocking {
            val boundArb =
                Arb.bind(anyVersion, Arb.boolean(), Arb.boolean()) { ver, lower, strict ->
                    bound(lower, strict, ver)
                }
            checkAll(Arb.list(boundArb, 0..8)) { bounds ->
                val sorted = bounds.sorted()
                sorted.zipWithNext().forEach { (a, b) -> (a.version <= b.version) shouldBe true }
                sorted.size shouldBe bounds.size
            }
        }

    // ---- Range conditions ----

    @Test
    fun rangeIsConjunctionOfBounds() =
        runBlocking {
            checkAll(anyVersion, anyVersion, anyVersion, lowerOps, upperOps) { s, e, x, lo, up ->
                val start = LowerBoundCondition(lo, s)
                val end = UpperBoundCondition(up, e)
                RangeCondition(start, end).isSatisfiedBy(x) shouldBe (start.isSatisfiedBy(x) && end.isSatisfiedBy(x))
            }
        }

    @Test
    fun rangeExamples() {
        val r = RangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("2.0.0")),
        )
        assertTrue(r.isSatisfiedBy(v("1.0.0")))
        assertTrue(r.isSatisfiedBy(v("1.5.0")))
        assertFalse(r.isSatisfiedBy(v("2.0.0")))
        assertFalse(r.isSatisfiedBy(v("0.5.0")))
        assertEquals(v("1.0.0"), r.start.version)
        assertEquals(v("2.0.0"), r.end.version)
    }

    @Test
    fun nonIntersectingRangeIsDisjunctionOfBounds() =
        runBlocking {
            checkAll(anyVersion, anyVersion, anyVersion, lowerOps, upperOps) { s, e, x, lo, up ->
                val lower = LowerBoundCondition(lo, s)
                val upper = UpperBoundCondition(up, e)
                NonIntersectingRangeCondition(lower, upper).isSatisfiedBy(x) shouldBe
                    (lower.isSatisfiedBy(x) || upper.isSatisfiedBy(x))
            }
        }

    @Test
    fun nonIntersectingRangeExample() {
        val n = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("2.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        assertTrue(n.isSatisfiedBy(v("0.1.0")))
        assertTrue(n.isSatisfiedBy(v("3.0.0")))
        assertFalse(n.isSatisfiedBy(v("1.5.0")))
        assertFalse(n.isSatisfiedBy(v("1.0.0")))
        assertFalse(n.isSatisfiedBy(v("2.0.0")))
    }

    @Test
    fun greaterThanMinMatchesAllStableVersions() =
        runBlocking {
            assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, Condition.greaterThanMin.operator)
            assertEquals(Version.min, Condition.greaterThanMin.version)
            checkAll(stableVersion) { Condition.greaterThanMin.isSatisfiedBy(it) shouldBe true }
            assertFalse(Condition.greaterThanMin.isSatisfiedBy(v("0.0.0-alpha")))
        }

    // ---- reduce / reduceConditions ----

    @Test
    fun reduceSingleConditionIsKept() {
        val c = EqualityCondition(EqualityOp.EQUAL, v("1.0.0"))
        val r = listOf<Condition>(c).reduce()
        assertEquals(1, r.size)
        assertSame(c, r[0])
    }

    @Test
    fun reduceSplitsASingleNonIntersectingRange() {
        val n = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("2.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        val r = listOf<Condition>(n).reduce()
        assertEquals(2, r.size)
        assertIs<LowerBoundCondition>(r[0])
        assertIs<UpperBoundCondition>(r[1])
    }

    @Test
    fun reduceKeepsNonIntersectingRangeWithSameVersion() {
        val n = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        val r = listOf<Condition>(n).reduce()
        assertEquals(1, r.size)
        assertSame(n, r[0])
    }

    @Test
    fun reduceConditionsPicksTightestBounds() {
        val r = listOf<Condition>(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")),
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.5.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("3.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("2.0.0")),
        ).reduceConditions()
        assertIs<RangeCondition>(r)
        assertEquals(v("1.5.0"), r.start.version)
        assertEquals(LowerBoundOp.GREATER_THAN, r.start.operator)
        assertEquals(v("2.0.0"), r.end.version)
        assertEquals(UpperBoundOp.LESS_THAN_OR_EQUAL, r.end.operator)
    }

    @Test
    fun reduceConditionsWithOnlyOneSideReturnsThatBound() {
        val lowerOnly = listOf<Condition>(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")),
            LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("2.0.0")),
        ).reduceConditions()
        assertIs<LowerBoundCondition>(lowerOnly)
        assertEquals(v("2.0.0"), lowerOnly.version)

        val upperOnly = listOf<Condition>(
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("2.0.0")),
        ).reduceConditions()
        assertIs<UpperBoundCondition>(upperOnly)
        assertEquals(v("1.0.0"), upperOnly.version)
    }

    @Test
    fun reduceConditionsRejectsEmptyRange() {
        val ex = assertFailsWith<ConstraintFormatException> {
            listOf<Condition>(
                LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("2.0.0")),
                UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
            ).reduceConditions()
        }
        assertEquals("Condition produces an invalid range: >=2.0.0 <1.0.0", ex.message)
    }

    @Test
    fun reduceConditionsWithoutBoundsThrows() {
        val ex = assertFailsWith<ConstraintFormatException> {
            listOf<Condition>(
                EqualityCondition(EqualityOp.EQUAL, v("1.0.0")),
                EqualityCondition(EqualityOp.NOT_EQUAL, v("2.0.0")),
            ).reduceConditions()
        }
        assertEquals("Invalid condition.", ex.message)
    }

    @Test
    fun reducedAndConditionsSatisfyEveryOriginalCondition() =
        runBlocking {
            checkAll(stableVersion, stableVersion, stableVersion, lowerOps, upperOps) { lo, up, x, lop, uop ->
                val a = LowerBoundCondition(lop, lo)
                val b = UpperBoundCondition(uop, up)
                val reduced = runCatching { listOf<Condition>(a, b).reduceConditions() }.getOrNull()
                if (lo > up) {
                    (reduced == null) shouldBe true
                } else {
                    reduced!!.isSatisfiedBy(x) shouldBe (a.isSatisfiedBy(x) && b.isSatisfiedBy(x))
                }
            }
        }

    // ---- rangeToEquality ----

    @Test
    fun rangeToEqualityCollapsesPointRanges() {
        val point = RangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("1.0.0")),
        ).rangeToEquality()
        assertIs<EqualityCondition>(point)
        assertEquals(EqualityOp.EQUAL, point.operator)

        val hole = RangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        ).rangeToEquality()
        assertIs<EqualityCondition>(hole)
        assertEquals(EqualityOp.NOT_EQUAL, hole.operator)

        val notEq = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        ).rangeToEquality()
        assertIs<EqualityCondition>(notEq)
        assertEquals(EqualityOp.NOT_EQUAL, notEq.operator)
    }

    @Test
    fun rangeToEqualityLeavesOtherConditionsAlone() {
        val range = RangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        assertSame(range, range.rangeToEquality())
        val mixed = RangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("1.0.0")),
        )
        assertSame(mixed, mixed.rangeToEquality())
        val diff = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("2.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        assertSame(diff, diff.rangeToEquality())
        val sameVersionNonStrict = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        assertSame(sameVersionNonStrict, sameVersionNonStrict.rangeToEquality())
        val eq = EqualityCondition(EqualityOp.EQUAL, v("1.0.0"))
        assertSame(eq, eq.rangeToEquality())
    }

    @Test
    fun rangeToEqualityPreservesMeaning() =
        runBlocking {
            checkAll(anyVersion, anyVersion, lowerOps, upperOps, Arb.boolean()) { ver, x, lo, up, nonIntersecting ->
                val start = LowerBoundCondition(lo, ver)
                val end = UpperBoundCondition(up, ver)
                val c: Condition = if (nonIntersecting) NonIntersectingRangeCondition(start, end) else RangeCondition(start, end)
                c.rangeToEquality().isSatisfiedBy(x) shouldBe c.isSatisfiedBy(x)
            }
        }

    // ---- intersect helpers ----

    @Test
    fun minUpperAndMaxLowerBoundsIgnoreNonIntersectingRanges() {
        val list = listOf<Condition>(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("1.0.0")),
            RangeCondition(
                LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("3.0.0")),
                UpperBoundCondition(UpperBoundOp.LESS_THAN, v("9.0.0")),
            ),
            UpperBoundCondition(UpperBoundOp.LESS_THAN_OR_EQUAL, v("5.0.0")),
            NonIntersectingRangeCondition(
                LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("100.0.0")),
                UpperBoundCondition(UpperBoundOp.LESS_THAN, v("0.0.1")),
            ),
            EqualityCondition(EqualityOp.EQUAL, v("4.0.0")),
        )
        assertEquals(v("3.0.0"), list.maxLowerBoundWithoutNonIntersecting()!!.version)
        assertEquals(v("5.0.0"), list.minUpperBoundWithoutNonIntersecting()!!.version)
        assertEquals(null, emptyList<Condition>().maxLowerBoundWithoutNonIntersecting())
        assertEquals(null, listOf<Condition>(EqualityCondition(EqualityOp.EQUAL, v("1.0.0"))).minUpperBoundWithoutNonIntersecting())
    }

    @Test
    fun conflictingRangeAndNonIntersectingRangeThrow() {
        val ex = assertFailsWith<ConstraintFormatException> {
            listOf(
                NonIntersectingRangeCondition(
                    LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("2.0.0")),
                    UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
                ),
            ).getIntersectingBounds(
                RangeCondition(
                    LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("3.0.0")),
                    UpperBoundCondition(UpperBoundOp.LESS_THAN, v("0.5.0")),
                ),
            )
        }
        assertTrue(ex.message!!.startsWith("Conflicting range conditions:"))
    }

    @Test
    fun equalityConditionIsNeverInIgnoreRange() {
        val n = NonIntersectingRangeCondition(
            LowerBoundCondition(LowerBoundOp.GREATER_THAN, v("2.0.0")),
            UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.0.0")),
        )
        assertFalse(EqualityCondition(EqualityOp.EQUAL, v("1.5.0")).isInIgnoreRange(listOf(n)))
        assertTrue(LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.5.0")).isInIgnoreRange(listOf(n)))
        assertFalse(LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("5.0.0")).isInIgnoreRange(listOf(n)))
        assertTrue(
            RangeCondition(
                LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("1.2.0")),
                UpperBoundCondition(UpperBoundOp.LESS_THAN, v("1.8.0")),
            ).isInIgnoreRange(listOf(n)),
        )
        assertFalse(
            RangeCondition(
                LowerBoundCondition(LowerBoundOp.GREATER_THAN_OR_EQUAL, v("3.0.0")),
                UpperBoundCondition(UpperBoundOp.LESS_THAN, v("4.0.0")),
            ).isInIgnoreRange(listOf(n)),
        )
    }
}
