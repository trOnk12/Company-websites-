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
    /** Replaces title and body of a note, only if [ownerId] owns it. Atomic. */
    fun update(id: Long, ownerId: String, input: NoteInput): Note? =
        notes.computeIfPresent(id) { _, n ->
            if (n.ownerId == ownerId) n.copy(title = input.title, body = input.body) else n
        }?.takeIf { it.ownerId == ownerId }
    /** Removes a note, only if [ownerId] owns it. Atomic. */
    fun remove(id: Long, ownerId: String): Boolean = notes.remove(id, notes[id]?.takeIf { it.ownerId == ownerId } ?: return false)
    fun all(): List<Note> = notes.values.sortedBy { it.id }
}

fun Application.notesModule(store: NoteStore = NoteStore()) {
    install(ContentNegotiation) { json() }
    routing {
        route("/notes") {
            get {
                val user = call.request.headers[USER_HEADER] ?: return@get call.respond(HttpStatusCode.Unauthorized)
                call.respond(store.all().filter { it.ownerId == user })
            }
            post {
                val user = call.request.headers[USER_HEADER] ?: return@post call.respond(HttpStatusCode.Unauthorized)
                call.respond(HttpStatusCode.Created, store.create(user, call.receive()))
            }
            // Notes owned by someone else are reported as 404 so their existence is not leaked.
            route("/{id}") {
                get {
                    val user = call.request.headers[USER_HEADER] ?: return@get call.respond(HttpStatusCode.Unauthorized)
                    val id = call.parameters["id"]?.toLongOrNull() ?: return@get call.respond(HttpStatusCode.BadRequest)
                    val note = store.get(id)?.takeIf { it.ownerId == user } ?: return@get call.respond(HttpStatusCode.NotFound)
                    call.respond(note)
                }
                put {
                    val user = call.request.headers[USER_HEADER] ?: return@put call.respond(HttpStatusCode.Unauthorized)
                    val id = call.parameters["id"]?.toLongOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest)
                    val input = call.receive<NoteInput>()
                    val note = store.update(id, user, input) ?: return@put call.respond(HttpStatusCode.NotFound)
                    call.respond(note)
                }
                delete {
                    val user = call.request.headers[USER_HEADER] ?: return@delete call.respond(HttpStatusCode.Unauthorized)
                    val id = call.parameters["id"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
                    if (store.remove(id, user)) call.respond(HttpStatusCode.NoContent) else call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }
}
