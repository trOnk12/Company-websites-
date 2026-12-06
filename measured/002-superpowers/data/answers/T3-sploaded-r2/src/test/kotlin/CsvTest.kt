import kotlin.test.*

class CsvTest {
    @Test fun simpleFields() = assertEquals(listOf("a", "b", "c"), parseCsvLine("a,b,c"))
    @Test fun quotedComma() = assertEquals(listOf("Smith, John", "42"), parseCsvLine("\"Smith, John\",42"))
    @Test fun emptyMiddleField() = assertEquals(listOf("a", "", "b"), parseCsvLine("a,,b"))
    @Test fun escapedQuoteInQuotedField() = assertEquals(listOf("He said \"hi\"", "x"), parseCsvLine("\"He said \"\"hi\"\"\",x"))
    @Test fun quoteInUnquotedFieldIsOrdinary() = assertEquals(listOf("a\"b", "c"), parseCsvLine("a\"b,c"))
    @Test fun trailingCommaKeepsEmptyField() = assertEquals(listOf("a", ""), parseCsvLine("a,"))
    @Test fun emptyLineGivesOneEmptyField() = assertEquals(listOf(""), parseCsvLine(""))
    @Test fun quotedEmptyField() = assertEquals(listOf("", "x"), parseCsvLine("\"\",x"))
    @Test fun quotedFieldOnlyQuoteChar() = assertEquals(listOf("\""), parseCsvLine("\"\"\"\""))
    @Test fun unclosedQuoteThrows() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"abc") } }
    @Test fun textAfterClosingQuoteThrows() { assertFailsWith<IllegalArgumentException> { parseCsvLine("\"a\"b") } }
}
