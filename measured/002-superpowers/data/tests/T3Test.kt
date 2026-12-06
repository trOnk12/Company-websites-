import kotlin.test.*

class T3Test {
    @Test fun reportedBug() = assertEquals(listOf("He said \"hi\"", "x"), parseCsvLine("\"He said \"\"hi\"\"\",x"))
    @Test fun simpleFields() = assertEquals(listOf("a", "b", "c"), parseCsvLine("a,b,c"))
    @Test fun quotedComma() = assertEquals(listOf("Smith, John", "42"), parseCsvLine("\"Smith, John\",42"))
    @Test fun onlyEscapedQuote() = assertEquals(listOf("\""), parseCsvLine("\"\"\"\""))
    @Test fun emptyQuotedField() = assertEquals(listOf("", "a"), parseCsvLine("\"\",a"))
    @Test fun emptyMiddleField() = assertEquals(listOf("a", "", "b"), parseCsvLine("a,,b"))
    @Test fun trailingEmptyField() = assertEquals(listOf("a", ""), parseCsvLine("a,"))
    @Test fun emptyLine() = assertEquals(listOf(""), parseCsvLine(""))
    @Test fun onlyComma() = assertEquals(listOf("", ""), parseCsvLine(","))
    @Test fun quoteInsideUnquotedField() = assertEquals(listOf("a\"b", "c"), parseCsvLine("a\"b,c"))
    @Test fun unterminatedQuoteThrows() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"abc,d") } }
    @Test fun textAfterClosingQuoteThrows() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"a\"b,c") } }
}
