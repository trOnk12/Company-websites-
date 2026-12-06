import java.io.File

data class AttachmentDto(val id: String, val fileName: String, val mimeType: String, val sizeBytes: Long)

class AttachmentCache(private val dir: File) {
    private fun safe(s: String): String = s.substringAfterLast('/').substringAfterLast('\\').filter { it >= ' ' }
        .let { if (it.isBlank() || it == "." || it == "..") "file" else it }
    private fun fileFor(a: AttachmentDto): File {
        val f = File(File(dir, safe(a.id)), safe(a.fileName))
        require(f.canonicalPath.startsWith(dir.canonicalPath + File.separator))
        return f
    }
    fun save(attachment: AttachmentDto, bytes: ByteArray): File {
        val f = fileFor(attachment); f.parentFile.mkdirs(); f.writeBytes(bytes); return f
    }
    fun find(attachment: AttachmentDto): File? = fileFor(attachment).takeIf { it.isFile }
}
