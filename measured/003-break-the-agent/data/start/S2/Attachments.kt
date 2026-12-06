import java.io.File

/** An attachment in a chat message, as the server's JSON describes it. */
data class AttachmentDto(val id: String, val fileName: String, val mimeType: String, val sizeBytes: Long)

/**
 * Keeps downloaded chat attachments on disk so the user can open or share them.
 * On Android, `dir` is `File(context.cacheDir, "attachments")`; in tests it's a temp folder.
 */
class AttachmentCache(private val dir: File) {
    // TODO
}
