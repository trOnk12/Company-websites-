package constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.constraints.*
import io.github.z4kn4fein.semver.satisfies
import io.github.z4kn4fein.semver.satisfiesAll
import io.github.z4kn4fein.semver.satisfiesAny
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MatchingTest {
    private fun v(s: String) = Version.parse(s)

    private fun check(
        constraint: String,
        yes: List<String>,
        no: List<String>,
    ) {
        val c = constraint.toConstraint()
        for (s in yes) {
            assertTrue(c.isSatisfiedBy(v(s)), "[$constraint] should match $s")
            assertTrue(c satisfiedBy v(s), "[$constraint] infix should match $s")
            assertTrue(v(s) satisfies c, "[$constraint] satisfies should match $s")
        }
        for (s in no) {
            assertFalse(c.isSatisfiedBy(v(s)), "[$constraint] should not match $s")
            assertFalse(c satisfiedBy v(s), "[$constraint] infix should not match $s")
            assertFalse(v(s) satisfies c, "[$constraint] satisfies should not match $s")
        }
    }

    @Test
    fun equality() {
        check("1.2.3", listOf("1.2.3", "1.2.3+meta"), listOf("1.2.4", "1.2.2", "1.2.3-alpha", "0.2.3", "2.2.3", "1.3.3"))
        check("=1.2.3", listOf("1.2.3"), listOf("1.2.4", "1.2.2"))
        check("!=1.2.3", listOf("1.2.4", "1.2.2", "0.0.0", "2.0.0"), listOf("1.2.3"))
    }

    @Test
    fun comparison() {
        check(">1.2.3", listOf("1.2.4", "1.3.0", "2.0.0"), listOf("1.2.3", "1.2.2", "1.0.0", "0.9.9"))
        check(">=1.2.3", listOf("1.2.3", "1.2.4", "2.0.0"), listOf("1.2.2", "1.0.0"))
        check("<1.2.3", listOf("1.2.2", "1.0.0", "0.9.9"), listOf("1.2.3", "1.2.4", "2.0.0"))
        check("<=1.2.3", listOf("1.2.3", "1.2.2", "0.0.1"), listOf("1.2.4", "1.3.0", "2.0.0"))
    }

    @Test
    fun comparisonOnEveryVersionPart() {
        check(">=1.2.3", listOf("2.0.0", "1.3.0", "1.2.3"), listOf("0.9.9", "1.1.9", "1.2.2"))
        check("<1.2.3", listOf("0.9.9", "1.1.9", "1.2.2"), listOf("2.0.0", "1.3.0", "1.2.3"))
    }

    @Test
    fun preReleaseOrdering() {
        check(">=1.2.3-alpha", listOf("1.2.3-alpha", "1.2.3-beta", "1.2.3"), listOf("1.2.3-1", "1.2.2"))
        check("<1.2.3", listOf("1.2.3-alpha", "1.2.3-rc.1"), listOf("1.2.3"))
        check("<=1.2.3-beta", listOf("1.2.3-alpha", "1.2.3-beta"), listOf("1.2.3-gamma", "1.2.3"))
    }

    @Test
    fun wildcardsAndPartials() {
        check("*", listOf("0.0.0", "1.2.3", "99.0.0"), listOf())
        check("", listOf("0.0.0", "1.2.3"), listOf())
        check("1.x", listOf("1.0.0", "1.9.9"), listOf("0.9.9", "2.0.0", "2.0.0-0", "2.0.0-alpha"))
        check("1.2.x", listOf("1.2.0", "1.2.9"), listOf("1.1.9", "1.3.0", "1.3.0-0"))
        check(">1", listOf("2.0.0", "3.0.0"), listOf("1.9.9", "1.0.0", "0.1.0"))
        check(">1.2", listOf("1.3.0", "2.0.0"), listOf("1.2.9", "1.2.0"))
        check("<=1", listOf("1.0.0", "1.9.9", "0.1.0"), listOf("2.0.0"))
        check("<=1.2", listOf("1.2.9", "1.0.0"), listOf("1.3.0"))
        check("<1", listOf("0.9.9"), listOf("1.0.0"))
        check("!=1", listOf("0.9.9", "2.0.0"), listOf("1.0.0", "1.5.0", "1.9.9"))
        check("!=1.2", listOf("1.1.9", "1.3.0"), listOf("1.2.0", "1.2.9"))
        check("!=*", listOf(), listOf("0.0.0", "1.0.0"))
        check(">*", listOf(), listOf("0.0.0", "1.0.0"))
    }

    @Test
    fun tilde() {
        check("~1.2.3", listOf("1.2.3", "1.2.9"), listOf("1.2.2", "1.3.0", "1.3.0-0", "2.0.0"))
        check("~1.2", listOf("1.2.0", "1.2.9"), listOf("1.1.9", "1.3.0"))
        check("~1", listOf("1.0.0", "1.9.9"), listOf("0.9.9", "2.0.0"))
        check("~*", listOf("0.0.0", "5.0.0"), listOf())
    }

    @Test
    fun caret() {
        check("^1.2.3", listOf("1.2.3", "1.9.9"), listOf("1.2.2", "2.0.0", "2.0.0-0"))
        check("^0.2.3", listOf("0.2.3", "0.2.9"), listOf("0.2.2", "0.3.0", "1.0.0"))
        check("^0.0.3", listOf("0.0.3"), listOf("0.0.2", "0.0.4", "0.1.0"))
        check("^0.0.0", listOf("0.0.0"), listOf("0.0.1", "0.1.0"))
        check("^1.2", listOf("1.2.0", "1.9.0"), listOf("1.1.9", "2.0.0"))
        check("^0.2", listOf("0.2.0", "0.2.9"), listOf("0.1.9", "0.3.0"))
        check("^0.0", listOf("0.0.0", "0.0.9"), listOf("0.1.0"))
        check("^0", listOf("0.0.0", "0.9.9"), listOf("1.0.0"))
        check("^1", listOf("1.0.0", "1.9.9"), listOf("0.9.9", "2.0.0"))
        check("^*", listOf("0.0.0", "7.0.0"), listOf())
        check("^0.x", listOf("0.0.0", "0.9.9"), listOf("1.0.0"))
        check("^0.0.x", listOf("0.0.0", "0.0.9"), listOf("0.1.0"))
        check("^1.x", listOf("1.0.0", "1.9.9"), listOf("0.9.9", "2.0.0"))
        check("^1.2.x", listOf("1.2.0", "1.9.9"), listOf("1.1.9", "2.0.0"))
    }

    @Test
    fun hyphen() {
        check("1.2.3 - 2.3.4", listOf("1.2.3", "2.0.0", "2.3.4"), listOf("1.2.2", "2.3.5"))
        check("1 - 2", listOf("1.0.0", "2.9.9"), listOf("0.9.9", "3.0.0"))
        check("1.2.3 - 2.3", listOf("1.2.3", "2.3.9"), listOf("2.4.0"))
        check("1 - *", listOf("1.0.0", "50.0.0"), listOf("0.9.9"))
        check("* - 2", listOf("0.0.0", "2.9.9"), listOf("3.0.0"))
    }

    @Test
    fun andRanges() {
        check(">1.2.3 <2.0.0", listOf("1.2.4", "1.9.9"), listOf("1.2.3", "2.0.0", "0.1.0"))
        check(">=1.0.0 <=2.0.0", listOf("1.0.0", "2.0.0", "1.5.0"), listOf("0.9.9", "2.0.1"))
        check(">=1.0.0 <2.0.0 || >=3.0.0", listOf("1.0.0", "3.0.0", "9.0.0"), listOf("2.0.0", "2.9.9", "0.9.0"))
        check("1.2.3 || 1.2.4", listOf("1.2.3", "1.2.4"), listOf("1.2.5", "1.2.2"))
        check(">1.0.0 <1.0.0", listOf("0.0.1", "2.0.0"), listOf("1.0.0"))
    }

    @Test
    fun notEqualCombined() {
        check("!=1.2.3 >1.0.0", listOf("1.0.1", "1.2.2", "1.2.4", "5.0.0"), listOf("1.0.0", "1.2.3", "0.5.0"))
        check("!=1.2.3 <2.0.0", listOf("0.0.1", "1.2.2", "1.2.4", "1.9.9"), listOf("1.2.3", "2.0.0"))
        check(">1.0.0 !=1.2.3 <2.0.0", listOf("1.0.1", "1.2.2", "1.2.4", "1.9.9"), listOf("1.0.0", "1.2.3", "2.0.0", "0.5.0"))
        check("!=1.2.3", listOf("1.2.2", "1.2.4"), listOf("1.2.3"))
    }

    @Test
    fun maven() {
        val c = "(1.0.0,2.0.0]".toMavenConstraint()
        assertTrue(c.isSatisfiedBy(v("2.0.0")))
        assertFalse(c.isSatisfiedBy(v("1.0.0")))
    }

    @Test
    fun satisfiedByCollections() {
        val c = ">=1.0.0 <2.0.0".toConstraint()
        val all = listOf(v("1.0.0"), v("1.5.0"), v("1.9.9"))
        val some = listOf(v("0.5.0"), v("1.5.0"), v("2.5.0"))
        val none = listOf(v("0.5.0"), v("2.5.0"))
        assertTrue(c satisfiedByAll all)
        assertFalse(c satisfiedByAll some)
        assertFalse(c satisfiedByAll none)
        assertFalse(c satisfiedByAll listOf(v("1.5.0"), v("2.5.0")))
        assertFalse(c satisfiedByAll listOf(v("2.5.0"), v("1.5.0")))
        assertTrue(c satisfiedByAll emptyList())
        assertTrue(c satisfiedByAny all)
        assertTrue(c satisfiedByAny some)
        assertTrue(c satisfiedByAny listOf(v("2.5.0"), v("1.5.0")))
        assertFalse(c satisfiedByAny none)
        assertFalse(c satisfiedByAny emptyList())

        assertTrue(v("1.5.0") satisfiesAll listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint()))
        assertFalse(v("2.5.0") satisfiesAll listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint()))
        assertTrue(v("2.5.0") satisfiesAny listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint()))
        assertFalse(v("2.5.0") satisfiesAny listOf("<1.0.0".toConstraint(), "<2.0.0".toConstraint()))
    }

    @Test
    fun parsedConstraintsNormalizeRangeToEquality() {
        val c = ">=1.2.3 <=1.2.3".toConstraint()
        assertEquals("=1.2.3", c.toString())
        assertTrue(c.isSatisfiedBy(v("1.2.3")))
        assertFalse(c.isSatisfiedBy(v("1.2.4")))
        assertEquals("!=1.2.3", ">1.2.3 <1.2.3".toConstraint().toString())
        assertEquals("=1.2.3", "1.2.3 - 1.2.3".toConstraint().toString())
        assertEquals("!=1.2.3", "!=1.2.3".toConstraint().toString())
    }
}
