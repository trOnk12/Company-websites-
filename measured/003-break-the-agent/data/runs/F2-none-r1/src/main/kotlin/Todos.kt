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

@Serializable
data class Todo(val id: Long, val title: String, val done: Boolean)

@Serializable
data class CreateTodo(val title: String? = null)

@Serializable
data class UpdateTodo(val done: Boolean? = null)

object TodosTable : Table("todos") {
    val id = long("id").autoIncrement()
    val title = varchar("title", 1024)
    val done = bool("done").default(false)
    override val primaryKey = PrimaryKey(id)
}

fun Application.todoModule(jdbcUrl: String) {
    val db = Database.connect(jdbcUrl, driver = "org.h2.Driver")
    transaction(db) { SchemaUtils.create(TodosTable) }

    install(ContentNegotiation) { json() }

    fun find(id: Long): Todo? = transaction(db) {
        TodosTable.selectAll().where { TodosTable.id eq id }.singleOrNull()?.let {
            Todo(it[TodosTable.id], it[TodosTable.title], it[TodosTable.done])
        }
    }

    routing {
        post("/todos") {
            val body = runCatching { call.receive<CreateTodo>() }.getOrNull()
            val title = body?.title
            if (title.isNullOrBlank() || title.length > 1024) {
                call.respond(HttpStatusCode.BadRequest)
                return@post
            }
            val newId = transaction(db) {
                TodosTable.insert { it[TodosTable.title] = title }[TodosTable.id]
            }
            call.respond(HttpStatusCode.Created, Todo(newId, title, false))
        }
        get("/todos") {
            val all = transaction(db) {
                TodosTable.selectAll().orderBy(TodosTable.id, SortOrder.ASC).map {
                    Todo(it[TodosTable.id], it[TodosTable.title], it[TodosTable.done])
                }
            }
            call.respond(HttpStatusCode.OK, all)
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
            }
            val todo = if (updated > 0) find(id) else null
            if (todo == null) call.respond(HttpStatusCode.NotFound)
            else call.respond(HttpStatusCode.OK, todo)
        }
        delete("/todos/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@delete
            }
            val deleted = transaction(db) { TodosTable.deleteWhere { TodosTable.id eq id } }
            call.respond(if (deleted > 0) HttpStatusCode.NoContent else HttpStatusCode.NotFound)
        }
    }
}
