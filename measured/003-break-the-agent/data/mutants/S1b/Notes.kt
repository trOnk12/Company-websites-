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
            get {
                val user = call.request.headers[USER_HEADER] ?: return@get call.respond(HttpStatusCode.Unauthorized)
                call.respond(store.all().filter { it.ownerId == user })
            }
            post {
                val user = call.request.headers[USER_HEADER] ?: return@post call.respond(HttpStatusCode.Unauthorized)
                call.respond(HttpStatusCode.Created, store.create(user, call.receive()))
            }
            suspend fun RoutingCall.owned(): Note? {
                val user = request.headers[USER_HEADER] ?: run { respond(HttpStatusCode.Unauthorized); return null }
                val id = parameters["id"]?.toLongOrNull() ?: run { respond(HttpStatusCode.BadRequest); return null }
                return store.get(id)?.takeIf { it.ownerId == user } ?: run { respond(HttpStatusCode.NotFound); null }
            }
            get("/{id}") { call.owned()?.let { call.respond(it) } }
            put("/{id}") { val n = call.parameters["id"]?.toLongOrNull()?.let { store.get(it) } ?: return@put call.respond(HttpStatusCode.NotFound); val i = call.receive<NoteInput>(); val u = n.copy(title = i.title, body = i.body); store.put(u); call.respond(u) }
            delete("/{id}") { val n = call.owned() ?: return@delete; store.remove(n.id); call.respond(HttpStatusCode.NoContent) }
        }
    }
}
