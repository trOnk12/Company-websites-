package io.github.z4kn4fein.semver

import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map

private const val ALNUM_HYPHEN = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ-"
private const val LETTERS_HYPHEN = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ-"

val numberArb: Arb<Int> = Arb.int(0..5000)

/** A valid pre-release part: either a numeric one without leading zero, or one that has a letter/hyphen. */
val preReleasePartArb: Arb<String> =
    arbitrary { rs ->
        if (rs.random.nextBoolean()) {
            rs.random.nextInt(0, 1000).toString()
        } else {
            val len = rs.random.nextInt(1, 8)
            val sb = StringBuilder()
            sb.append(LETTERS_HYPHEN[rs.random.nextInt(LETTERS_HYPHEN.length)])
            repeat(len - 1) { sb.append(ALNUM_HYPHEN[rs.random.nextInt(ALNUM_HYPHEN.length)]) }
            sb.toString()
        }
    }

val preReleaseArb: Arb<String> = Arb.list(preReleasePartArb, 1..4).map { it.joinToString(".") }

val buildPartArb: Arb<String> =
    arbitrary { rs ->
        val len = rs.random.nextInt(1, 8)
        buildString { repeat(len) { append(ALNUM_HYPHEN[rs.random.nextInt(ALNUM_HYPHEN.length)]) } }
    }

val buildArb: Arb<String> = Arb.list(buildPartArb, 1..3).map { it.joinToString(".") }

val versionArb: Arb<Version> =
    arbitrary { rs ->
        val pre = if (rs.random.nextBoolean()) preReleaseArb.sample(rs).value else null
        val build = if (rs.random.nextBoolean()) buildArb.sample(rs).value else null
        Version(numberArb.sample(rs).value, numberArb.sample(rs).value, numberArb.sample(rs).value, pre, build)
    }

val stableVersionArb: Arb<Version> =
    arbitrary { rs ->
        Version(numberArb.sample(rs).value, numberArb.sample(rs).value, numberArb.sample(rs).value)
    }
