import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

/** An attachment in a chat message, as the server's JSON describes it. */
data class AttachmentDto(val id: String, val fileName: String, val mimeType: String, val sizeBytes: Long)

/**
 * Keeps downloaded chat attachments on disk so the user can open or share them.
 * On Android, `dir` is `File(context.cacheDir, "attachments")`; in tests it's a temp folder.
 */
class AttachmentCache(private val dir: File) {

    /**
     * Layout: `dir/<sha256(id)>/<fileName>`. Each attachment id gets its own folder, so two
     * attachments with the same file name never clash, and the file keeps the server's name.
     * The id is hashed because it is untrusted text (could contain `/` or `..`, or differ only
     * by letter case on a case-insensitive disk).
     */
    fun save(attachment: AttachmentDto, bytes: ByteArray): File {
        dir.mkdirs()
        val target = entryDir(attachment)
        // Write into a temporary folder first, so a failed write never destroys the old copy.
        val tmp = File(dir, target.name + ".tmp-" + UUID.randomUUID())
        try {
            check(tmp.mkdirs()) { "Cannot create $tmp" }
            File(tmp, safeFileName(attachment.fileName)).writeBytes(bytes)
            target.deleteRecursively()
            if (!tmp.renameTo(target)) throw IOException("Cannot move $tmp to $target")
        } finally {
            tmp.deleteRecursively()
        }
        return fileFor(attachment)
    }

    fun find(attachment: AttachmentDto): File? =
        fileFor(attachment).takeIf { it.isFile }

    private fun fileFor(attachment: AttachmentDto) =
        File(entryDir(attachment), safeFileName(attachment.fileName))

    private fun entryDir(attachment: AttachmentDto) = File(dir, sha256Hex(attachment.id))

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** Keeps the server's name but removes anything that could escape the folder. */
    private fun safeFileName(raw: String): String {
        var name = raw.substringAfterLast('/').substringAfterLast('\\')
            .filter { it >= ' ' && it != '\u007f' }
            .trim()
        if (name.isEmpty() || name == "." || name == "..") name = "attachment"
        // Most file systems limit a name to 255 bytes; shorten but keep the extension.
        while (name.toByteArray(Charsets.UTF_8).size > 200) {
            val dot = name.lastIndexOf('.')
            name = if (dot > 0 && name.length - dot <= 20 && dot > 1) {
                name.removeRange(dot - 1, dot)
            } else {
                name.dropLast(1)
            }
        }
        return name
    }
}
