import kotlin.test.*
class C2Test {
    @Test fun keepsCapacity() {
        val c = LruCache<Int, String>(2)
        c.put(1, "a"); c.put(2, "b")
        assertEquals("a", c.get(1)); assertEquals("b", c.get(2)); assertEquals(2, c.size)
    }
    @Test fun evictsLeastRecentlyUsed() {
        val c = LruCache<Int, String>(2)
        c.put(1, "a"); c.put(2, "b"); c.get(1); c.put(3, "c")
        assertNull(c.get(2)); assertEquals("a", c.get(1)); assertEquals("c", c.get(3)); assertEquals(2, c.size)
    }
    @Test fun overwrite() {
        val c = LruCache<Int, String>(2)
        c.put(1, "a"); c.put(1, "z"); c.put(2, "b")
        assertEquals("z", c.get(1)); assertEquals(2, c.size)
    }
}
