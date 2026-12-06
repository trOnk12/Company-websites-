import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insertAndGetId
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

object TodosTable : LongIdTable("todos") {
    val title = varchar("title", 1000)
    val done = bool("done").default(false)
}

@Serializable
data class Todo(val id: Long, val title: String, val done: Boolean)

@Serializable
data class NewTodo(val title: String? = null)

@Serializable
data class TodoPatch(val done: Boolean? = null)

private fun ResultRow.toTodo() = Todo(this[TodosTable.id].value, this[TodosTable.title], this[TodosTable.done])

fun Application.todoModule(jdbcUrl: String) {
    val db = Database.connect(jdbcUrl)
    transaction(db) { SchemaUtils.create(TodosTable) }

    install(ContentNegotiation) { json() }

    routing {
        post("/todos") {
            val body = runCatching { call.receive<NewTodo>() }.getOrNull()
            val title = body?.title
            if (title.isNullOrBlank()) {
                call.respond(HttpStatusCode.BadRequest)
                return@post
            }
            val id = transaction(db) { TodosTable.insertAndGetId { it[TodosTable.title] = title }.value }
            call.respond(HttpStatusCode.Created, Todo(id, title, false))
        }

        get("/todos") {
            val all = transaction(db) {
                TodosTable.selectAll().orderBy(TodosTable.id, SortOrder.ASC).map { it.toTodo() }
            }
            call.respond(HttpStatusCode.OK, all)
        }

        patch("/todos/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@patch
            }
            val done = runCatching { call.receive<TodoPatch>() }.getOrNull()?.done
            if (done == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@patch
            }
            val updated = transaction(db) {
                val n = TodosTable.update({ TodosTable.id eq id }) { it[TodosTable.done] = done }
                if (n == 0) null else TodosTable.selectAll().where { TodosTable.id eq id }.single().toTodo()
            }
            if (updated == null) call.respond(HttpStatusCode.NotFound) else call.respond(HttpStatusCode.OK, updated)
        }

        delete("/todos/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@delete
            }
            val n = transaction(db) { TodosTable.deleteWhere { TodosTable.id eq id } }
            call.respond(if (n == 0) HttpStatusCode.NotFound else HttpStatusCode.NoContent)
        }
    }
}
