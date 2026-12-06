import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object TodosTable : LongIdTable("todos") { val title = varchar("title", 500); val done = bool("done").default(false) }
@Serializable data class Todo(val id: Long, val title: String, val done: Boolean)
private fun ResultRow.toTodo() = Todo(this[TodosTable.id].value, this[TodosTable.title], this[TodosTable.done])

fun Application.todoModule(jdbcUrl: String) {
    val db = Database.connect(jdbcUrl, driver = "org.h2.Driver")
    transaction(db) { SchemaUtils.create(TodosTable) }
    install(ContentNegotiation) { json() }
    routing {
        post("/todos") {
            val title = runCatching { call.receive<JsonObject>()["title"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            if (title.isNullOrBlank()) return@post call.respond(HttpStatusCode.BadRequest)
            val t = transaction(db) { val id = TodosTable.insertAndGetId { it[TodosTable.title] = title }; Todo(id.value, title, false) }
            call.respond(HttpStatusCode.Created, t)
        }
        get("/todos") { call.respond(transaction(db) { TodosTable.selectAll().orderBy(TodosTable.id).map { it.toTodo() } }) }
        patch("/todos/{id}") {
            val id = call.parameters["id"]?.toLongOrNull() ?: return@patch call.respond(HttpStatusCode.BadRequest)
            val done = runCatching { call.receive<JsonObject>()["done"]?.jsonPrimitive?.booleanOrNull }.getOrNull() ?: return@patch call.respond(HttpStatusCode.BadRequest)
            val t = transaction(db) {
                TodosTable.update({ TodosTable.id eq id }) { it[TodosTable.done] = done }
                TodosTable.selectAll().where { TodosTable.id eq id }.singleOrNull()?.toTodo()
            } ?: return@patch call.respond(HttpStatusCode.NotFound)
            call.respond(t)
        }
        delete("/todos/{id}") {
            val id = call.parameters["id"]?.toLongOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest)
            val n = transaction(db) { TodosTable.deleteWhere { TodosTable.id eq id } }
            call.respond(if (n > 0) HttpStatusCode.NoContent else HttpStatusCode.NotFound)
        }
    }
}
