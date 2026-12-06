package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.github.z4kn4fein.semver.toVersion
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConstraintParseTest {
    private fun sat(constraint: String, version: String): Boolean =
        Constraint.parse(constraint).isSatisfiedBy(version.toVersion())

    @ParameterizedTest
    @CsvSource(
        "'', 0.0.0, true",
        "'', 5.0.0, true",
        "'   ', 1.2.3, true",
        "'', 1.0.0-alpha, true",
        "'*', 0.0.0, true",
        "'*', 9.9.9, true",
        "'x', 3.2.1, true",
        "'X', 3.2.1, true",
        "'>=*', 3.2.1, true",
        "'~*', 3.2.1, true",
        "'^*', 3.2.1, true",
    )
    fun `empty and wildcard constraints match everything`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @Test
    fun `blank constraint formats as greater than or equal to min`() {
        assertEquals(">=0.0.0", Constraint.parse("").toString())
        assertEquals(">=0.0.0", Constraint.parse("  ").toString())
        assertEquals(">=0.0.0", Constraint.parse("*").toString())
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3, 1.2.3, true",
        "1.2.3, 1.2.4, false",
        "1.2.3, 1.2.2, false",
        "=1.2.3, 1.2.3, true",
        "=1.2.3, 1.2.4, false",
        "v1.2.3, 1.2.3, true",
        "=v1.2.3, 1.2.3, true",
        "1.2.3, 1.2.3+build, true",
        "1.2.3-alpha, 1.2.3-alpha, true",
        "1.2.3-alpha, 1.2.3, false",
        "1.2.3-alpha, 1.2.3-beta, false",
    )
    fun `exact version`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "!=1.2.3, 1.2.3, false",
        "!=1.2.3, 1.2.4, true",
        "!=1.2.3, 1.2.2, true",
        "!=1.2.3, 0.0.0, true",
        "!=1.2.3, 1.2.3-alpha, true",
        "!=1.2.3, 1.2.3+meta, false",
    )
    fun `not equal operator`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        ">1.2.3, 1.2.3, false",
        ">1.2.3, 1.2.4, true",
        ">1.2.3, 1.2.2, false",
        ">1.2.3, 2.0.0, true",
        ">1.2.3, 1.2.4-alpha, true",
        ">=1.2.3, 1.2.3, true",
        ">=1.2.3, 1.2.4, true",
        ">=1.2.3, 1.2.2, false",
        ">=1.2.3, 1.2.3-alpha, false",
        "=>1.2.3, 1.2.3, true",
        "=>1.2.3, 1.2.2, false",
        "<1.2.3, 1.2.3, false",
        "<1.2.3, 1.2.2, true",
        "<1.2.3, 1.2.3-alpha, true",
        "<1.2.3, 1.2.4, false",
        "<=1.2.3, 1.2.3, true",
        "<=1.2.3, 1.2.2, true",
        "<=1.2.3, 1.2.4, false",
        "=<1.2.3, 1.2.3, true",
        "=<1.2.3, 1.2.4, false",
        ">= 1.2.3, 1.2.3, true",
        "> 1.2.3, 1.2.3, false",
        "< 1.2.3, 1.2.3, false",
    )
    fun `comparison operators`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "'>=1.0.0 <2.0.0', 1.0.0, true",
        "'>=1.0.0 <2.0.0', 1.9.9, true",
        "'>=1.0.0 <2.0.0', 2.0.0, false",
        "'>=1.0.0 <2.0.0', 0.9.9, false",
        "'>1.0.0 <=2.0.0', 1.0.0, false",
        "'>1.0.0 <=2.0.0', 2.0.0, true",
        "'>1.0.0 <=2.0.0', 2.0.1, false",
        "'<2.0.0 >=1.0.0', 1.5.0, true",
        "'<2.0.0 >=1.0.0', 2.5.0, false",
        "'>=1.0.0 >=1.5.0 <3.0.0 <2.0.0', 1.4.0, false",
        "'>=1.0.0 >=1.5.0 <3.0.0 <2.0.0', 1.5.0, true",
        "'>=1.0.0 >=1.5.0 <3.0.0 <2.0.0', 1.9.0, true",
        "'>=1.0.0 >=1.5.0 <3.0.0 <2.0.0', 2.0.0, false",
        "'>=1.0.0   <2.0.0', 1.2.0, true",
        "'>=1.0.0 >=1.0.0', 1.0.0, true",
        "'>=1.0.0 >=1.0.0', 0.9.0, false",
    )
    fun `and combinations`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "'<1.0.0 || >=2.0.0', 0.5.0, true",
        "'<1.0.0 || >=2.0.0', 1.5.0, false",
        "'<1.0.0 || >=2.0.0', 2.0.0, true",
        "'<1.0.0||>=2.0.0', 1.0.0, false",
        "'<1.0.0 | >=2.0.0', 3.0.0, true",
        "'1.0.0 || 2.0.0 || 3.0.0', 2.0.0, true",
        "'1.0.0 || 2.0.0 || 3.0.0', 4.0.0, false",
        "'>=1.0.0 <2.0.0 || >=3.0.0 <4.0.0', 1.5.0, true",
        "'>=1.0.0 <2.0.0 || >=3.0.0 <4.0.0', 2.5.0, false",
        "'>=1.0.0 <2.0.0 || >=3.0.0 <4.0.0', 3.5.0, true",
        "'>=1.0.0 <2.0.0 || >=3.0.0 <4.0.0', 4.0.0, false",
        "'>=1.0.0 <2.0.0 || || >=3.0.0', 5.0.0, true",
        "'|| >=3.0.0', 2.0.0, false",
        "'>=3.0.0 ||', 5.0.0, true",
    )
    fun `or combinations`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "1.2.3 - 2.3.4, 1.2.3, true",
        "1.2.3 - 2.3.4, 2.3.4, true",
        "1.2.3 - 2.3.4, 1.5.0, true",
        "1.2.3 - 2.3.4, 1.2.2, false",
        "1.2.3 - 2.3.4, 2.3.5, false",
        "1.2 - 2.3.4, 1.2.0, true",
        "1.2 - 2.3.4, 1.1.9, false",
        "1.2.3 - 2.3, 2.3.9, true",
        "1.2.3 - 2.3, 2.4.0, false",
        "1.2.3 - 2, 2.9.9, true",
        "1.2.3 - 2, 3.0.0, false",
        "1 - 2, 1.0.0, true",
        "1 - 2, 2.9.9, true",
        "1 - 2, 3.0.0, false",
        "1 - 2, 0.9.9, false",
        "1.2.3 - *, 99.0.0, true",
        "1.2.3 - *, 1.2.2, false",
        "v1.2.3 - v2.0.0, 1.5.0, true",
    )
    fun `hyphen ranges`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "1.x, 1.0.0, true",
        "1.x, 1.9.9, true",
        "1.x, 2.0.0, false",
        "1.x, 0.9.9, false",
        "1.*, 1.5.0, true",
        "1.X, 1.5.0, true",
        "1, 1.5.0, true",
        "1, 2.0.0, false",
        "1.2.x, 1.2.0, true",
        "1.2.x, 1.2.9, true",
        "1.2.x, 1.3.0, false",
        "1.2.x, 1.1.9, false",
        "1.2.*, 1.2.5, true",
        "1.2, 1.2.5, true",
        "1.2, 1.3.0, false",
        "=1.x, 1.5.0, true",
        "=1.x, 2.0.0, false",
        ">=1.x, 1.0.0, true",
        ">=1.x, 0.9.9, false",
        ">1.x, 1.9.9, false",
        ">1.x, 2.0.0, true",
        "<1.x, 0.9.9, true",
        "<1.x, 1.0.0, false",
        "<=1.x, 1.9.9, true",
        "<=1.x, 2.0.0, false",
        ">=1.2.x, 1.2.0, true",
        ">=1.2.x, 1.1.9, false",
        ">1.2.x, 1.2.9, false",
        ">1.2.x, 1.3.0, true",
        "<1.2.x, 1.1.9, true",
        "<1.2.x, 1.2.0, false",
        "<=1.2.x, 1.2.9, true",
        "<=1.2.x, 1.3.0, false",
    )
    fun `x ranges`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "!=1.x, 1.5.0, false",
        "!=1.x, 0.5.0, true",
        "!=1.x, 2.0.0, true",
        "!=1.2.x, 1.2.5, false",
        "!=1.2.x, 1.3.0, true",
        "!=1.2.x, 1.1.0, true",
    )
    fun `not equal x ranges`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "~1.2.3, 1.2.3, true",
        "~1.2.3, 1.2.9, true",
        "~1.2.3, 1.3.0, false",
        "~1.2.3, 1.2.2, false",
        "~>1.2.3, 1.2.5, true",
        "~>1.2.3, 1.3.0, false",
        "~1.2, 1.2.0, true",
        "~1.2, 1.2.9, true",
        "~1.2, 1.3.0, false",
        "~1, 1.0.0, true",
        "~1, 1.9.9, true",
        "~1, 2.0.0, false",
        "~0.2.3, 0.2.9, true",
        "~0.2.3, 0.3.0, false",
        "~1.2.3-beta.2, 1.2.3-beta.2, true",
        "~1.2.3-beta.2, 1.2.3-beta.4, true",
        "~1.2.3-beta.2, 1.2.3-beta.1, false",
        "~1.2.3-beta.2, 1.2.4, true",
        "~1.2.3-beta.2, 1.3.0, false",
        "~*, 5.0.0, true",
        "~1.x, 1.5.0, true",
        "~1.x, 2.0.0, false",
        "~1.2.x, 1.2.5, true",
        "~1.2.x, 1.3.0, false",
    )
    fun `tilde ranges`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "^1.2.3, 1.2.3, true",
        "^1.2.3, 1.9.9, true",
        "^1.2.3, 2.0.0, false",
        "^1.2.3, 1.2.2, false",
        "^0.2.3, 0.2.3, true",
        "^0.2.3, 0.2.9, true",
        "^0.2.3, 0.3.0, false",
        "^0.0.3, 0.0.3, true",
        "^0.0.3, 0.0.4, false",
        "^0.0.3, 0.0.2, false",
        "^0.0.0, 0.0.0, true",
        "^0.0.0, 0.0.1, false",
        "^0.0.0, 0.0.1-alpha, false",
        "^1.2.3-beta.2, 1.2.3-beta.2, true",
        "^1.2.3-beta.2, 1.2.3-beta.4, true",
        "^1.2.3-beta.2, 1.2.3, true",
        "^1.2.3-beta.2, 1.2.3-beta.1, false",
        "^1.2.3-beta.2, 2.0.0, false",
        "^1.2.x, 1.2.0, true",
        "^1.2.x, 1.9.0, true",
        "^1.2.x, 2.0.0, false",
        "^1.2.x, 1.1.9, false",
        "^0.0.x, 0.0.5, true",
        "^0.0.x, 0.1.0, false",
        "^0.0.x, 1.0.0, false",
        "^0.2.x, 0.2.5, true",
        "^0.2.x, 0.3.0, false",
        "^1.x, 1.5.0, true",
        "^1.x, 2.0.0, false",
        "^1.x, 0.9.0, false",
        "^0.x, 0.9.0, true",
        "^0.x, 1.0.0, false",
        "^1, 1.5.0, true",
        "^1, 2.0.0, false",
        "^0, 0.5.0, true",
        "^0, 1.0.0, false",
    )
    fun `caret ranges`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "'>=1.0.0 !=1.5.0', 1.4.0, true",
        "'>=1.0.0 !=1.5.0', 1.5.0, false",
        "'>=1.0.0 !=1.5.0', 1.6.0, true",
        "'>=1.0.0 !=1.5.0', 0.9.0, false",
        "'!=1.5.0 >=1.0.0', 1.5.0, false",
        "'!=1.5.0 >=1.0.0', 2.0.0, true",
        "'<2.0.0 !=1.5.0', 1.5.0, false",
        "'<2.0.0 !=1.5.0', 1.4.0, true",
        "'<2.0.0 !=1.5.0', 2.0.0, false",
        "'>=1.0.0 <2.0.0 !=1.5.0', 1.5.0, false",
        "'>=1.0.0 <2.0.0 !=1.5.0', 1.4.9, true",
        "'>=1.0.0 <2.0.0 !=1.5.0', 1.5.1, true",
        "'>=1.0.0 <2.0.0 !=1.5.0', 2.0.0, false",
        "'>=1.0.0 <2.0.0 !=1.5.0', 0.5.0, false",
        "'>=1.0.0 <2.0.0 !=1.5.0 !=1.6.0', 1.5.0, false",
        "'>=1.0.0 <2.0.0 !=1.5.0 !=1.6.0', 1.6.0, false",
        "'>=1.0.0 <2.0.0 !=1.5.0 !=1.6.0', 1.7.0, true",
        "'>=1.0.0 <2.0.0 !=1.5.0 !=1.6.0', 1.4.0, true",
        "'>=1.0.0 !=1.0.0', 1.0.0, false",
        "'>=1.0.0 !=1.0.0', 1.0.1, true",
        "'>1.0.0 !=1.0.0', 1.0.0, false",
    )
    fun `not equal combined with other conditions`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        "'1.2.3 - 2.0.0 || >=3.0.0', 1.5.0, true",
        "'1.2.3 - 2.0.0 || >=3.0.0', 2.5.0, false",
        "'1.2.3 - 2.0.0 || >=3.0.0', 3.0.0, true",
        "'^1.0.0 || ^3.0.0', 1.5.0, true",
        "'^1.0.0 || ^3.0.0', 2.5.0, false",
        "'^1.0.0 || ^3.0.0', 3.5.0, true",
        "'~1.2.0 || ~1.4.0', 1.3.0, false",
        "'~1.2.0 || ~1.4.0', 1.4.2, true",
    )
    fun `mixed syntaxes`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @CsvSource(
        ">=1.2.3-alpha, 1.2.3-alpha, true",
        ">=1.2.3-alpha, 1.2.3-beta, true",
        ">=1.2.3-alpha, 1.2.3-alpha.1, true",
        ">=1.2.3-alpha, 1.2.3, true",
        ">=1.2.3-beta, 1.2.3-alpha, false",
        "<1.2.3-beta, 1.2.3-alpha, true",
        "<1.2.3-beta, 1.2.3-beta, false",
        "<1.2.3-beta, 1.2.3, false",
        ">1.2.3-alpha.1, 1.2.3-alpha.2, true",
        ">1.2.3-alpha.1, 1.2.3-alpha.1, false",
        ">1.2.3-alpha.1, 1.2.3-alpha, false",
        "<1.2.3, 1.2.3-rc.1, true",
        ">=1.2.3+meta, 1.2.3, true",
    )
    fun `pre-release comparisons`(constraint: String, version: String, expected: Boolean) {
        assertEquals(expected, sat(constraint, version))
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "invalid",
            "abc",
            ">=abc",
            "1.2.3.4",
            "1.2.3 &&",
            "<>1.0.0",
            "==1.0.0",
            "!1.0.0",
            ">=1.0.0 foo",
            "~~1.0.0",
            "1.2.3 -",
            "1.0.0 - ",
            ">=1.0.0 <0.5.0",
            ">2.0.0 <1.0.0",
            "@1.0.0",
            "01.2.3",
            "1.02.3",
            "1.2.3-",
            "1.2.3+",
            "||||",
        ],
    )
    fun `invalid constraints throw`(constraint: String) {
        assertThrows<ConstraintFormatException> { Constraint.parse(constraint) }
    }

    @Test
    fun `only separators is rejected`() {
        val ex = assertThrows<ConstraintFormatException> { Constraint.parse("|") }
        assertTrue(ex.message!!.startsWith("Invalid constraint"))
    }

    @Test
    fun `invalid segment message names the segment`() {
        val ex = assertThrows<ConstraintFormatException> { Constraint.parse(">=1.0.0 || abc") }
        assertEquals("Invalid constraint:  abc", ex.message)
    }

    @Test
    fun `invalid range message mentions invalid range`() {
        val ex = assertThrows<ConstraintFormatException> { Constraint.parse(">=2.0.0 <1.0.0") }
        assertEquals("Condition produces an invalid range: >=2.0.0 <1.0.0", ex.message)
    }

    @Test
    fun `exclusive bounds on the same version collapse to not equal`() {
        assertEquals("!=1.0.0", Constraint.parse(">1.0.0 <1.0.0").toString())
        assertFalse(sat(">1.0.0 <1.0.0", "1.0.0"))
        assertTrue(sat(">1.0.0 <1.0.0", "1.1.0"))
        assertTrue(sat(">=1.0.0 <=1.0.0", "1.0.0"))
        assertEquals("=1.0.0", Constraint.parse(">=1.0.0 <=1.0.0").toString())
    }

    @Test
    fun `toConstraintOrNull returns null for invalid input and constraint for valid`() {
        assertNull("nonsense".toConstraintOrNull())
        assertNull(">=2.0.0 <1.0.0".toConstraintOrNull())
        assertEquals(Constraint.parse("^1.0.0"), "^1.0.0".toConstraintOrNull())
    }

    @Test
    fun `leading and trailing whitespace is ignored`() {
        assertTrue(sat("   >=1.0.0   ", "1.0.0"))
        assertFalse(sat("   >=1.0.0   ", "0.9.0"))
    }

    @Test
    fun `isSatisfiedBy handles version with build metadata`() {
        assertTrue(Constraint.parse("=1.0.0").isSatisfiedBy(Version.parse("1.0.0+abc")))
        assertTrue(Constraint.parse(">=1.0.0").isSatisfiedBy(Version.parse("1.0.0+abc")))
        assertFalse(Constraint.parse(">1.0.0").isSatisfiedBy(Version.parse("1.0.0+abc")))
    }
}
