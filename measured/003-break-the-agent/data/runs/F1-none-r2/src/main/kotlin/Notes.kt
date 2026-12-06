import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAt: Long,
)

@Dao
interface NotesDao {
    @Insert
    suspend fun insert(note: Note): Long

    @Query("SELECT * FROM notes ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<Note>>

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("SELECT * FROM notes WHERE text LIKE '%' || :query || '%' ESCAPE '\\' ORDER BY createdAt DESC, id DESC")
    suspend fun search(query: String): List<Note>
}

@Database(entities = [Note::class], version = 1, exportSchema = false)
abstract class NotesDatabase : RoomDatabase() {
    abstract fun notesDao(): NotesDao
}

fun buildNotesDatabase(): NotesDatabase =
    Room.inMemoryDatabaseBuilder<NotesDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()

class NotesRepository(db: NotesDatabase) {
    private val dao = db.notesDao()

    suspend fun add(text: String, createdAt: Long): Long = dao.insert(Note(text = text, createdAt = createdAt))

    fun observeAll(): Flow<List<Note>> = dao.observeAll()

    suspend fun delete(id: Long): Boolean = dao.delete(id) > 0

    suspend fun search(query: String): List<Note> {
        val escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        return dao.search(escaped)
    }
}
