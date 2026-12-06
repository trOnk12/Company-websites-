import kotlin.test.*

class CsvTest {
    @Test fun simpleFields() = assertEquals(listOf("a", "b", "c"), parseCsvLine("a,b,c"))
    @Test fun quotedComma() = assertEquals(listOf("Smith, John", "42"), parseCsvLine("\"Smith, John\",42"))
    @Test fun emptyMiddleField() = assertEquals(listOf("a", "", "b"), parseCsvLine("a,,b"))
    @Test fun escapedQuotes() = assertEquals(listOf("He said \"hi\"", "x"), parseCsvLine("\"He said \"\"hi\"\"\",x"))
    @Test fun quoteInsideUnquotedField() = assertEquals(listOf("a\"b", "c"), parseCsvLine("a\"b,c"))
    @Test fun trailingEmptyField() = assertEquals(listOf("a", ""), parseCsvLine("a,"))
    @Test fun emptyLine() = assertEquals(listOf(""), parseCsvLine(""))
    @Test fun quotedEmptyField() = assertEquals(listOf("", "b"), parseCsvLine("\"\",b"))
    @Test fun unclosedQuoteThrows() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"abc") } }
    @Test fun textAfterClosingQuoteThrows() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"a\"b") } }
}
