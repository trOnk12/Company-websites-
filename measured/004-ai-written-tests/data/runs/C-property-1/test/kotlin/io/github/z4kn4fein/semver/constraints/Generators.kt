package io.github.z4kn4fein.semver.constraints

import io.github.z4kn4fein.semver.Version
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.map

/** Stable versions with small components so that neighbours collide often. */
internal val stableVersion: Arb<Version> =
    Arb.bind(Arb.int(0..12), Arb.int(0..12), Arb.int(0..12)) { major, minor, patch ->
        Version(major, minor, patch)
    }

/** Versions that may carry a pre-release tag. */
internal val anyVersion: Arb<Version> =
    Arb.bind(
        Arb.int(0..12),
        Arb.int(0..12),
        Arb.int(0..12),
        Arb.element(null, "alpha", "beta", "rc.1", "0", "1"),
    ) { major, minor, patch, pre ->
        Version(major, minor, patch, pre)
    }

internal val lowerOps: Arb<LowerBoundOp> = Arb.element(LowerBoundOp.entries)
internal val upperOps: Arb<UpperBoundOp> = Arb.element(UpperBoundOp.entries)
internal val equalityOps: Arb<EqualityOp> = Arb.element(EqualityOp.entries)

internal val wildcardTokens: Arb<String> = Arb.element("*", "x", "X")

internal val smallInt: Arb<Int> = Arb.int(0..12)

internal fun Arb<Version>.pairs() = Arb.bind(this, this) { a, b -> a to b }.map { it }
