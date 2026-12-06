package io.github.z4kn4fein.semver

import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull
import io.kotest.property.arbitrary.element

internal val numberArb: Arb<Int> = Arb.int(0..1000)

private val alphaChars = ('a'..'z') + ('A'..'Z') + '-'
private val alnumChars = alphaChars + ('0'..'9')

internal val alphaIdentArb: Arb<String> =
    arbitrary { rs ->
        val len = rs.random.nextInt(1, 8)
        val first = alphaChars.random(rs.random)
        first + String(CharArray(len - 1) { alnumChars.random(rs.random) })
    }

internal val numericIdentArb: Arb<String> = Arb.int(0..5000).map { it.toString() }

internal val identArb: Arb<String> =
    arbitrary { rs -> if (rs.random.nextBoolean()) numericIdentArb.sample(rs).value else alphaIdentArb.sample(rs).value }

internal val preReleaseArb: Arb<String> =
    Arb.list(identArb, 1..4).map { it.joinToString(".") }

internal val buildArb: Arb<String> =
    Arb.list(
        arbitrary { rs ->
            val len = rs.random.nextInt(1, 6)
            String(CharArray(len) { alnumChars.random(rs.random) })
        },
        1..3,
    ).map { it.joinToString(".") }

internal val versionArb: Arb<Version> =
    arbitrary { rs ->
        Version(
            numberArb.sample(rs).value,
            numberArb.sample(rs).value,
            numberArb.sample(rs).value,
            preReleaseArb.orNull(0.5).sample(rs).value,
            buildArb.orNull(0.5).sample(rs).value,
        )
    }

internal val incArb: Arb<Inc> = Arb.element(Inc.entries)
