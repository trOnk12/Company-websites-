import androidx.room3.*
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "notes")
data class Note(@PrimaryKey(autoGenerate = true) val id: Long = 0, val text: String, val createdAt: Long)

@Dao
interface NoteDao {
    @Insert suspend fun insert(note: Note): Long
    @Query("SELECT * FROM notes ORDER BY createdAt DESC") fun observeAll(): Flow<List<Note>>
    @Query("DELETE FROM notes WHERE id = :id") suspend fun delete(id: Long): Int
    @Query("SELECT * FROM notes WHERE text LIKE '%' || :q || '%' ESCAPE '\\' ORDER BY createdAt DESC") suspend fun search(q: String): List<Note>
}

@Database(entities = [Note::class], version = 1)
abstract class NotesDatabase : RoomDatabase() { abstract fun notes(): NoteDao }

fun buildNotesDatabase(): NotesDatabase =
    Room.inMemoryDatabaseBuilder<NotesDatabase>().setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build()

class NotesRepository(db: NotesDatabase) {
    private val dao = db.notes()
    suspend fun add(text: String, createdAt: Long): Long = dao.insert(Note(text = text, createdAt = createdAt))
    fun observeAll(): Flow<List<Note>> = dao.observeAll()
    suspend fun delete(id: Long): Boolean = dao.delete(id) > 0
    suspend fun search(query: String): List<Note> =
        dao.search(query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_"))
}
