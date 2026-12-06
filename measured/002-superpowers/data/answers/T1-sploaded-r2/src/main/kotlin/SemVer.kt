private const val NUM = "0|[1-9][0-9]*"
private const val PRE_ID = "0|[1-9][0-9]*|[0-9]*[a-zA-Z-][0-9a-zA-Z-]*"

// Official regex from https://semver.org, with ASCII-only digit classes.
private val SEMVER = Regex(
    "($NUM)\\.($NUM)\\.($NUM)" +
        "(?:-((?:$PRE_ID)(?:\\.(?:$PRE_ID))*))?" +
        "(?:\\+[0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*)?"
)

private class ParsedVersion(val core: List<String>, val preRelease: List<String>)

private fun parse(version: String): ParsedVersion {
    val m = SEMVER.matchEntire(version)
        ?: throw IllegalArgumentException("Not a valid SemVer 2.0.0 version: '$version'")
    val g = m.groupValues
    return ParsedVersion(listOf(g[1], g[2], g[3]), if (g[4].isEmpty()) emptyList() else g[4].split('.'))
}

private fun isNumeric(id: String) = id.all { it in '0'..'9' }

// Numeric strings have no leading zeros here, so length then lexical order equals numeric order (any size).
private fun compareNumeric(a: String, b: String): Int =
    if (a.length != b.length) a.length.compareTo(b.length) else a.compareTo(b)

private fun comparePreReleaseId(a: String, b: String): Int {
    val an = isNumeric(a)
    val bn = isNumeric(b)
    return when {
        an && bn -> compareNumeric(a, b)
        an -> -1
        bn -> 1
        else -> a.compareTo(b) // ASCII order; all characters are ASCII
    }
}

fun compareVersions(a: String, b: String): Int {
    val pa = parse(a)
    val pb = parse(b)

    for (i in 0 until 3) {
        val c = compareNumeric(pa.core[i], pb.core[i])
        if (c != 0) return c.coerceIn(-1, 1)
    }

    if (pa.preRelease.isEmpty() || pb.preRelease.isEmpty()) {
        return when {
            pa.preRelease.isEmpty() && pb.preRelease.isEmpty() -> 0
            pa.preRelease.isEmpty() -> 1
            else -> -1
        }
    }

    val n = minOf(pa.preRelease.size, pb.preRelease.size)
    for (i in 0 until n) {
        val c = comparePreReleaseId(pa.preRelease[i], pb.preRelease[i])
        if (c != 0) return c.coerceIn(-1, 1)
    }
    return pa.preRelease.size.compareTo(pb.preRelease.size).coerceIn(-1, 1)
}
