import java.math.BigInteger

private val SEMVER = Regex(
    "(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)" +
        "(?:-((?:0|[1-9][0-9]*|[0-9]*[A-Za-z-][0-9A-Za-z-]*)(?:\\.(?:0|[1-9][0-9]*|[0-9]*[A-Za-z-][0-9A-Za-z-]*))*))?" +
        "(?:\\+([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?"
)

private class SemVer(val core: List<BigInteger>, val pre: List<String>)

private fun parse(s: String): SemVer {
    val m = SEMVER.matchEntire(s) ?: throw IllegalArgumentException("Invalid SemVer 2.0.0 version: \"$s\"")
    val core = (1..3).map { BigInteger(m.groupValues[it]) }
    val pre = m.groups[4]?.value?.split('.') ?: emptyList()
    return SemVer(core, pre)
}

private fun isNumeric(id: String) = id.all { it in '0'..'9' }

/** Compares two SemVer 2.0.0 versions by precedence (spec section 11); build metadata is ignored. */
fun compareVersions(a: String, b: String): Int {
    val x = parse(a)
    val y = parse(b)
    for (i in 0..2) {
        val c = x.core[i].compareTo(y.core[i])
        if (c != 0) return c
    }
    if (x.pre.isEmpty() && y.pre.isEmpty()) return 0
    if (x.pre.isEmpty()) return 1
    if (y.pre.isEmpty()) return -1
    for (i in 0 until minOf(x.pre.size, y.pre.size)) {
        val p = x.pre[i]
        val q = y.pre[i]
        val pn = isNumeric(p)
        val qn = isNumeric(q)
        val c = when {
            pn && qn -> BigInteger(p).compareTo(BigInteger(q))
            pn -> -1
            qn -> 1
            else -> p.compareTo(q) // ASCII order
        }
        if (c != 0) return if (c < 0) -1 else 1
    }
    return x.pre.size.compareTo(y.pre.size)
}
