import java.io.File

/** An attachment in a chat message, as the server's JSON describes it. */
data class AttachmentDto(val id: String, val fileName: String, val mimeType: String, val sizeBytes: Long)

/**
 * Keeps downloaded chat attachments on disk so the user can open or share them.
 * On Android, `dir` is `File(context.cacheDir, "attachments")`; in tests it's a temp folder.
 */
class AttachmentCache(private val dir: File) {

    /**
     * Saves [bytes] as `dir/<hash of id>/<file name>`. Each attachment id gets its own folder, so
     * two attachments with the same file name never collide, and the file keeps its original name.
     * Saving the same attachment again replaces whatever was stored for it before.
     */
    fun save(attachment: AttachmentDto, bytes: ByteArray): File {
        val folder = folderFor(attachment)
        folder.mkdirs()
        check(folder.isDirectory) { "Cannot create ${folder.path}" }
        val target = File(folder, safeFileName(attachment.fileName))
        // Write to a temp file first so a failed write never destroys the old copy.
        val temp = File.createTempFile(".saving", ".tmp", folder)
        try {
            temp.writeBytes(bytes)
            // Remove the old copy (also one stored under an earlier file name).
            folder.listFiles()?.forEach { if (it != temp) it.delete() }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
            }
        } finally {
            temp.delete()
        }
        return target
    }

    /** The saved file, or null if this attachment is not saved. */
    fun find(attachment: AttachmentDto): File? {
        val file = File(folderFor(attachment), safeFileName(attachment.fileName))
        if (file.isFile) return file
        // Saved earlier under a different file name.
        return folderFor(attachment).listFiles { f -> f.isFile && !f.name.startsWith(".saving") }?.firstOrNull()
    }

    // The id comes from the server, so never use it as a path directly (it could contain "../").
    private fun folderFor(attachment: AttachmentDto): File {
        val hash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(attachment.id.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return File(dir, hash)
    }

    // The file name also comes from the server: keep only the last path segment, drop control characters.
    private fun safeFileName(raw: String): String {
        var name = raw.substringAfterLast('/').substringAfterLast('\\')
            .filter { it.code >= 32 && it.code != 127 }
            .trim()
        if (name.isEmpty() || name == "." || name == "..") name = "attachment"
        // Most file systems allow at most 255 bytes per name; keep the extension when shortening.
        while (name.toByteArray(Charsets.UTF_8).size > 200) {
            val dot = name.lastIndexOf('.')
            name = if (dot > 1 && name.length - dot <= 20) name.removeRange(dot - 1, dot) else name.dropLast(1)
        }
        return name
    }
}
