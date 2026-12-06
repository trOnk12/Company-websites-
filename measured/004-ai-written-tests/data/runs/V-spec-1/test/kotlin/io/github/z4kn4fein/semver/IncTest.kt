package io.github.z4kn4fein.semver

import kotlin.test.Test
import kotlin.test.assertEquals

class IncTest {
    @Test
    fun `has the four documented values in order`() {
        assertEquals(listOf("MAJOR", "MINOR", "PATCH", "PRE_RELEASE"), Inc.values().map { it.name })
    }

    @Test
    fun `valueOf resolves names`() {
        assertEquals(Inc.MAJOR, Inc.valueOf("MAJOR"))
        assertEquals(Inc.PRE_RELEASE, Inc.valueOf("PRE_RELEASE"))
    }
}
