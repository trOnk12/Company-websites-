import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.*

class AttachmentCacheTest {
    private val root = createTempDirectory("att").toFile()
    private val dir = File(root, "attachments") // does not exist yet
    private val cache = AttachmentCache(dir)

    private fun dto(id: String, name: String = "photo.jpg") = AttachmentDto(id, name, "image/jpeg", 3)

    @AfterTest fun cleanup() { root.deleteRecursively() }

    @Test fun savesAndFindsWithOriginalName() {
        val a = dto("1")
        val f = cache.save(a, byteArrayOf(1, 2, 3))
        assertEquals("photo.jpg", f.name)
        assertTrue(f.startsWith(dir))
        assertContentEquals(byteArrayOf(1, 2, 3), f.readBytes())
        assertEquals(f, cache.find(a))
    }

    @Test fun findReturnsNullWhenNotSaved() {
        assertNull(cache.find(dto("nope")))
    }

    @Test fun saveAgainReplacesOldFile() {
        val a = dto("1")
        cache.save(a, byteArrayOf(1))
        val f = cache.save(a, byteArrayOf(9, 9))
        assertContentEquals(byteArrayOf(9, 9), f.readBytes())
        assertEquals(1, f.parentFile.listFiles()!!.size)
    }

    @Test fun sameFileNameDifferentAttachmentsBothSurvive() {
        val a = dto("a")
        val b = dto("b")
        val fa = cache.save(a, byteArrayOf(1))
        val fb = cache.save(b, byteArrayOf(2))
        assertEquals("photo.jpg", fa.name)
        assertEquals("photo.jpg", fb.name)
        assertNotEquals(fa, fb)
        assertContentEquals(byteArrayOf(1), cache.find(a)!!.readBytes())
        assertContentEquals(byteArrayOf(2), cache.find(b)!!.readBytes())
    }

    @Test fun sameIdWithChangedNameReplacesOldFile() {
        cache.save(dto("1", "old.jpg"), byteArrayOf(1))
        val f = cache.save(dto("1", "new.jpg"), byteArrayOf(2))
        assertEquals("new.jpg", f.name)
        assertNull(cache.find(dto("1", "old.jpg")))
    }

    @Test fun maliciousNamesStayInsideCacheDir() {
        for (name in listOf("../../evil.txt", "..", ".", "", "a/b\\c.txt")) {
            val f = cache.save(dto("x-$name", name), byteArrayOf(1))
            assertTrue(f.canonicalPath.startsWith(dir.canonicalPath + File.separator), name)
            assertEquals(f, cache.find(dto("x-$name", name)))
        }
        assertFalse(File(root, "evil.txt").exists())
    }

    @Test fun oddIdsAndLongNamesWork() {
        val a = dto("../weird id/ü?*", "x".repeat(400) + ".pdf")
        val f = cache.save(a, byteArrayOf(5))
        assertTrue(f.name.endsWith(".pdf"))
        assertEquals(f, cache.find(a))
    }
}
