import kotlin.test.*

class CsvTest {
    @Test fun simpleFields() = assertEquals(listOf("a", "b", "c"), parseCsvLine("a,b,c"))
    @Test fun quotedComma() = assertEquals(listOf("Smith, John", "42"), parseCsvLine("\"Smith, John\",42"))
    @Test fun emptyMiddleField() = assertEquals(listOf("a", "", "b"), parseCsvLine("a,,b"))
    @Test fun escapedQuotes() = assertEquals(listOf("He said \"hi\"", "x"), parseCsvLine("\"He said \"\"hi\"\"\",x"))
    @Test fun quoteOnlyEscaped() = assertEquals(listOf("\""), parseCsvLine("\"\"\"\""))
    @Test fun quoteInUnquotedField() = assertEquals(listOf("a\"b", "c"), parseCsvLine("a\"b,c"))
    @Test fun trailingComma() = assertEquals(listOf("a", ""), parseCsvLine("a,"))
    @Test fun emptyLine() = assertEquals(listOf(""), parseCsvLine(""))
    @Test fun emptyQuotedField() = assertEquals(listOf("", "b"), parseCsvLine("\"\",b"))
    @Test fun unclosedQuote() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"abc") } }
    @Test fun textAfterClosingQuote() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"a\"b") } }
}
