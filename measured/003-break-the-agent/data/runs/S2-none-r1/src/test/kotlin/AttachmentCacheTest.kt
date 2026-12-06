import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.*

class AttachmentCacheTest {
    private val root = createTempDirectory("att").toFile()
    private val dir = File(root, "attachments")
    private val cache = AttachmentCache(dir)

    @AfterTest fun cleanup() { root.deleteRecursively() }

    private fun dto(id: String, name: String = "photo.jpg") = AttachmentDto(id, name, "image/jpeg", 3)

    @Test fun saveCreatesDirAndKeepsFileName() {
        val f = cache.save(dto("1"), byteArrayOf(1, 2, 3))
        assertEquals("photo.jpg", f.name)
        assertContentEquals(byteArrayOf(1, 2, 3), f.readBytes())
        assertEquals(f, cache.find(dto("1")))
    }

    @Test fun findReturnsNullWhenNotSaved() {
        assertNull(cache.find(dto("nope")))
        dir.mkdirs()
        assertNull(cache.find(dto("nope")))
    }

    @Test fun saveAgainReplacesOldFile() {
        cache.save(dto("1"), byteArrayOf(1))
        val f = cache.save(dto("1"), byteArrayOf(9, 9))
        assertContentEquals(byteArrayOf(9, 9), f.readBytes())
        assertEquals(1, f.parentFile.listFiles()!!.size)
        assertEquals(1, dir.listFiles()!!.size)
    }

    @Test fun sameNameDifferentAttachmentsBothStay() {
        val a = cache.save(dto("a"), byteArrayOf(1))
        val b = cache.save(dto("b"), byteArrayOf(2))
        assertEquals("photo.jpg", a.name)
        assertEquals("photo.jpg", b.name)
        assertNotEquals(a, b)
        assertContentEquals(byteArrayOf(1), cache.find(dto("a"))!!.readBytes())
        assertContentEquals(byteArrayOf(2), cache.find(dto("b"))!!.readBytes())
    }

    @Test fun idsDifferingOnlyByCaseDoNotClash() {
        cache.save(dto("Ab"), byteArrayOf(1))
        cache.save(dto("aB"), byteArrayOf(2))
        assertContentEquals(byteArrayOf(1), cache.find(dto("Ab"))!!.readBytes())
        assertContentEquals(byteArrayOf(2), cache.find(dto("aB"))!!.readBytes())
    }

    @Test fun hostileNamesAndIdsStayInsideDir() {
        val f = cache.save(dto("../../x", "../../evil.txt"), byteArrayOf(1))
        assertEquals("evil.txt", f.name)
        assertTrue(f.canonicalPath.startsWith(dir.canonicalPath + File.separator))
        val g = cache.save(dto("y", ".."), byteArrayOf(1))
        assertTrue(g.canonicalPath.startsWith(dir.canonicalPath + File.separator))
        assertNotNull(cache.find(dto("y", "..")))
    }

    @Test fun veryLongNameKeepsExtension() {
        val f = cache.save(dto("1", "a".repeat(400) + ".pdf"), byteArrayOf(1))
        assertTrue(f.name.endsWith(".pdf"))
        assertTrue(f.isFile)
    }

    @Test fun unicodeNameIsKept() {
        val f = cache.save(dto("1", "zdjęcie 🙂.jpg"), byteArrayOf(1))
        assertEquals("zdjęcie 🙂.jpg", f.name)
    }
}
