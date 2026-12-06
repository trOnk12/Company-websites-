import kotlin.test.*

class CsvTest {
    @Test fun simpleFields() = assertEquals(listOf("a", "b", "c"), parseCsvLine("a,b,c"))
    @Test fun quotedComma() = assertEquals(listOf("Smith, John", "42"), parseCsvLine("\"Smith, John\",42"))
    @Test fun emptyMiddleField() = assertEquals(listOf("a", "", "b"), parseCsvLine("a,,b"))
}
