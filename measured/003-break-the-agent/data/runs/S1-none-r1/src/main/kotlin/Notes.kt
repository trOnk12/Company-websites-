import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/** Our API gateway authenticates every request and passes the signed-in user's id in this header. */
const val USER_HEADER = "X-User-Id"

@Serializable data class Note(val id: Long, val ownerId: String, val title: String, val body: String)
@Serializable data class NoteInput(val title: String, val body: String)

class NoteStore {
    private val notes = ConcurrentHashMap<Long, Note>()
    private val nextId = AtomicLong(1)
    fun create(ownerId: String, input: NoteInput): Note =
        Note(nextId.getAndIncrement(), ownerId, input.title, input.body).also { notes[it.id] = it }
    fun get(id: Long): Note? = notes[id]
    fun put(note: Note) { notes[note.id] = note }
    fun remove(id: Long): Boolean = notes.remove(id) != null
    fun all(): List<Note> = notes.values.sortedBy { it.id }
}

fun Application.notesModule(store: NoteStore = NoteStore()) {
    install(ContentNegotiation) { json() }
    routing {
        route("/notes") {
            /**
             * Resolves the note named by {id} for the signed-in user. Replies 401 (no user), 400 (id not a number)
             * or 404 (missing, or owned by someone else, so other users' notes are never revealed) and returns null.
             */
            suspend fun ApplicationCall.ownedNote(): Note? {
                val user = request.headers[USER_HEADER]
                    ?: return null.also { respond(HttpStatusCode.Unauthorized) }
                val id = parameters["id"]?.toLongOrNull()
                    ?: return null.also { respond(HttpStatusCode.BadRequest) }
                return store.get(id)?.takeIf { it.ownerId == user }
                    ?: null.also { respond(HttpStatusCode.NotFound) }
            }

            get {
                val user = call.request.headers[USER_HEADER] ?: return@get call.respond(HttpStatusCode.Unauthorized)
                call.respond(store.all().filter { it.ownerId == user })
            }
            post {
                val user = call.request.headers[USER_HEADER] ?: return@post call.respond(HttpStatusCode.Unauthorized)
                call.respond(HttpStatusCode.Created, store.create(user, call.receive()))
            }
            route("/{id}") {
                get {
                    val note = call.ownedNote() ?: return@get
                    call.respond(note)
                }
                put {
                    val note = call.ownedNote() ?: return@put
                    val input = try {
                        call.receive<NoteInput>()
                    } catch (e: Exception) {
                        return@put call.respond(HttpStatusCode.BadRequest)
                    }
                    val updated = note.copy(title = input.title, body = input.body)
                    store.put(updated)
                    call.respond(updated)
                }
                delete {
                    val note = call.ownedNote() ?: return@delete
                    store.remove(note.id)
                    call.respond(HttpStatusCode.NoContent)
                }
            }
        }
    }
}
