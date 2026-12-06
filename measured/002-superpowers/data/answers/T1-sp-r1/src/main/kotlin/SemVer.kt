private const val NUM = "0|[1-9][0-9]*"
private const val PRE_ID = "(?:$NUM|[0-9]*[A-Za-z-][0-9A-Za-z-]*)"
private const val BUILD_ID = "[0-9A-Za-z-]+"
private val SEMVER = Regex(
    "($NUM)\\.($NUM)\\.($NUM)(?:-($PRE_ID(?:\\.$PRE_ID)*))?(?:\\+($BUILD_ID(?:\\.$BUILD_ID)*))?"
)

private class ParsedVersion(val core: List<String>, val preRelease: List<String>)

private fun parseVersion(s: String): ParsedVersion {
    val m = SEMVER.matchEntire(s) ?: throw IllegalArgumentException("Invalid SemVer 2.0.0 version: \"$s\"")
    val g = m.groupValues
    return ParsedVersion(listOf(g[1], g[2], g[3]), if (g[4].isEmpty()) emptyList() else g[4].split('.'))
}

// Numeric identifiers have no leading zeros, so longer means bigger; this avoids overflow on huge numbers.
private fun compareNumeric(x: String, y: String): Int =
    if (x.length != y.length) x.length.compareTo(y.length) else x.compareTo(y)

private fun isNumeric(id: String) = id.all { it in '0'..'9' }

private fun comparePreReleaseId(x: String, y: String): Int {
    val xn = isNumeric(x)
    val yn = isNumeric(y)
    return when {
        xn && yn -> compareNumeric(x, y)
        xn -> -1
        yn -> 1
        else -> x.compareTo(y) // ASCII order
    }
}

/**
 * Compares two versions by SemVer 2.0.0 precedence (section 11). Build metadata is ignored.
 * Throws [IllegalArgumentException] if either string is not a valid SemVer 2.0.0 version.
 */
fun compareVersions(a: String, b: String): Int {
    val va = parseVersion(a)
    val vb = parseVersion(b)
    for (i in 0..2) {
        val c = compareNumeric(va.core[i], vb.core[i])
        if (c != 0) return c
    }
    val pa = va.preRelease
    val pb = vb.preRelease
    if (pa.isEmpty() || pb.isEmpty()) return pa.isEmpty().compareTo(pb.isEmpty()) // release > pre-release
    for (i in 0 until minOf(pa.size, pb.size)) {
        val c = comparePreReleaseId(pa[i], pb[i])
        if (c != 0) return c
    }
    return pa.size.compareTo(pb.size)
}
