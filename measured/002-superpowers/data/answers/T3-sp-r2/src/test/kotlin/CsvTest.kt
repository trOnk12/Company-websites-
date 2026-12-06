import kotlin.test.*

class CsvTest {
    @Test fun simpleFields() = assertEquals(listOf("a", "b", "c"), parseCsvLine("a,b,c"))
    @Test fun quotedComma() = assertEquals(listOf("Smith, John", "42"), parseCsvLine("\"Smith, John\",42"))
    @Test fun emptyMiddleField() = assertEquals(listOf("a", "", "b"), parseCsvLine("a,,b"))
    @Test fun escapedQuote() = assertEquals(listOf("He said \"hi\"", "x"), parseCsvLine("\"He said \"\"hi\"\"\",x"))
    @Test fun onlyEscapedQuote() = assertEquals(listOf("\""), parseCsvLine("\"\"\"\""))
    @Test fun emptyQuotedField() = assertEquals(listOf("", "b"), parseCsvLine("\"\",b"))
    @Test fun trailingEmptyField() = assertEquals(listOf("a", ""), parseCsvLine("a,"))
    @Test fun emptyLine() = assertEquals(listOf(""), parseCsvLine(""))
    @Test fun quoteInsideUnquotedField() = assertEquals(listOf("a\"b", "c"), parseCsvLine("a\"b,c"))
    @Test fun unclosedQuote() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"abc") } }
    @Test fun textAfterClosingQuote() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"a\"b") } }
}
