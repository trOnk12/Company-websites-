package io.github.z4kn4fein.semver

import io.github.z4kn4fein.semver.constraints.toConstraint
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SatisfiesExtensionTest {
    private val v = "1.5.0".toVersion()

    @Test
    fun satisfies() {
        assertTrue(v satisfies ">=1.0.0".toConstraint())
        assertFalse(v satisfies "<1.0.0".toConstraint())
    }

    @Test
    fun satisfiesAll() {
        assertTrue(v satisfiesAll listOf(">=1.0.0".toConstraint(), "<2.0.0".toConstraint()))
        assertFalse(v satisfiesAll listOf(">=1.0.0".toConstraint(), "<1.2.0".toConstraint()))
        assertTrue(v satisfiesAll emptyList())
    }

    @Test
    fun satisfiesAny() {
        assertTrue(v satisfiesAny listOf("<1.0.0".toConstraint(), "~1.5.0".toConstraint()))
        assertFalse(v satisfiesAny listOf("<1.0.0".toConstraint(), ">2.0.0".toConstraint()))
        assertFalse(v satisfiesAny emptyList())
    }
}
