private const val NUMERIC = "0|[1-9][0-9]*"
private const val PRERELEASE_ID = "(?:$NUMERIC|[0-9]*[A-Za-z-][0-9A-Za-z-]*)"
private const val BUILD_ID = "[0-9A-Za-z-]+"

// Official SemVer 2.0.0 grammar, with ASCII-only character classes.
private val SEMVER_REGEX = Regex(
    "($NUMERIC)\\.($NUMERIC)\\.($NUMERIC)" +
        "(?:-($PRERELEASE_ID(?:\\.$PRERELEASE_ID)*))?" +
        "(?:\\+($BUILD_ID(?:\\.$BUILD_ID)*))?",
)

private class SemVer(val core: List<String>, val preRelease: List<String>)

private fun parseSemVer(version: String): SemVer {
    val m = SEMVER_REGEX.matchEntire(version)
        ?: throw IllegalArgumentException("Not a valid SemVer 2.0.0 version: \"$version\"")
    val g = m.groupValues
    return SemVer(listOf(g[1], g[2], g[3]), if (g[4].isEmpty()) emptyList() else g[4].split('.'))
}

private fun isNumeric(id: String) = id.all { it in '0'..'9' }

// Compares non-negative integers given as digit strings without leading zeros (arbitrary size).
private fun compareNumeric(a: String, b: String): Int =
    if (a.length != b.length) a.length.compareTo(b.length) else a.compareTo(b)

/**
 * Compares two versions by SemVer 2.0.0 precedence (spec section 11).
 * Build metadata is ignored. Throws [IllegalArgumentException] if either string is not valid SemVer 2.0.0.
 */
fun compareVersions(a: String, b: String): Int {
    val va = parseSemVer(a)
    val vb = parseSemVer(b)

    for (i in 0 until 3) {
        val c = compareNumeric(va.core[i], vb.core[i])
        if (c != 0) return c
    }

    val pa = va.preRelease
    val pb = vb.preRelease
    // A version without pre-release has higher precedence than one with.
    if (pa.isEmpty() || pb.isEmpty()) return pb.size.coerceAtMost(1) - pa.size.coerceAtMost(1)

    for (i in 0 until minOf(pa.size, pb.size)) {
        val x = pa[i]
        val y = pb[i]
        val xNum = isNumeric(x)
        val yNum = isNumeric(y)
        val c = when {
            xNum && yNum -> compareNumeric(x, y)
            xNum -> -1 // numeric identifiers are lower than alphanumeric ones
            yNum -> 1
            else -> x.compareTo(y) // ASCII order
        }
        if (c != 0) return c
    }
    return pa.size.compareTo(pb.size)
}
