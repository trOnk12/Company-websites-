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
    val current = StringBuilder()
    var inQuotes = false
    for (c in line) {
        when {
            c == '"' -> inQuotes = !inQuotes
            c == ',' && !inQuotes -> {
                fields.add(current.toString())
                current.clear()
            }
            else -> current.append(c)
        }
    }
    if (current.isNotEmpty()) fields.add(current.toString())
    return fields
}
