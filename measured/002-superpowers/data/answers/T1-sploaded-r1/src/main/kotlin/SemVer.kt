import java.math.BigInteger

/**
 * Compares two Semantic Versioning 2.0.0 version strings by precedence (spec section 11).
 * Build metadata is validated but ignored. Throws [IllegalArgumentException] if either
 * string is not a valid SemVer 2.0.0 version.
 */
fun compareVersions(a: String, b: String): Int {
    val va = parseSemVer(a)
    val vb = parseSemVer(b)
    for (i in 0..2) {
        val c = va.core[i].compareTo(vb.core[i])
        if (c != 0) return c
    }
    // A version without pre-release has higher precedence than one with.
    if (va.pre.isEmpty() && vb.pre.isEmpty()) return 0
    if (va.pre.isEmpty()) return 1
    if (vb.pre.isEmpty()) return -1
    for (i in 0 until minOf(va.pre.size, vb.pre.size)) {
        val c = comparePreIdentifier(va.pre[i], vb.pre[i])
        if (c != 0) return c
    }
    return va.pre.size.compareTo(vb.pre.size)
}

private class SemVer(val core: List<BigInteger>, val pre: List<String>)

private fun comparePreIdentifier(x: String, y: String): Int {
    val xn = x.all { it in '0'..'9' }
    val yn = y.all { it in '0'..'9' }
    return when {
        xn && yn -> BigInteger(x).compareTo(BigInteger(y))
        xn -> -1 // numeric identifiers have lower precedence than alphanumeric
        yn -> 1
        else -> x.compareTo(y) // ASCII order; identifiers are ASCII-only after validation
    }
}

private fun parseSemVer(input: String): SemVer {
    fun bad(why: String): Nothing = throw IllegalArgumentException("Invalid SemVer 2.0.0 version \"$input\": $why")

    val plus = input.indexOf('+')
    val build = if (plus >= 0) input.substring(plus + 1) else null
    val rest = if (plus >= 0) input.substring(0, plus) else input
    val dash = rest.indexOf('-')
    val pre = if (dash >= 0) rest.substring(dash + 1) else null
    val coreStr = if (dash >= 0) rest.substring(0, dash) else rest

    val parts = coreStr.split('.')
    if (parts.size != 3) bad("expected MAJOR.MINOR.PATCH")
    val core = parts.map { p ->
        if (p.isEmpty() || !p.all { it in '0'..'9' }) bad("core part \"$p\" is not a number")
        if (p.length > 1 && p[0] == '0') bad("core part \"$p\" has a leading zero")
        BigInteger(p)
    }

    val preIds = if (pre != null) {
        pre.split('.').onEach { id ->
            if (id.isEmpty() || !id.all { it in '0'..'9' || it in 'a'..'z' || it in 'A'..'Z' || it == '-' }) {
                bad("invalid pre-release identifier \"$id\"")
            }
            if (id.all { it in '0'..'9' } && id.length > 1 && id[0] == '0') bad("numeric pre-release identifier \"$id\" has a leading zero")
        }
    } else emptyList()

    if (build != null) {
        build.split('.').forEach { id ->
            if (id.isEmpty() || !id.all { it in '0'..'9' || it in 'a'..'z' || it in 'A'..'Z' || it == '-' }) {
                bad("invalid build metadata identifier \"$id\"")
            }
        }
    }
    return SemVer(core, preIds)
}
