private class SemVer(val core: List<String>, val pre: List<String>)

private fun isDigits(s: String) = s.isNotEmpty() && s.all { it in '0'..'9' }
private fun isNumeric(s: String) = isDigits(s) && (s == "0" || s[0] != '0')
private fun isIdentChar(c: Char) = c in '0'..'9' || c in 'a'..'z' || c in 'A'..'Z' || c == '-'

private fun parse(v: String): SemVer {
    fun fail(): Nothing = throw IllegalArgumentException("Invalid SemVer 2.0.0 version: \"$v\"")
    val plus = v.indexOf('+')
    val withoutBuild = if (plus >= 0) v.substring(0, plus) else v
    if (plus >= 0) {
        val build = v.substring(plus + 1).split('.')
        if (build.any { it.isEmpty() || !it.all(::isIdentChar) }) fail()
    }
    val dash = withoutBuild.indexOf('-')
    val coreStr = if (dash >= 0) withoutBuild.substring(0, dash) else withoutBuild
    val core = coreStr.split('.')
    if (core.size != 3 || core.any { !isNumeric(it) }) fail()
    val pre = if (dash >= 0) withoutBuild.substring(dash + 1).split('.') else emptyList()
    if (dash >= 0) {
        for (id in pre) {
            if (id.isEmpty() || !id.all(::isIdentChar)) fail()
            if (isDigits(id) && !isNumeric(id)) fail() // numeric identifiers must not have leading zeros
        }
    }
    return SemVer(core, pre)
}

// Compare non-negative integers of arbitrary size without overflow.
private fun compareNumeric(a: String, b: String): Int =
    if (a.length != b.length) a.length.compareTo(b.length) else a.compareTo(b)

fun compareVersions(a: String, b: String): Int {
    val x = parse(a)
    val y = parse(b)
    for (i in 0 until 3) {
        val c = compareNumeric(x.core[i], y.core[i])
        if (c != 0) return c
    }
    if (x.pre.isEmpty() || y.pre.isEmpty()) {
        return when {
            x.pre.isEmpty() && y.pre.isEmpty() -> 0
            x.pre.isEmpty() -> 1
            else -> -1
        }
    }
    for (i in 0 until minOf(x.pre.size, y.pre.size)) {
        val p = x.pre[i]
        val q = y.pre[i]
        val pn = isDigits(p)
        val qn = isDigits(q)
        val c = when {
            pn && qn -> compareNumeric(p, q)
            pn -> -1
            qn -> 1
            else -> p.compareTo(q) // ASCII order
        }
        if (c != 0) return if (c < 0) -1 else 1
    }
    return x.pre.size.compareTo(y.pre.size).let { if (it < 0) -1 else if (it > 0) 1 else 0 }
}
