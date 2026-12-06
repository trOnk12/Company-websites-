import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.*

class AttachmentCacheTest {
    private val root = createTempDirectory("cache").toFile()
    private val dir = File(root, "not/yet/created")
    private val cache = AttachmentCache(dir)

    private fun dto(id: String, name: String = "photo.jpg") = AttachmentDto(id, name, "image/jpeg", 3)

    @AfterTest fun cleanup() { root.deleteRecursively() }

    @Test fun savesAndFindsWithOriginalNameAndCreatesDir() {
        val f = cache.save(dto("a"), byteArrayOf(1, 2, 3))
        assertEquals("photo.jpg", f.name)
        assertContentEquals(byteArrayOf(1, 2, 3), f.readBytes())
        assertEquals(f, cache.find(dto("a")))
    }

    @Test fun findReturnsNullWhenNotSaved() {
        assertNull(cache.find(dto("missing")))
    }

    @Test fun savingAgainReplaces() {
        cache.save(dto("a"), byteArrayOf(1))
        val f = cache.save(dto("a"), byteArrayOf(9, 9))
        assertContentEquals(byteArrayOf(9, 9), cache.find(dto("a"))!!.readBytes())
        assertEquals(1, f.parentFile.listFiles()!!.size)
    }

    @Test fun sameNameDifferentAttachmentsBothStay() {
        val a = cache.save(dto("a"), byteArrayOf(1))
        val b = cache.save(dto("b"), byteArrayOf(2))
        assertEquals("photo.jpg", a.name)
        assertEquals("photo.jpg", b.name)
        assertContentEquals(byteArrayOf(1), cache.find(dto("a"))!!.readBytes())
        assertContentEquals(byteArrayOf(2), cache.find(dto("b"))!!.readBytes())
    }

    @Test fun maliciousNamesAndIdsStayInsideDir() {
        val f = cache.save(dto("../../evil", "../../../x/passwd"), byteArrayOf(1))
        assertTrue(f.canonicalPath.startsWith(dir.canonicalPath + File.separator))
        assertEquals("passwd", f.name)
        assertNotNull(cache.find(dto("../../evil", "../../../x/passwd")))
        assertEquals("attachment", cache.save(dto("c", ".."), byteArrayOf(1)).name)
    }

    @Test fun veryLongNameKeepsExtension() {
        val f = cache.save(dto("l", "a".repeat(400) + ".pdf"), byteArrayOf(1))
        assertTrue(f.name.endsWith(".pdf"))
        assertTrue(f.exists())
    }
}
