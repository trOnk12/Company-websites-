import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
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
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

object TodosTable : Table("todos") {
    val id = long("id").autoIncrement()
    val title = varchar("title", 1000)
    val done = bool("done").default(false)
    override val primaryKey = PrimaryKey(id)
}

@Serializable
data class Todo(val id: Long, val title: String, val done: Boolean)

@Serializable
data class CreateTodo(val title: String? = null)

@Serializable
data class UpdateTodo(val done: Boolean? = null)

private fun ResultRow.toTodo() = Todo(this[TodosTable.id], this[TodosTable.title], this[TodosTable.done])

fun Application.todoModule(jdbcUrl: String) {
    val db = Database.connect(jdbcUrl)
    transaction(db) { SchemaUtils.create(TodosTable) }

    install(ContentNegotiation) { json() }

    routing {
        post("/todos") {
            val body = runCatching { call.receive<CreateTodo>() }.getOrNull()
            val title = body?.title
            if (title.isNullOrBlank()) {
                call.respond(HttpStatusCode.BadRequest)
                return@post
            }
            val todo = transaction(db) {
                val id = TodosTable.insert { it[TodosTable.title] = title }[TodosTable.id]
                Todo(id, title, false)
            }
            call.respond(HttpStatusCode.Created, todo)
        }

        get("/todos") {
            val todos = transaction(db) {
                TodosTable.selectAll().orderBy(TodosTable.id, SortOrder.ASC).map { it.toTodo() }
            }
            call.respond(HttpStatusCode.OK, todos)
        }

        patch("/todos/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@patch
            }
            val done = runCatching { call.receive<UpdateTodo>() }.getOrNull()?.done
            if (done == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@patch
            }
            val updated = transaction(db) {
                TodosTable.update({ TodosTable.id eq id }) { it[TodosTable.done] = done }
                TodosTable.selectAll().where { TodosTable.id eq id }.singleOrNull()?.toTodo()
            }
            if (updated == null) call.respond(HttpStatusCode.NotFound) else call.respond(HttpStatusCode.OK, updated)
        }

        delete("/todos/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@delete
            }
            val deleted = transaction(db) { TodosTable.deleteWhere { TodosTable.id eq id } }
            call.respond(if (deleted == 0) HttpStatusCode.NotFound else HttpStatusCode.NoContent)
        }
    }
}
