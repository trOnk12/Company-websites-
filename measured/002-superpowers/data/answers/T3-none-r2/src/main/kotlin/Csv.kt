/**
 * Parses one line of a CSV file into its fields.
 *
 * - Fields are separated by commas.
 * - A field may be enclosed in double quotes. Inside a quoted field, a comma is part of
 *   the field, and two double quotes ("") stand for one double quote character.
 * - A double quote inside a field that does not start with a quote is an ordinary character:
 *   a"b is the field a"b.
 * - Empty fields are kept: "a,,b" gives [a, , b], "a," gives [a, ], and an empty line gives one
 *   empty field.
 * - A quoted field that is never closed, or a closing quote followed by anything other than a
 *   comma or the end of the line (for example "a"b), throws IllegalArgumentException.
 */
fun parseCsvLine(line: String): List<String> {
    val fields = mutableListOf<String>()
    var i = 0
    while (true) {
        val current = StringBuilder()
        if (i < line.length && line[i] == '"') {
            i++
            var closed = false
            while (i < line.length) {
                val c = line[i]
                if (c == '"') {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i += 2
                    } else {
                        i++
                        closed = true
                        break
                    }
                } else {
                    current.append(c)
                    i++
                }
            }
            require(closed) { "Unterminated quoted field: $line" }
            require(i == line.length || line[i] == ',') { "Unexpected character after closing quote: $line" }
        } else {
            while (i < line.length && line[i] != ',') {
                current.append(line[i])
                i++
            }
        }
        fields.add(current.toString())
        if (i >= line.length) break
        i++ // skip the comma; a trailing comma yields a final empty field
    }
    return fields
}
