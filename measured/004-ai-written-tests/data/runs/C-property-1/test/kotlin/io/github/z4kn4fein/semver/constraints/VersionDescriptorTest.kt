package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.nextMajor
import io.github.z4kn4fein.semver.nextMinor
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.element
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionDescriptorTest {
    @Test
    fun toStringFormatsAllParts() {
        assertEquals("1", VersionDescriptor("1", null, null).toString())
        assertEquals("1.2", VersionDescriptor("1", "2", null).toString())
        assertEquals("1.2.3", VersionDescriptor("1", "2", "3").toString())
        assertEquals("1.2.3-beta.1", VersionDescriptor("1", "2", "3", "beta.1").toString())
        assertEquals("1.2.3+b5", VersionDescriptor("1", "2", "3", null, "b5").toString())
        assertEquals("1.2.3-rc+b5", VersionDescriptor("1", "2", "3", "rc", "b5").toString())
        assertEquals("1.x.*", VersionDescriptor("1", "x", "*").toString())
    }

    @Test
    fun wildcardFlags() {
        val concrete = VersionDescriptor("1", "2", "3")
        assertFalse(concrete.isMajorWildcard)
        assertFalse(concrete.isMinorWildcard)
        assertFalse(concrete.isPatchWildcard)
        assertFalse(concrete.isWildcard)

        val partial = VersionDescriptor("1", null, null)
        assertFalse(partial.isMajorWildcard)
        assertTrue(partial.isMinorWildcard)
        assertTrue(partial.isPatchWildcard)
        assertTrue(partial.isWildcard)

        assertTrue(VersionDescriptor("1", "2", null).isWildcard)
        assertFalse(VersionDescriptor("1", "2", null).isMinorWildcard)
        assertTrue(VersionDescriptor("1", "2", null).isPatchWildcard)
    }

    @Test
    fun eachWildcardTokenIsRecognisedInEachPosition() =
        runBlocking {
            checkAll(wildcardTokens) { w ->
                assertTrue(VersionDescriptor(w, "1", "1").isMajorWildcard)
                assertTrue(VersionDescriptor(w, "1", "1").isWildcard)
                assertTrue(VersionDescriptor("1", w, "1").isMinorWildcard)
                assertFalse(VersionDescriptor("1", w, "1").isMajorWildcard)
                assertTrue(VersionDescriptor("1", "1", w).isPatchWildcard)
                assertFalse(VersionDescriptor("1", "1", w).isMinorWildcard)
            }
        }

    @Test
    fun numbersAreParsedFromStrings() =
        runBlocking {
            checkAll(smallInt, smallInt, smallInt) { a, b, c ->
                val d = VersionDescriptor("$a", "$b", "$c")
                assertEquals(a, d.major)
                assertEquals(b, d.minor)
                assertEquals(c, d.patch)
                assertEquals("$a.$b.$c", d.toString())
            }
        }

    @Test
    fun nonNumericPartsThrow() {
        val major = assertFailsWith<ConstraintFormatException> { VersionDescriptor("x", "1", "1").major }
        assertEquals("Invalid MAJOR number in: x.1.1", major.message)
        val minor = assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "*", "1").minor }
        assertEquals("Invalid MINOR number in: 1.*.1", minor.message)
        val patch = assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "1", "X").patch }
        assertEquals("Invalid PATCH number in: 1.1.X", patch.message)
    }

    @Test
    fun missingPartsThrowOnAccess() {
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", null, null).minor }
        assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "2", null).patch }
    }

    @Test
    fun dataClassEqualityAndCopy() {
        val a = VersionDescriptor("1", "2", "3", "a", "b")
        assertEquals(a, VersionDescriptor("1", "2", "3", "a", "b"))
        assertEquals(a.hashCode(), VersionDescriptor("1", "2", "3", "a", "b").hashCode())
        assertEquals(VersionDescriptor("1", "2", "4", "a", "b"), a.copy(patchString = "4"))
        assertNull(VersionDescriptor("1", null, null).preRelease)
        assertNull(VersionDescriptor("1", null, null).buildMetadata)
    }

    // ---- toCondition ----

    @ParameterizedTest
    @ValueSource(strings = ["*", "x", "X"])
    fun majorWildcardWithOpenOperatorsMatchesEverything(w: String) {
        val d = VersionDescriptor(w, null, null)
        for (op in listOf(EqualityOp.EQUAL, LowerBoundOp.GREATER_THAN_OR_EQUAL, UpperBoundOp.LESS_THAN_OR_EQUAL)) {
            val c = d.toCondition(op)
            assertIs<LowerBoundCondition>(c)
            assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.operator)
            assertEquals(Version.min, c.version)
        }
    }

    @Test
    fun majorWildcardWithExcludingOperatorsMatchesNothingStable() {
        val d = VersionDescriptor("*", null, null)
        for (op in listOf<Operator>(LowerBoundOp.GREATER_THAN, UpperBoundOp.LESS_THAN, EqualityOp.NOT_EQUAL)) {
            val c = d.toCondition(op)
            assertIs<UpperBoundCondition>(c)
            assertEquals(UpperBoundOp.LESS_THAN, c.operator)
            assertEquals(0, c.version.major)
            assertEquals(0, c.version.minor)
            assertEquals(0, c.version.patch)
        }
    }

    @Test
    fun defaultOperatorIsEqual() {
        val c = VersionDescriptor("1", "2", "3").toCondition()
        assertIs<EqualityCondition>(c)
        assertEquals(EqualityOp.EQUAL, c.operator)
        assertEquals(Version(1, 2, 3), c.version)
    }

    @Test
    fun minorWildcardBuildsMajorRange() =
        runBlocking {
            checkAll(smallInt, wildcardTokens) { major, w ->
                val c = VersionDescriptor("$major", w, null).toCondition()
                assertIs<RangeCondition>(c)
                assertEquals(LowerBoundOp.GREATER_THAN_OR_EQUAL, c.start.operator)
                assertEquals(Version(major, 0, 0), c.start.version)
                assertEquals(UpperBoundOp.LESS_THAN, c.end.operator)
                assertEquals(Version(major + 1, 0, 0), c.end.version)
            }
        }

    @Test
    fun omittedMinorBehavesLikeWildcard() =
        runBlocking {
            checkAll(smallInt) { major ->
                val a = VersionDescriptor("$major", null, null).toCondition() as RangeCondition
                val b = VersionDescriptor("$major", "x", "x").toCondition() as RangeCondition
                assertEquals(a.start.version, b.start.version)
                assertEquals(a.end.version, b.end.version)
            }
        }

    @Test
    fun patchWildcardBuildsMinorRange() =
        runBlocking {
            checkAll(smallInt, smallInt, wildcardTokens) { major, minor, w ->
                val c = VersionDescriptor("$major", "$minor", w).toCondition(UpperBoundOp.LESS_THAN)
                assertIs<RangeCondition>(c)
                assertEquals(Version(major, minor, 0), c.start.version)
                assertEquals(Version(major, minor + 1, 0), c.end.version)
            }
        }

    @Test
    fun rangeEndIsExcludingAndSitsBelowAnyPreReleaseOfNextVersion() {
        val c = VersionDescriptor("1", "2", null).toCondition() as RangeCondition
        assertEquals(UpperBoundOp.LESS_THAN, c.end.operator)
        // the end is the lowest possible pre-release of 1.3.0, so 1.3.0-alpha is outside the range
        assertFalse(c.isSatisfiedBy(Version.parse("1.3.0-alpha")))
        assertTrue(c.isSatisfiedBy(Version.parse("1.2.99")))
        assertTrue(c.end.version.isPreRelease)
        assertEquals(Version(1, 3, 0).copy(preRelease = ""), c.end.version)
    }

    @Test
    fun wildcardRangeKeepsPreReleaseAndBuildOfTheStart() {
        val c = VersionDescriptor("1", "x", null, "beta", "meta").toCondition() as RangeCondition
        assertEquals("beta", c.start.version.preRelease)
        assertEquals("meta", c.start.version.buildMetadata)
    }

    @Test
    fun concreteVersionsFollowTheOperatorFamily() =
        runBlocking {
            checkAll(anyVersion, equalityOps, lowerOps, upperOps) { v, eq, lo, up ->
                val d = VersionDescriptor("${v.major}", "${v.minor}", "${v.patch}", v.preRelease)

                val e = d.toCondition(eq)
                assertIs<EqualityCondition>(e)
                assertEquals(eq, e.operator)
                assertEquals(v, e.version)

                val l = d.toCondition(lo)
                assertIs<LowerBoundCondition>(l)
                assertEquals(lo, l.operator)
                assertEquals(v, l.version)

                val u = d.toCondition(up)
                assertIs<UpperBoundCondition>(u)
                assertEquals(up, u.operator)
                assertEquals(v, u.version)
            }
        }

    @Test
    fun buildMetadataIsKeptOnConcreteConditions() {
        val c = VersionDescriptor("1", "2", "3", null, "build.9").toCondition()
        assertIs<EqualityCondition>(c)
        assertEquals("build.9", c.version.buildMetadata)
    }

    @Test
    fun unknownOperatorImplementationIsRejected() {
        val custom = object : Operator {}
        val ex = assertFailsWith<ConstraintFormatException> { VersionDescriptor("1", "2", "3").toCondition(custom) }
        assertTrue(ex.message!!.startsWith("Invalid operator: "))
    }

    @Test
    fun wildcardBeatsUnknownOperator() {
        // wildcard descriptors never look at the operator type for ranges
        val custom = object : Operator {}
        assertIs<RangeCondition>(VersionDescriptor("1", null, null).toCondition(custom))
        assertIs<LowerBoundCondition>(VersionDescriptor("*", null, null).toCondition(custom))
    }

    @Test
    fun rangeFromMinorWildcardContainsExactlyTheSameMajor() =
        runBlocking {
            checkAll(smallInt, stableVersion) { major, v ->
                val c = VersionDescriptor("$major", "x", "x").toCondition()
                c.isSatisfiedBy(v) shouldBe (v.major == major)
                // sanity: same boundaries expressed through the helper functions
                val base = Version(major = major)
                (c as RangeCondition).end.version shouldBe base.nextMajor(preRelease = "")
            }
        }

    @Test
    fun rangeFromPatchWildcardContainsExactlyTheSameMinor() =
        runBlocking {
            checkAll(smallInt, smallInt, stableVersion) { major, minor, v ->
                val c = VersionDescriptor("$major", "$minor", "*").toCondition()
                c.isSatisfiedBy(v) shouldBe (v.major == major && v.minor == minor)
                (c as RangeCondition).end.version shouldBe Version(major, minor, 0).nextMinor(preRelease = "")
            }
        }

    @Test
    fun descriptorWithAnyMixOfPartsAlwaysFormatsBackWithItsComponents() =
        runBlocking {
            val part = Arb.element("0", "1", "12", "x", "*")
            checkAll(Arb.bind(part, part, part) { a, b, c -> Triple(a, b, c) }) { (a, b, c) ->
                VersionDescriptor(a, b, c).toString() shouldBe "$a.$b.$c"
            }
        }
}
