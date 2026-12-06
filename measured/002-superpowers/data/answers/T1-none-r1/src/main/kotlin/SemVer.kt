private val NUM = "(?:0|[1-9][0-9]*)"
private val PRE_ID = "(?:0|[1-9][0-9]*|[0-9]*[a-zA-Z-][0-9a-zA-Z-]*)"
private val BUILD_ID = "[0-9a-zA-Z-]+"
private val SEMVER_REGEX = Regex(
    "($NUM)\\.($NUM)\\.($NUM)(?:-($PRE_ID(?:\\.$PRE_ID)*))?(?:\\+($BUILD_ID(?:\\.$BUILD_ID)*))?"
)

private class ParsedVersion(val core: List<String>, val preRelease: List<String>)

private fun parseVersion(s: String): ParsedVersion {
    // matchEntire requires the whole string to match (no trailing newline allowed).
    val m = SEMVER_REGEX.matchEntire(s)
        ?: throw IllegalArgumentException("Not a valid SemVer 2.0.0 version: \"$s\"")
    val g = m.groupValues
    return ParsedVersion(
        listOf(g[1], g[2], g[3]),
        if (g[4].isEmpty()) emptyList() else g[4].split('.')
    )
}

private fun isNumeric(s: String) = s.all { it in '0'..'9' }

/** Compares digit-only strings without leading zeros, of any length. */
private fun compareNumeric(a: String, b: String): Int =
    if (a.length != b.length) a.length.compareTo(b.length) else a.compareTo(b)

/**
 * Compares two SemVer 2.0.0 versions by precedence (spec section 11).
 * Build metadata is ignored. Throws IllegalArgumentException for invalid input.
 */
fun compareVersions(a: String, b: String): Int {
    val va = parseVersion(a)
    val vb = parseVersion(b)

    for (i in 0 until 3) {
        val c = compareNumeric(va.core[i], vb.core[i])
        if (c != 0) return Integer.signum(c)
    }

    val pa = va.preRelease
    val pb = vb.preRelease
    if (pa.isEmpty() && pb.isEmpty()) return 0
    if (pa.isEmpty()) return 1   // a normal version outranks a pre-release
    if (pb.isEmpty()) return -1

    for (i in 0 until minOf(pa.size, pb.size)) {
        val x = pa[i]
        val y = pb[i]
        val xn = isNumeric(x)
        val yn = isNumeric(y)
        val c = when {
            xn && yn -> compareNumeric(x, y)
            xn -> -1           // numeric identifiers rank lower than alphanumeric
            yn -> 1
            else -> x.compareTo(y) // ASCII order
        }
        if (c != 0) return Integer.signum(c)
    }
    return Integer.signum(pa.size.compareTo(pb.size))
}
