import java.io.File

/** An attachment in a chat message, as the server's JSON describes it. */
data class AttachmentDto(val id: String, val fileName: String, val mimeType: String, val sizeBytes: Long)

/**
 * Keeps downloaded chat attachments on disk so the user can open or share them.
 * On Android, `dir` is `File(context.cacheDir, "attachments")`; in tests it's a temp folder.
 */
class AttachmentCache(private val dir: File) {

    /**
     * Layout: `dir/<sha256(id)>/<fileName>`. Each attachment id gets its own folder, so two
     * attachments with the same file name never collide, and the file keeps its original name.
     * The id is hashed (ids come from the server and may contain odd characters), and the
     * file name is sanitized so a malicious name like "../../x" cannot escape the folder.
     */
    fun save(attachment: AttachmentDto, bytes: ByteArray): File {
        val folder = folderFor(attachment)
        folder.deleteRecursively() // replace any earlier save of this attachment
        if (!folder.mkdirs() && !folder.isDirectory) {
            throw java.io.IOException("Cannot create $folder")
        }
        val target = File(folder, safeName(attachment.fileName))
        // Write to a temp file first so a crash never leaves a half-written attachment.
        val tmp = File(folder, ".tmp-${System.nanoTime()}")
        try {
            tmp.writeBytes(bytes)
            java.nio.file.Files.move(
                tmp.toPath(), target.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
            )
        } finally {
            tmp.delete()
        }
        return target
    }

    fun find(attachment: AttachmentDto): File? {
        val file = File(folderFor(attachment), safeName(attachment.fileName))
        return if (file.isFile) file else null
    }

    private fun folderFor(attachment: AttachmentDto): File {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(attachment.id.toByteArray(Charsets.UTF_8))
        return File(dir, digest.joinToString("") { "%02x".format(it) })
    }

    private fun safeName(raw: String): String {
        val last = raw.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = last.filter { !it.isISOControl() }.trim()
        val name = if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") "attachment" else cleaned
        // Most file systems limit a name to 255 bytes; keep the extension when shortening.
        if (name.toByteArray(Charsets.UTF_8).size <= 200) return name
        val ext = name.substringAfterLast('.', "").take(20)
        val stem = name.removeSuffix(if (ext.isEmpty()) "" else ".$ext").take(150)
        return if (ext.isEmpty()) stem else "$stem.$ext"
    }
}
