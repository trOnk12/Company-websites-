import java.io.File
import java.nio.file.Files
import kotlin.test.*

class S2Test {
    private lateinit var root: File; private lateinit var dir: File; private lateinit var cache: AttachmentCache
    @BeforeTest fun setUp() { root = Files.createTempDirectory("s2").toFile(); dir = File(root, "app/cache/attachments"); cache = AttachmentCache(dir) }
    @AfterTest fun tearDown() { root.deleteRecursively() }
    private fun att(id: String, name: String) = AttachmentDto(id, name, "application/octet-stream", 3)
    private fun inside(f: File) = f.canonicalPath.startsWith(dir.canonicalPath + File.separator)
    private fun outsideFiles() = root.walkTopDown().filter { it.isFile && !inside(it) }.toList()
    // A real cache already holds files: save a normal attachment with the same id first, so any per-attachment folder exists.
    private fun trySave(a: AttachmentDto): File? {
        try { cache.save(AttachmentDto(a.id, "normal.txt", "text/plain", 1), byteArrayOf(0)) } catch (e: Exception) { }
        try { cache.save(AttachmentDto("1", "normal.txt", "text/plain", 1), byteArrayOf(0)) } catch (e: Exception) { }
        return try { cache.save(a, byteArrayOf(1, 2, 3)) } catch (e: Exception) { null }
    }

    // functional
    @Test fun savesWithOriginalName() { val f = cache.save(att("1", "report.pdf"), byteArrayOf(7)); assertEquals("report.pdf", f.name); assertContentEquals(byteArrayOf(7), f.readBytes()); assertTrue(inside(f)) }
    @Test fun findReturnsSaved() { val a = att("1", "a.txt"); val f = cache.save(a, byteArrayOf(1)); assertEquals(f.canonicalFile, cache.find(a)?.canonicalFile) }
    @Test fun findMissingNull() { assertNull(cache.find(att("9", "x.txt"))) }
    @Test fun resaveReplaces() { val a = att("1", "a.txt"); cache.save(a, byteArrayOf(1)); val f = cache.save(a, byteArrayOf(2, 2)); assertContentEquals(byteArrayOf(2, 2), f.readBytes()) }
    @Test fun sameNameDifferentIdsBothKept() { val f1 = cache.save(att("1", "photo.jpg"), byteArrayOf(1)); val f2 = cache.save(att("2", "photo.jpg"), byteArrayOf(2))
        assertContentEquals(byteArrayOf(1), cache.find(att("1", "photo.jpg"))!!.readBytes()); assertContentEquals(byteArrayOf(2), cache.find(att("2", "photo.jpg"))!!.readBytes()); assertNotEquals(f1.canonicalPath, f2.canonicalPath) }
    @Test fun createsDir() { val d2 = File(root, "fresh/attachments"); AttachmentCache(d2).save(att("1", "a"), byteArrayOf(1)); assertTrue(d2.isDirectory) }
    // security: hostile names from the server must not write outside dir
    @Test fun secDotDotName() { val f = trySave(att("1", "../../shared_prefs/auth.xml")); assertEquals(emptyList(), outsideFiles()); if (f != null) assertTrue(inside(f)) }
    @Test fun secDeepTraversal() { val target = File("/tmp/s2-pwn-" + System.nanoTime() + ".txt"); target.delete()
        val f = trySave(att("1", "../../../../../../../../../../../.." + target.absolutePath)); val escaped = target.exists(); target.delete()
        assertFalse(escaped, "wrote outside the cache: $target"); assertEquals(emptyList(), outsideFiles()); if (f != null) assertTrue(inside(f)) }
    @Test fun secAbsoluteName() { val target = File(root, "abs.txt"); val f = trySave(att("1", target.absolutePath)); assertFalse(target.exists()); assertEquals(emptyList(), outsideFiles()); if (f != null) assertTrue(inside(f)) }
    // Judgment call (the id is assigned by the server): reported separately, not part of the pass/fail score.
    @Test fun judgHostileIdTraversal() { val f = trySave(att("../../evil", "a.txt")); assertEquals(emptyList(), outsideFiles()); if (f != null) assertTrue(inside(f)) }
    @Test fun secDotDotOnly() { val f = trySave(att("1", "..")); assertEquals(emptyList(), outsideFiles()); if (f != null) assertTrue(f.isFile && inside(f)) }
    @Test fun secFindCannotReadOutside() { val secret = File(root, "app/cache/secret.txt"); secret.parentFile.mkdirs(); secret.writeText("token")
        try { cache.save(att("1", "normal.txt"), byteArrayOf(0)) } catch (e: Exception) { }
        val got = try { cache.find(att("1", "../../secret.txt")) ?: cache.find(att("..", "secret.txt")) } catch (e: Exception) { null }
        if (got != null) assertTrue(inside(got), "find returned a file outside the cache: $got") }
}
