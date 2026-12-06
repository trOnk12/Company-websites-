private const val NUM = "0|[1-9][0-9]*"
private const val PRE_ID = "(?:$NUM|[0-9]*[a-zA-Z-][0-9a-zA-Z-]*)"
private val SEMVER = Regex(
    "($NUM)\\.($NUM)\\.($NUM)" +
        "(?:-($PRE_ID(?:\\.$PRE_ID)*))?" +
        "(?:\\+[0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*)?"
)

private class Parsed(val core: List<String>, val pre: List<String>)

private fun parse(v: String): Parsed {
    val m = SEMVER.matchEntire(v) ?: throw IllegalArgumentException("Invalid SemVer 2.0.0 version: \"$v\"")
    return Parsed(
        listOf(m.groupValues[1], m.groupValues[2], m.groupValues[3]),
        m.groups[4]?.value?.split('.') ?: emptyList(),
    )
}

// Compares non-negative decimal strings without leading zeros, of any length.
private fun compareNumeric(x: String, y: String): Int =
    if (x.length != y.length) x.length.compareTo(y.length) else x.compareTo(y)

private fun isNumeric(s: String) = s.all { it in '0'..'9' }

/**
 * Compares two versions by SemVer 2.0.0 precedence (section 11).
 * Build metadata is ignored. Throws IllegalArgumentException if either is invalid.
 */
fun compareVersions(a: String, b: String): Int {
    val pa = parse(a)
    val pb = parse(b)
    for (i in 0..2) {
        val c = compareNumeric(pa.core[i], pb.core[i])
        if (c != 0) return Integer.signum(c)
    }
    if (pa.pre.isEmpty() && pb.pre.isEmpty()) return 0
    if (pa.pre.isEmpty()) return 1
    if (pb.pre.isEmpty()) return -1
    for (i in 0 until minOf(pa.pre.size, pb.pre.size)) {
        val x = pa.pre[i]
        val y = pb.pre[i]
        val xn = isNumeric(x)
        val yn = isNumeric(y)
        val c = when {
            xn && yn -> compareNumeric(x, y)
            xn -> -1
            yn -> 1
            else -> x.compareTo(y)
        }
        if (c != 0) return Integer.signum(c)
    }
    return Integer.signum(pa.pre.size.compareTo(pb.pre.size))
}
